import type { LoginMethodType } from '@/api/model/LoginMethodType'

/**
 * A sign-in method an application's login offers, as its login and sign-up pages render it.
 */
export interface LoginMethod {
    /** The id of the configuration offered; an OIDC method's starts a sign-in through it. */
    configurationId: string
    type: LoginMethodType
    /** The name the page shows for the method. */
    name: string
    /** The key of the OIDC provider kind ({@code google}, {@code azure-ad}, {@code okta}, …), for branding, or null for an email and a password. */
    provider: string | null
    /**
     * Whether a person who has no user yet becomes one: with an email and a password, by signing up with
     * them, or through an OIDC provider, on the first sign-in of a person it verifies.
     */
    signUp: boolean
}
