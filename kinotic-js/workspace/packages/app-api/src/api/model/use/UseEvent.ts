import type { UseApproval } from '@/api/model/use/UseApproval'
import type { UseEventType } from '@/api/model/use/UseEventType'
import type { UseViewInfo } from '@/api/model/use/UseViewInfo'

/**
 * One event of a chat turn with the Kinotic assistant.
 */
export interface UseEvent {

    type: UseEventType

    /**
     * The reply chunk, status line or error message, or null for APPROVAL_REQUIRED and VIEW.
     */
    text: string | null

    /**
     * The action waiting for the user's decision for APPROVAL_REQUIRED, otherwise null.
     */
    approval: UseApproval | null

    /**
     * The view the assistant built for VIEW, otherwise null.
     */
    view: UseViewInfo | null

    /**
     * When the event happened, in epoch milliseconds.
     */
    timestamp: number
}
