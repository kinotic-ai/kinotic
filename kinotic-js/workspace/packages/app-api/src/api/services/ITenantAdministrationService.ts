import type { IKinotic, IServiceProxy } from '@kinotic-ai/core'
import { FunctionalIterablePage, type IterablePage, type Page, type Pageable } from '@kinotic-ai/core'
import type { ApplicationParticipantIdentity } from '@/api/model/security/ApplicationParticipantIdentity'
import type { Grant } from '@/api/model/security/Grant'
import type { RoleDefinition } from '@/api/model/security/RoleDefinition'
import type { Subject } from '@/api/model/security/Subject'
import type { TenantOidcConfiguration } from '@/api/model/security/TenantOidcConfiguration'

/**
 * What the administrators of a tenant of an application do for their own tenant: decide who its users are, what
 * roles they hold in it, and which sign-in providers its login offers. Every function acts on the tenant of the
 * calling application user and reaches no other tenant; the built-in `tenant.admin` role holds every permission the
 * functions need. An application's own UI calls the service for its customers' administrators.
 */
export interface ITenantAdministrationService {

    /** The users of the caller's tenant, the ones invited and not yet signed in among them, marked pending. */
    findUsers(pageable: Pageable): Promise<IterablePage<ApplicationParticipantIdentity>>

    /**
     * Adds a user to the caller's tenant at an email address and emails the address an invitation to claim it,
     * naming the caller as its sender. The user is pending until the address accepts, and can be granted roles
     * meanwhile. Fails when the application's tenants are the system's, each of which has one user, when the
     * application already has a user at the address, or when the application's login offers no way to accept.
     * @param email the address invited
     * @param displayName the name the user is shown by until they give their own, or null
     * @return the user, pending
     */
    inviteUser(email: string, displayName: string | null): Promise<ApplicationParticipantIdentity>

    /** Emails the invitation of a pending user of the caller's tenant again, or a new one when it has expired. */
    resendInvitation(userId: string): Promise<void>

    /** Lets a user of the caller's tenant sign in, or stops them. The caller cannot stop themselves. */
    setUserEnabled(userId: string, enabled: boolean): Promise<void>

    /**
     * Removes a user of the caller's tenant, with its sign-in methods, the roles it was granted and the invitation
     * it never accepted. The caller cannot remove themselves.
     */
    removeUser(userId: string): Promise<void>

    /**
     * The roles the caller may grant in its tenant: the built-in roles of the tenant, and the roles of the
     * application its developers let a tenant's administrators grant.
     */
    findRoles(): Promise<RoleDefinition[]>

    /** The grants made on the caller's tenant, to its users and to the tenant as a whole. */
    findGrants(): Promise<Grant[]>

    /**
     * Grants one of {@link findRoles} on the caller's tenant, to one of its users or, with a subject naming the
     * tenant, to every user it has or will have. The holder has what the role bundles within the tenant.
     * @param subject a user of the caller's tenant, or the tenant itself
     * @param roleId the role
     * @return the grant
     */
    grant(subject: Subject, roleId: string): Promise<Grant>

    /**
     * Revokes a grant of one of {@link findRoles} made on the caller's tenant. The caller cannot revoke a grant made
     * to themselves.
     * @param grantId the grant, as {@link findGrants} lists it
     */
    revoke(grantId: string): Promise<void>

    /** The sign-in providers the caller's tenant configured for its own login, enabled or not, oldest first. */
    findSignInProviders(): Promise<TenantOidcConfiguration[]>

    /**
     * The URL the provider of the tenant's configuration `id` must be given as its redirect URI before a sign-in
     * through the configuration succeeds, or null when the tenant has no configuration by that id.
     */
    findSignInProviderCallbackUrl(id: string): Promise<string | null>

    /**
     * Saves a sign-in provider of the caller's tenant, new or changed, offered at the tenant's login beside what the
     * application offers. The configuration names a provider kind and the tenant's account there, from which its
     * authority is derived on every save; its organization, application and tenant are the caller's, whatever it
     * carried. With `createUserOnSignIn` on, an identity the provider verifies becomes a user of the tenant on its
     * first sign-in.
     * @param configuration the configuration
     * @param clientSecret the client secret's value, or null or blank to keep the secret held for the configuration,
     *                     if any; a new configuration saved without one is a public client
     * @return the configuration as saved, with its id
     */
    saveSignInProvider(configuration: TenantOidcConfiguration, clientSecret: string | null): Promise<TenantOidcConfiguration>

    /**
     * Deletes the tenant's sign-in provider `id` and the client secret held for it; nothing happens for an id the
     * tenant has no configuration by.
     */
    deleteSignInProvider(id: string): Promise<void>

}

export class TenantAdministrationService implements ITenantAdministrationService {

    private readonly serviceProxy: IServiceProxy

    constructor(kinotic: IKinotic) {
        this.serviceProxy = kinotic.serviceProxy('app-api~org.kinotic.app.api.services.TenantAdministrationService')
    }

    public async findUsers(pageable: Pageable): Promise<IterablePage<ApplicationParticipantIdentity>> {
        const page = await this.findUsersPage(pageable)
        return new FunctionalIterablePage(pageable, page, next => this.findUsersPage(next))
    }

    public inviteUser(email: string, displayName: string | null): Promise<ApplicationParticipantIdentity> {
        return this.serviceProxy.invoke('inviteUser', [email, displayName])
    }

    public resendInvitation(userId: string): Promise<void> {
        return this.serviceProxy.invoke('resendInvitation', [userId])
    }

    public setUserEnabled(userId: string, enabled: boolean): Promise<void> {
        return this.serviceProxy.invoke('setUserEnabled', [userId, enabled])
    }

    public removeUser(userId: string): Promise<void> {
        return this.serviceProxy.invoke('removeUser', [userId])
    }

    public findRoles(): Promise<RoleDefinition[]> {
        return this.serviceProxy.invoke('findRoles', [])
    }

    public findGrants(): Promise<Grant[]> {
        return this.serviceProxy.invoke('findGrants', [])
    }

    public grant(subject: Subject, roleId: string): Promise<Grant> {
        return this.serviceProxy.invoke('grant', [subject, roleId])
    }

    public revoke(grantId: string): Promise<void> {
        return this.serviceProxy.invoke('revoke', [grantId])
    }

    public findSignInProviders(): Promise<TenantOidcConfiguration[]> {
        return this.serviceProxy.invoke('findSignInProviders', [])
    }

    public findSignInProviderCallbackUrl(id: string): Promise<string | null> {
        return this.serviceProxy.invoke('findSignInProviderCallbackUrl', [id])
    }

    public saveSignInProvider(configuration: TenantOidcConfiguration, clientSecret: string | null): Promise<TenantOidcConfiguration> {
        return this.serviceProxy.invoke('saveSignInProvider', [configuration, clientSecret])
    }

    public deleteSignInProvider(id: string): Promise<void> {
        return this.serviceProxy.invoke('deleteSignInProvider', [id])
    }

    private findUsersPage(pageable: Pageable): Promise<Page<ApplicationParticipantIdentity>> {
        return this.serviceProxy.invoke('findUsers', [pageable])
    }

}
