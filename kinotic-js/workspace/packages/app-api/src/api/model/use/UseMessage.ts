import type { UseMessageRole } from '@/api/model/use/UseMessageRole'

/**
 * One message of an UseConversation.
 */
export interface UseMessage {

    role: UseMessageRole

    text: string
}
