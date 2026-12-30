import type {SessionEndType} from '@/api/security/SessionEndType'

/**
 * The end of a session that its client did not ask for.
 */
export interface SessionEnd {
    /** Whether the page was signed out or only its connection was lost. */
    type: SessionEndType
    /** The failure that ended the connection; its {@code cause} chain leads to the server's own reason. */
    cause: Error
}
