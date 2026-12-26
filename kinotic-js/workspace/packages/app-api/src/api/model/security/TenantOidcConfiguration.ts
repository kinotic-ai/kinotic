import type { OidcConfigurationType } from '@/api/model/security/OidcConfigurationType'
import type { OwnedOidcConfiguration } from '@/api/model/security/OwnedOidcConfiguration'

/**
 * A sign-in provider offered at the login of one tenant of an application, for that tenant's users: the tenant's own
 * identity provider.
 */
export interface TenantOidcConfiguration extends OwnedOidcConfiguration {
    type: OidcConfigurationType.TENANT
}
