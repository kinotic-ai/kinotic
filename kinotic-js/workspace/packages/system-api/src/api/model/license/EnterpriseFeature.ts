/**
 * The Enterprise Features a Kinotic Enterprise License key turns on.
 */
export enum EnterpriseFeature {
    /** Azure Key Vault secret storage. */
    AZURE_KEY_VAULT = 'AZURE_KEY_VAULT',
    /** Okta and Microsoft Entra sign-in through an organization's own client. */
    ENTERPRISE_IDENTITY_PROVIDERS = 'ENTERPRISE_IDENTITY_PROVIDERS',
    /**
     * The User Specific Experience, where an application's users shape the application with Kin, its assistant,
     * and an organization's members work with Kin in the organization's portal.
     */
    USER_SPECIFIC_EXPERIENCE = 'USER_SPECIFIC_EXPERIENCE'
}
