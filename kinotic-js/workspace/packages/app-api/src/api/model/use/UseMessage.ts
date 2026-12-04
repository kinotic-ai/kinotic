import type { UseMessageRole } from '@/api/model/use/UseMessageRole'

/**
 * One message of an UseConversation.
 */
export interface UseMessage {

    role: UseMessageRole

    text: string

    /**
     * The ids of the views the assistant built or changed in the reply, in the order it showed them; empty for a
     * message of the user.
     */
    viewIds: string[]
}
