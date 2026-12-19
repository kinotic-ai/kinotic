import type { UseTurnFlagType } from '@/api/model/use/UseTurnFlagType'

/**
 * An issue the assistant reported in a chat turn for the people who review conversations: something the user
 * asked for that Kinotic cannot do, or something the user said is wrong with what the assistant built.
 */
export interface UseReportedIssue {
    /**
     * What the turn is flagged with for the issue: {@link UseTurnFlagType.MISSING_FEATURE} or
     * {@link UseTurnFlagType.WRONG_RESULT}.
     */
    flag: UseTurnFlagType

    /**
     * What the issue is, named in a few words: the thing Kinotic cannot do, or the thing that is wrong.
     */
    subject: string

    /**
     * What the user wanted or said, in a sentence or two.
     */
    detail: string
}
