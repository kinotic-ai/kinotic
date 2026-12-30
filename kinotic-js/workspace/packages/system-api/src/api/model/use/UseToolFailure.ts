/**
 * One tool call of a chat turn that failed, timed out or named a tool the assistant was not offered.
 */
export interface UseToolFailure {

    /**
     * The name of the tool that was called.
     */
    tool: string

    /**
     * What the tool call is called for a person to read, or null when the tool has no such title.
     */
    title: string | null

    /**
     * The first line of what the call answered, which says what went wrong.
     */
    error: string

    /**
     * Whether a later call of the same tool in the turn worked.
     */
    recovered: boolean
}
