/**
 * How a session ended when its client did not end it.
 */
export enum SessionEndType {
    /** The gateway holds no login for the page any more: the session expired, the user signed out elsewhere, or the user was disabled. */
    SIGNED_OUT = 'SIGNED_OUT',
    /** The connection ended for good while the gateway still holds the page's login, or while it gives no answer. */
    CONNECTION_LOST = 'CONNECTION_LOST'
}
