package org.kinotic.domain.api.ee.services.use;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.kinotic.domain.api.ee.exceptions.UseTurnPausedException;
import org.kinotic.domain.api.ee.exceptions.UseTurnStoppedException;
import org.kinotic.domain.api.model.use.UseTurnOutcome;
import org.springframework.ai.chat.client.ChatClientMessageAggregator;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisor;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisorChain;
import org.springframework.ai.chat.client.advisor.api.ToolAdvisor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.FinishReasonCategory;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.core.Ordered;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Runs the tools the model calls in one chat turn, and sends their answers back to the model until it answers
 * without calling a tool. An answer the model's output limit cut off is asked for again in smaller steps. A turn
 * that keeps being cut off, or calls tools without end, fails with {@link UseTurnStoppedException}. A call that
 * needs the user's approval ends the turn with a {@link UseTurnPausedException}, and a turn whose messages end with
 * that call carries on from it. A call that waits, as on a deployment, holds no thread while it does.
 * Takes the place of the tool calling a {@code ChatClient} does itself, which blocks a thread for each call.
 */
@RequiredArgsConstructor
public class UseToolAdvisor implements StreamAdvisor, ToolAdvisor {

    // a model that keeps calling tools without answering is stopped here; a build reads, commits and waits on a
    // deployment many times before it answers
    private static final int MAX_TOOL_ROUNDS = 200;
    // an answer that reaches the output limit is asked for again in smaller steps this many times in a row
    private static final int MAX_CUT_OFFS = 3;
    private static final String CUT_OFF_NOTICE = """
            Your last answer reached the output limit and was cut off before it finished. No tool call in it ran. \
            Carry on from where it stopped. If it was cut off while writing files, write fewer files in each call: \
            make the change as several smaller commits, each of which leaves the application working.""";
    private static final String CUT_OFF_STOP = "My answer kept running past the model's output limit, so I stopped "
                                               + "before finishing. Send \"" + UseConversationService.CONTINUE_MESSAGE
                                               + "\" and I will carry on in smaller steps.";
    private static final String STEP_LIMIT_STOP = "I have taken " + MAX_TOOL_ROUNDS + " steps on this message and stopped "
                                                  + "here so it does not run on unchecked. Send \""
                                                  + UseConversationService.CONTINUE_MESSAGE + "\" and I will carry on.";
    private static final ChatClientMessageAggregator AGGREGATOR = new ChatClientMessageAggregator();

    private final UseTurn turn;
    private final List<UseTool> tools;

    @Override
    public String getName() {
        return "Use tool advisor";
    }

    @Override
    public int getOrder() {
        // where ChatClient places its own tool calling advisor
        return Ordered.HIGHEST_PRECEDENCE + 300;
    }

    @Override
    public Flux<ChatClientResponse> adviseStream(ChatClientRequest request, StreamAdvisorChain chain) {
        List<Message> messages = request.prompt().getInstructions();
        Flux<ChatClientResponse> ret;
        // a turn that carries on from the user's decision on a call is given the call as its last message
        if (messages.getLast() instanceof AssistantMessage called && called.hasToolCalls()) {
            ret = streamAfterTools(request, chain, messages.subList(0, messages.size() - 1), called, 0);
        } else {
            ret = streamRound(request, chain, messages, 0, 0);
        }
        return ret;
    }

    // runs the calls of an answer of the model to the messages, then the rounds their answers lead to
    private Flux<ChatClientResponse> streamAfterTools(ChatClientRequest request, StreamAdvisorChain chain, List<Message> messages,
                                                      AssistantMessage called, int round) {
        return callTools(called).flatMapMany(responses -> {
            List<Message> next = new ArrayList<>(messages);
            next.add(called);
            next.add(ToolResponseMessage.builder().responses(responses).build());
            return streamRound(request, chain, next, round + 1, 0);
        });
    }

    // one answer of the model to the messages, followed by the rounds its tool calls lead to; cutOffs counts the
    // answers before this one that were cut off in a row
    private Flux<ChatClientResponse> streamRound(ChatClientRequest request, StreamAdvisorChain chain, List<Message> messages,
                                                 int round, int cutOffs) {
        ChatClientRequest roundRequest = ChatClientRequest.builder()
                                                          .prompt(new Prompt(messages, request.prompt().getOptions()))
                                                          .context(request.context())
                                                          .build();
        AtomicReference<ChatClientResponse> answer = new AtomicReference<>();
        // the usage a provider reports arrives on a chunk of its own, usually the last, and the model on any; both
        // are given to the turn when the answer ends, also when it ends in a failure after reporting them
        AtomicReference<ChatResponseMetadata> reported = new AtomicReference<>();
        AtomicReference<Instant> asked = new AtomicReference<>();
        Flux<ChatClientResponse> chunks = chain.copy(this).nextStream(roundRequest)
                                               .doOnSubscribe(subscribed -> asked.set(Instant.now()))
                                               .doOnNext(chunk -> {
            ChatResponseMetadata metadata = chunk.chatResponse() != null ? chunk.chatResponse().getMetadata() : null;
            if (metadata != null && (reported.get() == null || hasTokens(metadata.getUsage()))) {
                reported.set(metadata);
            }
        }).doOnError(e -> turn.recordModelCall(asked.get(), reported.get(), null, false));
        return AGGREGATOR.aggregateChatClientResponse(chunks, answer::set)
                         // a tool call is the turn's business, and what it leads to is streamed in its place
                         .filter(response -> !hasToolCalls(response))
                         .concatWith(Flux.defer(() -> {
                             turn.recordAnswer(asked.get(), said(answer.get()));
                             turn.recordModelCall(asked.get(), reported.get(), finishReason(answer.get()), isCutOff(answer.get()));
                             Flux<ChatClientResponse> ret;
                             if (isCutOff(answer.get())) {
                                 // a tool call the limit cut short has only part of its arguments, so none of the
                                 // answer's calls run, and the model is asked to carry on from the text it gave
                                 if (cutOffs == MAX_CUT_OFFS) {
                                     ret = Flux.error(new UseTurnStoppedException(UseTurnOutcome.CUT_OFF, CUT_OFF_STOP));
                                 } else {
                                     turn.reportProgress("The answer was cut off; carrying on in smaller steps");
                                     List<Message> next = new ArrayList<>(messages);
                                     String said = said(answer.get());
                                     if (StringUtils.isNotBlank(said)) {
                                         next.add(new AssistantMessage(said));
                                     }
                                     next.add(new UserMessage(CUT_OFF_NOTICE));
                                     ret = streamRound(request, chain, next, round, cutOffs + 1);
                                 }
                             } else if (!hasToolCalls(answer.get())) {
                                 ret = Flux.empty();
                             } else if (round == MAX_TOOL_ROUNDS) {
                                 ret = Flux.error(new UseTurnStoppedException(UseTurnOutcome.STEP_LIMIT, STEP_LIMIT_STOP));
                             } else {
                                 AssistantMessage called = answer.get().chatResponse().getResults().stream()
                                                                 .map(Generation::getOutput)
                                                                 .filter(AssistantMessage::hasToolCalls)
                                                                 .findFirst()
                                                                 .orElseThrow();
                                 ret = streamAfterTools(request, chain, messages, called, round);
                             }
                             return ret;
                         }));
    }

    private static boolean hasTokens(Usage usage) {
        return usage != null && usage.getTotalTokens() != null && usage.getTotalTokens() > 0;
    }

    // whether the model stopped the answer because it reached its output limit
    private static boolean isCutOff(ChatClientResponse response) {
        ChatResponse chatResponse = response != null ? response.chatResponse() : null;
        return chatResponse != null && chatResponse.hasFinishReasonCategory(FinishReasonCategory.TRUNCATED);
    }

    // why the model stopped the answer, as the provider names it, or null when the answer states no reason
    private static String finishReason(ChatClientResponse response) {
        ChatResponse chatResponse = response != null ? response.chatResponse() : null;
        Generation result = chatResponse != null ? chatResponse.getResult() : null;
        return result != null ? StringUtils.trimToNull(result.getMetadata().getFinishReason()) : null;
    }

    // the words of the answer, or null when it has none
    private static String said(ChatClientResponse response) {
        ChatResponse chatResponse = response != null ? response.chatResponse() : null;
        Generation result = chatResponse != null ? chatResponse.getResult() : null;
        return result != null ? result.getOutput().getText() : null;
    }

    private static boolean hasToolCalls(ChatClientResponse response) {
        ChatResponse chatResponse = response != null ? response.chatResponse() : null;
        return chatResponse != null && chatResponse.hasToolCalls();
    }

    // the calls run one after another, in the order the model made them
    private Mono<List<ToolResponseMessage.ToolResponse>> callTools(AssistantMessage called) {
        return Flux.fromIterable(called.getToolCalls())
                   .concatMap(toolCall -> Mono.fromCompletionStage(() -> call(toolCall).toCompletionStage())
                                              .map(text -> new ToolResponseMessage.ToolResponse(toolCall.id(), toolCall.name(), text)))
                   .collectList();
    }

    private Future<String> call(AssistantMessage.ToolCall toolCall) {
        // a call the model streams without arguments arrives with none at all
        String input = StringUtils.defaultIfBlank(toolCall.arguments(), "{}");
        return tools.stream()
                    .filter(tool -> tool.getToolDefinition().name().equals(toolCall.name()))
                    .findFirst()
                    .map(tool -> tool.call(input, turn))
                    .orElseGet(() -> {
                        String refusal = "There is no tool named " + toolCall.name();
                        UseTurnStep step = turn.startStep(toolCall.name(), input);
                        step.fail("not offered");
                        step.end(refusal);
                        return Future.succeededFuture(refusal);
                    });
    }
}
