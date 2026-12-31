package org.kinotic.test.support.kinotic;

import io.vertx.core.Future;
import io.vertx.core.Promise;
import io.vertx.core.http.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.kinotic.domain.api.model.llm.LlmConfiguration;
import org.kinotic.domain.api.model.llm.LlmProviderType;
import org.kinotic.domain.api.model.security.participant.ScopedParticipant;
import org.kinotic.domain.api.model.use.UseEvent;
import org.kinotic.system.api.services.LlmConfigurationService;
import org.springframework.beans.factory.annotation.Autowired;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Base of the tests of a chat turn of the User Specific Experience, which serves the model the turn is answered by
 * over the OpenAI wire format. The model answers every message with {@link #REPLY}, streamed in two chunks, except
 * a message a test gave to {@link #modelCallsTool}, which it answers by calling that tool until the completion
 * carries the tool's answer.
 */
public abstract class UseChatTestBase extends KinoticTestBase {

    protected static final String REPLY = "You have three late orders.";
    // the configuration the User Specific Experience reads its model from
    private static final String LLM_CONFIGURATION_NAME = "user-specific-experience";
    // words of the message a model is sent after an answer of it was cut off
    private static final String CUT_OFF_NOTICE = "reached the output limit";

    @Autowired
    private LlmConfigurationService llmConfigurations;

    // the tool call chunk the model answers a message with, by the message
    private final Map<String, String> toolCalls = new ConcurrentHashMap<>();
    // the messages the model's first answer to is cut off at its output limit
    private final Set<String> cutOffs = ConcurrentHashMap.newKeySet();
    // completed when the model is first asked a message, with what has it answer, by the message
    private final Map<String, Promise<Runnable>> waits = new ConcurrentHashMap<>();
    // the completion the model was last sent a tool's answer in
    private volatile String toolAnswerCompletion;
    private HttpServer model;

    @BeforeEach
    public void serveModel() throws Exception {
        model = await(vertx.createHttpServer()
                           .requestHandler(request -> request.body().onSuccess(body -> {
                               String completion = body.toString();
                               String toolCall = toolCalls.entrySet().stream()
                                                          .filter(call -> completion.contains(call.getKey()))
                                                          .map(Map.Entry::getValue)
                                                          .findFirst().orElse(null);
                               String chunks;
                               if (cutOffs.stream().anyMatch(completion::contains) && !completion.contains(CUT_OFF_NOTICE)) {
                                   chunks = chunk("I will ", null) + chunk(null, "length");
                               } else if (toolCall != null && !completion.contains("tool_call_id")) {
                                   chunks = toolCall + chunk(null, "tool_calls");
                               } else {
                                   if (completion.contains("tool_call_id")) {
                                       toolAnswerCompletion = completion;
                                   }
                                   chunks = chunk("You have three ", null) + chunk("late orders.", null) + chunk(null, "stop");
                               }
                               Runnable answer = () -> request.response().putHeader("Content-Type", "text/event-stream")
                                                              .end(chunks + "data: [DONE]\n\n");
                               Promise<Runnable> wait = waits.entrySet().stream()
                                                             .filter(waiting -> completion.contains(waiting.getKey()))
                                                             .map(Map.Entry::getValue)
                                                             .findFirst().orElse(null);
                               if (wait == null || !wait.tryComplete(answer)) {
                                   answer.run();
                               }
                           }))
                           .listen(0, "localhost"));
        configureModel(LLM_CONFIGURATION_NAME);
    }

    /**
     * Has the LLM configuration of the name answered by the served model, for a test to {@link #removeModel} when
     * the name is not the one every chat turn is answered through.
     */
    protected void configureModel(String configurationName) throws Exception {
        LlmConfiguration existing = await(llmConfigurations.findByName(configurationName));
        LlmConfiguration configuration = existing != null ? existing : new LlmConfiguration().setName(configurationName);
        await(llmConfigurations.save(configuration.setProvider(LlmProviderType.OPENAI)
                                                  .setModel("test-model")
                                                  .setEndpoint("http://localhost:" + model.actualPort() + "/v1"),
                                     "sk-test-" + suffix()));
    }

    protected void removeModel(String configurationName) throws Exception {
        LlmConfiguration existing = await(llmConfigurations.findByName(configurationName));
        if (existing != null) {
            await(llmConfigurations.deleteById(existing.getId()));
        }
    }

    @AfterEach
    public void stopModel() throws Exception {
        await(model.close());
    }

    /**
     * Has the served model answer a message by calling a tool.
     *
     * @param message          text of the user's message
     * @param function         the name of the tool
     * @param escapedArguments the tool's arguments, as JSON escaped for a JSON string
     */
    protected void modelCallsTool(String message, String function, String escapedArguments) {
        toolCalls.put(message, toolCallChunk(function, escapedArguments));
    }

    /**
     * Has the served model's first answer to a message stop at its output limit, and its next answer be the reply.
     *
     * @param message text of the user's message
     */
    protected void modelIsCutOff(String message) {
        cutOffs.add(message);
    }

    /**
     * Has the served model hold its first answer to a message.
     *
     * @param message text of the user's message
     * @return completes once the model is asked the message, with what has the model answer it
     */
    protected Future<Runnable> modelWaits(String message) {
        Promise<Runnable> ret = Promise.promise();
        waits.put(message, ret);
        return ret.future();
    }

    /**
     * @return the completion request the model was last sent a tool's answer in, or null when it was sent none
     */
    protected String toolAnswerCompletion() {
        return toolAnswerCompletion;
    }

    // the events of the turn the call returns, made as the user, once its stream has completed
    protected List<UseEvent> turn(ScopedParticipant user, Supplier<Flux<UseEvent>> call) throws Exception {
        CompletableFuture<List<UseEvent>> events =
                await(runAs(user, () -> Future.succeededFuture(call.get().collectList().toFuture())));
        return events.get(60, TimeUnit.SECONDS);
    }

    protected static String describe(List<UseEvent> events) {
        return events.stream().map(event -> event.getType() + ":" + event.getText()).collect(Collectors.joining(", "));
    }

    // one chat completion chunk of the OpenAI streaming wire format
    private static String chunk(String content, String finishReason) {
        String delta = content != null ? "{\"role\":\"assistant\",\"content\":\"" + content + "\"}" : "{}";
        String finish = finishReason != null ? "\"" + finishReason + "\"" : "null";
        return "data: {\"id\":\"chatcmpl-test\",\"object\":\"chat.completion.chunk\",\"created\":1,\"model\":\"test-model\","
               + "\"choices\":[{\"index\":0,\"delta\":" + delta + ",\"finish_reason\":" + finish + "}]}\n\n";
    }

    // one chat completion chunk in which the model calls a function with the arguments, given as escaped JSON
    private static String toolCallChunk(String function, String escapedArguments) {
        return "data: {\"id\":\"chatcmpl-test\",\"object\":\"chat.completion.chunk\",\"created\":1,\"model\":\"test-model\","
               + "\"choices\":[{\"index\":0,\"delta\":{\"role\":\"assistant\",\"tool_calls\":[{\"index\":0,\"id\":\"call_1\","
               + "\"type\":\"function\",\"function\":{\"name\":\"" + function + "\",\"arguments\":\"" + escapedArguments
               + "\"}}]},\"finish_reason\":null}]}\n\n";
    }
}
