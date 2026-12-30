package org.kinotic.domain.api.ee.services.use;

import org.springframework.ai.chat.client.ChatClient;

import io.vertx.core.Future;
import org.kinotic.domain.api.model.use.UseTranscriptEntry;
import org.kinotic.domain.api.model.use.UseTurnRecord;

import java.util.List;
import java.util.function.BiFunction;

/**
 * What answers one chat turn: the model, what it is told about its job, and the tools it may call.
 *
 * @param chatClient        the client of the model that answers
 * @param systemPrompt      what the model is told before the conversation
 * @param tools             the tools the model may call in the turn, each as the turn's user
 * @param confirmingChanges whether a tool call that creates or replaces something, and so removes nothing, waits
 *                          for the user's approval
 * @param turnRecorder      given the record of the turn and everything the assistant said and did in it, once
 *                          the turn has ended, however it ended; the turn's stream completes and its conversation
 *                          takes its next message once the returned future has, whether it succeeds or fails
 */
public record UseAssistant(ChatClient chatClient, String systemPrompt, List<UseTool> tools, boolean confirmingChanges,
                           BiFunction<UseTurnRecord, List<UseTranscriptEntry>, Future<Void>> turnRecorder) {
}
