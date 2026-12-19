/**
 * One turn in which a problem of the builds happened.
 */
export interface UseProblemOccurrence {

    /**
     * The organization the turn's conversation belongs to.
     */
    organizationId: string

    conversationId: string

    /**
     * The application built in the conversation.
     */
    applicationId: string

    /**
     * The conversation's title.
     */
    title: string | null

    /**
     * The position of the turn in the turns of the conversation's review.
     */
    turn: number

    /**
     * When the turn started.
     */
    started: string

    /**
     * What the failing tool call answered, its first line; for a problem the assistant reported, what it reported
     * the user wanted or said; null for any other flag.
     */
    error: string | null

    /**
     * Whether the turn got past the problem: a later call of the same tool worked, or the flag is one the turn
     * went on after.
     */
    recovered: boolean

    /**
     * Whether the turn is the latest of its conversation.
     */
    latestTurn: boolean
}
