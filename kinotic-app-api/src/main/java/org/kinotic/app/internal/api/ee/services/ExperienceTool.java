package org.kinotic.app.internal.api.ee.services;

import io.vertx.core.Future;
import org.springframework.ai.tool.ToolCallback;

/**
 * A tool the assistant has in a chat turn. The model is told of the tool by its definition, and
 * {@link ExperienceToolAdvisor} runs a call of it for the {@link ExperienceTurn} the call belongs to, without
 * holding a thread while the call waits.
 */
public interface ExperienceTool extends ToolCallback {

    /**
     * Answers one call of the tool, made as the user of the turn.
     *
     * @param toolInput the call's arguments, a JSON object
     * @param turn      the chat turn the call belongs to
     * @return the text to answer the model with, which says what went wrong when the call failed
     */
    Future<String> call(String toolInput, ExperienceTurn turn);

    @Override
    default String call(String toolInput) {
        throw new UnsupportedOperationException("A tool of the assistant is called for a chat turn");
    }
}
