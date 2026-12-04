package org.kinotic.app.internal.api.ee.services;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

/**
 * The tools the assistant keeps the preferences of the user of a chat turn with: it remembers what the user asks
 * it to, and forgets a preference the user takes back. The preferences themselves reach the assistant with every
 * turn's prompt.
 */
@Component
@RequiredArgsConstructor
public class ExperiencePreferenceTools {

    private static final Duration CALL_TIMEOUT = Duration.ofSeconds(30);

    private final ExperiencePreferenceService preferenceService;

    /**
     * @return the preference tools, which hold no user: each call takes its user from its chat turn
     */
    public List<ToolCallback> tools() {
        return List.of(
                ExperienceFunctionTool.create("savePreference", "Remember a preference",
                     "Remembers a preference the user stated, so you follow it in every later conversation. Call this "
                             + "only when the user asks you to remember something or states how they always want things.",
                     "{\"type\": \"object\", \"properties\": {\"text\": {\"type\": \"string\", \"description\": "
                             + "\"The preference in one sentence, in the user's words\"}}, \"required\": [\"text\"]}",
                     CALL_TIMEOUT,
                     (input, turn) -> preferenceService.savePreference(turn.getParticipant(), (String) input.get("text"))
                                                       .map(saved -> "Remembered as preference " + saved.getId())),
                ExperienceFunctionTool.create("deletePreference", "Forget a preference",
                     "Forgets one of the user's preferences. Call this when the user takes a preference back or replaces it.",
                     "{\"type\": \"object\", \"properties\": {\"preferenceId\": {\"type\": \"string\", \"description\": "
                             + "\"The id of the preference, as the prompt lists it\"}}, \"required\": [\"preferenceId\"]}",
                     CALL_TIMEOUT,
                     (input, turn) -> preferenceService.deletePreference(turn.getParticipant(), (String) input.get("preferenceId"))
                                                       .map(v -> "Forgotten")));
    }
}
