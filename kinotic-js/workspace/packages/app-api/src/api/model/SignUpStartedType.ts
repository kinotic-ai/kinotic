/**
 * How the person who started a sign-up gets the link that completes it.
 */
export enum SignUpStartedType {
    /** The server emailed the link, so the page tells the person to check their inbox. */
    EMAILED = 'EMAILED',
    /** The server sends no email and answered with the link, which the page shows for the person to open. */
    LINK = 'LINK'
}
