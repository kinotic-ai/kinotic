import type { ExperienceApproval } from '@/api/model/experience/ExperienceApproval'
import type { ExperienceEventType } from '@/api/model/experience/ExperienceEventType'
import type { ExperienceViewInfo } from '@/api/model/experience/ExperienceViewInfo'

/**
 * One event of a chat turn with the Kinotic assistant.
 */
export interface ExperienceEvent {

    type: ExperienceEventType

    /**
     * The reply chunk, status line or error message, or null for APPROVAL_REQUIRED and VIEW.
     */
    text: string | null

    /**
     * The action waiting for the user's decision for APPROVAL_REQUIRED, otherwise null.
     */
    approval: ExperienceApproval | null

    /**
     * The view the assistant built for VIEW, otherwise null.
     */
    view: ExperienceViewInfo | null

    /**
     * When the event happened, in epoch milliseconds.
     */
    timestamp: number
}
