/**
 * What an ExperienceEvent reports.
 */
export enum ExperienceEventType {
    /**
     * A chunk of the assistant's reply, to append to what came before it.
     */
    TEXT = 'TEXT',
    /**
     * A one-line status of what the assistant is doing, such as the service function it is calling.
     */
    PROGRESS = 'PROGRESS',
    /**
     * The assistant wants to take an action that changes something, and waits for the user's decision
     * on the event's approval.
     */
    APPROVAL_REQUIRED = 'APPROVAL_REQUIRED',
    /**
     * The assistant built a view for the user; the event's view is what the page loads.
     */
    VIEW = 'VIEW',
    /**
     * The turn failed; the event's text says why.
     */
    ERROR = 'ERROR'
}
