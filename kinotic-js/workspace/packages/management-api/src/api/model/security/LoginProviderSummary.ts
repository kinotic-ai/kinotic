import type { OidcConfigurationType } from '@kinotic-ai/app-api'
import type { OidcProviderType } from '@kinotic-ai/app-api'

/** What a login page, or the user's profile, is told of an OIDC configuration it may start a flow through. */
export interface LoginProviderSummary {
    configurationId: string
    name: string
    provider: OidcProviderType
    type: OidcConfigurationType
}
