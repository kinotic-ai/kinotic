package org.kinotic.domain.api.model.use;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.util.Date;

/**
 * One answer a model gave during a chat turn: when it was asked for, how it ended and what it used.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class UseModelCall {

    /**
     * When the model was asked.
     */
    private Date started;

    /**
     * How long the answer took to stream to its end, in milliseconds.
     */
    private long durationMs;

    /**
     * Why the model stopped, as the provider names it; null for an answer that failed before it finished.
     */
    private String finishReason;

    /**
     * Whether the answer reached the model's output limit, so that it stopped unfinished and none of its tool
     * calls ran.
     */
    private boolean cutOff;

    /**
     * The tokens of the prompt that were neither read from the provider's cache nor written to it.
     */
    private long inputTokens;

    /**
     * The tokens of the prompt read from the provider's cache.
     */
    private long cacheReadTokens;

    /**
     * The tokens of the prompt written to the provider's cache.
     */
    private long cacheWriteTokens;

    /**
     * The tokens the model generated.
     */
    private long outputTokens;
}
