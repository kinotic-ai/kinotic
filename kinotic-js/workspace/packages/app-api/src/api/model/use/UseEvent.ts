import type { UseApproval } from '@/api/model/use/UseApproval'
import type { UseEventType } from '@/api/model/use/UseEventType'
import type { UseViewInfo } from '@/api/model/use/UseViewInfo'

/**
 * One event of a chat turn with Kin.
 */
export interface UseEvent {

    type: UseEventType

    /**
     * The reply chunk, status line, error message or the address of a PREVIEW, or null for APPROVAL_REQUIRED and VIEW.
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
