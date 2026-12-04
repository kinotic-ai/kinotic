import type { ExperienceMessageRole } from '@/api/model/experience/ExperienceMessageRole'

/**
 * One message of an ExperienceConversation.
 */
export interface ExperienceMessage {

    role: ExperienceMessageRole

    text: string
}
