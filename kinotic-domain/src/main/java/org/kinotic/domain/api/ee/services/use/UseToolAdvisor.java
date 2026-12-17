package org.kinotic.domain.api.ee.services.use;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.ai.chat.client.ChatClientMessageAggregator;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisor;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisorChain;
import org.springframework.ai.chat.client.advisor.api.ToolAdvisor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.core.Ordered;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Runs the tools the model calls in one chat turn, and sends their answers back to the model until it answers
 * without calling a tool. A call that waits, on the user's approval or on a build, holds no thread while it does.
 * Takes the place of the tool calling a {@code ChatClient} does itself, which blocks a thread for each call.
 */
@RequiredArgsConstructor
public class UseToolAdvisor implements StreamAdvisor, ToolAdvisor {

    // a model that keeps calling tools without answering is stopped here
    private static final int MAX_TOOL_ROUNDS = 25;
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
        return streamRound(request, chain, request.prompt().getInstructions(), 0);
    }

    // one answer of the model to the messages, followed by the rounds its tool calls lead to
    private Flux<ChatClientResponse> streamRound(ChatClientRequest request, StreamAdvisorChain chain, List<Message> messages,
                                                 int round) {
        ChatClientRequest roundRequest = ChatClientRequest.builder()
                                                          .prompt(new Prompt(messages, request.prompt().getOptions()))
                                                          .context(request.context())
                                                          .build();
        AtomicReference<ChatClientResponse> answer = new AtomicReference<>();
        // the aggregated answer keeps the input and output tokens alone, so the cached part of the input is read
        // from the chunk that reports it
        AtomicLong cacheReadTokens = new AtomicLong();
        AtomicLong cacheWriteTokens = new AtomicLong();
        Flux<ChatClientResponse> chunks = chain.copy(this).nextStream(roundRequest).doOnNext(chunk -> {
            Usage usage = chunk.chatResponse() != null ? chunk.chatResponse().getMetadata().getUsage() : null;
            if (usage != null) {
                if (usage.getCacheReadInputTokens() != null) {
                    cacheReadTokens.set(usage.getCacheReadInputTokens());
                }
                if (usage.getCacheWriteInputTokens() != null) {
                    cacheWriteTokens.set(usage.getCacheWriteInputTokens());
                }
            }
        });
        return AGGREGATOR.aggregateChatClientResponse(chunks, answer::set)
                         // a tool call is the turn's business, and what it leads to is streamed in its place
                         .filter(response -> !hasToolCalls(response))
                         .concatWith(Flux.defer(() -> {
                             ChatClientResponse answered = answer.get();
                             if (answered != null && answered.chatResponse() != null) {
                                 turn.recordUsage(answered.chatResponse().getMetadata(), cacheReadTokens.get(),
                                                  cacheWriteTokens.get());
                             }
                             Flux<ChatClientResponse> ret;
                             if (!hasToolCalls(answer.get())) {
                                 ret = Flux.empty();
                             } else if (round == MAX_TOOL_ROUNDS) {
                                 ret = Flux.error(new IllegalStateException("The assistant called tools " + MAX_TOOL_ROUNDS
                                                                            + " times in a row without answering"));
                             } else {
                                 AssistantMessage called = answer.get().chatResponse().getResults().stream()
                                                                 .map(Generation::getOutput)
                                                                 .filter(AssistantMessage::hasToolCalls)
                                                                 .findFirst()
                                                                 .orElseThrow();
                                 ret = callTools(called)
                                         .flatMapMany(responses -> {
                                             List<Message> next = new ArrayList<>(messages);
                                             next.add(called);
                                             next.add(ToolResponseMessage.builder().responses(responses).build());
                                             return streamRound(request, chain, next, round + 1);
                                         });
                             }
                             return ret;
                         }));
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
                    .orElseGet(() -> Future.succeededFuture("There is no tool named " + toolCall.name()));
    }
}
