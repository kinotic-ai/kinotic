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
}
