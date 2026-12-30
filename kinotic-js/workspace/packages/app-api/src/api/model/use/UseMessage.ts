import type { UseApproval } from '@/api/model/use/UseApproval'
import type { UseMessageRole } from '@/api/model/use/UseMessageRole'
import type { UseStep } from '@/api/model/use/UseStep'
import type { UseTurnOutcome } from '@/api/model/use/UseTurnOutcome'

/**
 * One message of an UseConversation.
 */
export interface UseMessage {

    role: UseMessageRole

    text: string

    /**
     * When the message was added to the conversation: when the user sent it, or when the assistant's reply was
     * recorded; null for a message added before messages were timed.
     */
    sent: string | null

    /**
     * The ids of the views the assistant built or changed in the reply, in the order it showed them; empty for a
     * message of the user.
     */
    viewIds: string[]

    /**
     * The tool calls the assistant made in the reply, in the order it made them; empty for a message of the user.
     */
    steps: UseStep[]

    /**
     * How the turn that produced the reply ended; null for a message of the user.
     */
    outcome: UseTurnOutcome | null
    /**
     * The action the reply waits on the user's decision for; null when it waits on none.
     */
    approval: UseApproval | null
}
