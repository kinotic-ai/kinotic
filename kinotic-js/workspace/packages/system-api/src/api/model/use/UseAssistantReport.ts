import type { UseTurnFlagType } from '@/api/model/use/UseTurnFlagType'

/**
 * Something the assistant reported about a chat turn for the people who review conversations.
 */
export interface UseAssistantReport {
    /**
     * What the turn is flagged with for the report: {@link UseTurnFlagType.MISSING_FEATURE} or
     * {@link UseTurnFlagType.WRONG_RESULT}.
     */
    flag: UseTurnFlagType

    /**
     * What the report is about, named in a few words: the thing Kinotic cannot do, or the thing that is wrong.
     */
    subject: string

    /**
     * What the user wanted or said, in a sentence or two.
     */
    detail: string
}
