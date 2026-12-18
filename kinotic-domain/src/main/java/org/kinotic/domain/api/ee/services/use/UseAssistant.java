package org.kinotic.domain.api.ee.services.use;

import org.springframework.ai.chat.client.ChatClient;

import java.util.List;

/**
 * What answers one chat turn: the model, what it is told about its job, and the tools it may call.
 *
 * @param chatClient   the client of the model that answers
 * @param systemPrompt what the model is told before the conversation
 * @param tools        the tools the model may call in the turn, each as the turn's user
 */
public record UseAssistant(ChatClient chatClient, String systemPrompt, List<UseTool> tools) {
}
