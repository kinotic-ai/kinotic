/**
 * How a sign-in method signs a person in.
 */
export enum LoginMethodType {
    /** With an email and a password, which the page offers as a form. */
    PASSWORD = 'PASSWORD',
    /** Through an OIDC provider, which the page offers as a button that starts a sign-in through it. */
    OIDC = 'OIDC'
}
