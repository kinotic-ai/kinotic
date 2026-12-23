/**
 * An action the assistant wants to take for the user, which waits for the user to approve or decline it.
 */
export interface UseApproval {

    /**
     * Names the approval in the user's decision.
     */
    id: string
    /**
     * The name of the tool the action calls.
     */
    tool: string

    /**
     * The display title of the action, such as the service and function it calls.
     */
    title: string

    /**
     * The arguments the action is taken with, as a JSON object.
     */
    arguments: string

    /**
     * Whether the action may delete or overwrite data.
     */
    destructive: boolean
}
