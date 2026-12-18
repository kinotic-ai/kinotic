/**
 * One tool call the assistant made while answering, kept with the reply so a later turn knows what was done.
 */
export interface UseStep {

    /**
     * The name of the tool that was called.
     */
    tool: string

    /**
     * The start of the arguments the tool was called with, as JSON.
     */
    input: string

    /**
     * The start of what the tool answered, which says what went wrong when the call failed or was declined.
     */
    result: string

    /**
     * When the call started; null for a call recorded before calls were timed.
     */
    started: string | null

    /**
     * How long the call took to answer, in milliseconds, which includes the time it waited for the user's
     * approval; null for a call recorded before calls were timed.
     */
    durationMs: number | null

    /**
     * Whether the call failed, timed out or named a tool the assistant was not offered.
     */
    failed: boolean
}
