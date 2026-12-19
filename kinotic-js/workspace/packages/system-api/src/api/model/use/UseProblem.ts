import type { UseTurnFlagType } from '@/api/model/use/UseTurnFlagType'

/**
 * One thing that goes wrong in the turns in which applications are built with Kin, as it is told apart from the
 * others: a flag a turn carries, a tool call that fails in one way, or one thing users ask for that Kinotic cannot
 * do.
 */
export interface UseProblem {

    /**
     * What a turn with the problem is flagged with; TOOL_FAILED for a failing tool call.
     */
    flag: UseTurnFlagType

    /**
     * The name of the tool whose call fails, or null for a flag.
     */
    tool: string | null

    /**
     * What the tool call is called for a person to read, or null when the tool has no such title.
     */
    toolTitle: string | null

    /**
     * What the failing call answers, with the names, paths, ids and numbers that differ from one failure to the
     * next left out; for MISSING_FEATURE, what Kinotic cannot do, as the assistant named it; null for any other
     * flag.
     */
    signature: string | null
}
