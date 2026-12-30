/**
 * What an UseEvent reports.
 */
export enum UseEventType {
    /**
     * A chunk of the assistant's reply, to append to what came before it.
     */
    TEXT = 'TEXT',
    /**
     * A one-line status of what the assistant is doing, such as the service function it is calling.
     */
    PROGRESS = 'PROGRESS',
    /**
     * The assistant wants to take an action that changes something. The turn ends with this event, and
     * the reply carries on once the user decides on the event's approval.
     */
    APPROVAL_REQUIRED = 'APPROVAL_REQUIRED',
    /**
     * The assistant built a view for the user; the event's view is what the page loads.
     */
    VIEW = 'VIEW',
    /**
     * A page for the user to look at beside the conversation, such as the application the assistant just
     * deployed; the event's text is the page's address.
     */
    PREVIEW = 'PREVIEW',
    /**
     * The turn failed; the event's text says why.
     */
    ERROR = 'ERROR'
}
