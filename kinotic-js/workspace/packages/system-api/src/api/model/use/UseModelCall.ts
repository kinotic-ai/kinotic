/**
 * One answer a model gave during a chat turn: when it was asked for, how it ended and what it used.
 */
export interface UseModelCall {

    /**
     * When the model was asked.
     */
    started: string

    /**
     * How long the answer took to stream to its end, in milliseconds.
     */
    durationMs: number

    /**
     * Why the model stopped, as the provider names it; null for an answer that failed before it finished.
     */
    finishReason: string | null

    /**
     * Whether the answer reached the model's output limit, so that it stopped unfinished and none of its tool
     * calls ran.
     */
    cutOff: boolean

    /**
     * The tokens of the prompt that were neither read from the provider's cache nor written to it.
     */
    inputTokens: number

    /**
     * The tokens of the prompt read from the provider's cache.
     */
    cacheReadTokens: number

    /**
     * The tokens of the prompt written to the provider's cache.
     */
    cacheWriteTokens: number

    /**
     * The tokens the model generated.
     */
    outputTokens: number
}
