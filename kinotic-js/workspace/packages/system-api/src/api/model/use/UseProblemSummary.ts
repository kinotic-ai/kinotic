import type { UseProblem } from '@/api/model/use/UseProblem'
import type { UseProblemOccurrence } from '@/api/model/use/UseProblemOccurrence'

/**
 * How often a problem of the builds happened in a span of time, and where it happened last.
 */
export interface UseProblemSummary {

    problem: UseProblem

    /**
     * The number of turns it happened in.
     */
    turns: number

    /**
     * The number of conversations those turns belong to.
     */
    conversations: number

    /**
     * The number of organizations those conversations belong to.
     */
    organizations: number

    /**
     * The number of those turns that ended without getting past it.
     */
    unrecoveredTurns: number

    /**
     * The number of those conversations whose latest turn ended without getting past it.
     */
    endedConversations: number

    /**
     * When the latest of those turns started.
     */
    lastSeen: string

    /**
     * The latest of those turns, the most recent first.
     */
    occurrences: UseProblemOccurrence[]
}
