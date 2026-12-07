import { Application,
         Organization,
         Project,
         SYSTEM_API_ZONE,
         type ApplicationParticipantIdentity,
         type OrganizationParticipantIdentity,
         type PendingInviteSummary } from '@kinotic-ai/management-api'
import type { IKinotic, IServiceProxy, Page, Pageable } from '@kinotic-ai/core'

/**
 * Cross-organization reads for system users. Published in the system zone, which only
 * SYSTEM participants may address, so every method takes the target organization explicitly
 * instead of resolving it from the caller's scope.
 */
export interface ISystemOrganizationService {

    findOrganizations(pageable: Pageable): Promise<Page<Organization>>

    searchOrganizations(searchText: string, pageable: Pageable): Promise<Page<Organization>>

    /** Resolves null when no organization has the given id. */
    findOrganizationById(organizationId: string): Promise<Organization | null>

    countOrganizations(): Promise<number>

    /**
     * Counts the people who signed in with GitHub to found an organization and never finished: their sign-up expired
     * before they named the organization, and their GitHub identity signs in to no organization. A person who started
     * more than once counts once.
     */
    countUnfinishedGitHubSignUps(): Promise<number>

    findApplications(organizationId: string, pageable: Pageable): Promise<Page<Application>>

    findProjects(organizationId: string, pageable: Pageable): Promise<Page<Project>>

    findMembers(organizationId: string, pageable: Pageable): Promise<Page<OrganizationParticipantIdentity>>

    searchMembers(searchText: string, organizationId: string, pageable: Pageable): Promise<Page<OrganizationParticipantIdentity>>

    findApplicationUsers(organizationId: string, applicationId: string, pageable: Pageable): Promise<Page<ApplicationParticipantIdentity>>

    searchApplicationUsers(searchText: string, organizationId: string, applicationId: string, pageable: Pageable): Promise<Page<ApplicationParticipantIdentity>>

    findPendingInvites(organizationId: string, applicationId: string | null, pageable: Pageable): Promise<Page<PendingInviteSummary>>

}

export class SystemOrganizationService implements ISystemOrganizationService {

    private readonly serviceProxy: IServiceProxy

    constructor(kinotic: IKinotic) {
        this.serviceProxy = kinotic.serviceProxy(`${SYSTEM_API_ZONE}~org.kinotic.system.api.services.SystemOrganizationService`)
    }

    public findOrganizations(pageable: Pageable): Promise<Page<Organization>> {
        return this.serviceProxy.invoke('findOrganizations', [pageable])
    }

    public searchOrganizations(searchText: string, pageable: Pageable): Promise<Page<Organization>> {
        return this.serviceProxy.invoke('searchOrganizations', [searchText, pageable])
    }

    public findOrganizationById(organizationId: string): Promise<Organization | null> {
        return this.serviceProxy.invoke('findOrganizationById', [organizationId])
    }

    public countOrganizations(): Promise<number> {
        return this.serviceProxy.invoke('countOrganizations', [])
    }

    public countUnfinishedGitHubSignUps(): Promise<number> {
        return this.serviceProxy.invoke('countUnfinishedGitHubSignUps', [])
    }

    public findApplications(organizationId: string, pageable: Pageable): Promise<Page<Application>> {
        return this.serviceProxy.invoke('findApplications', [organizationId, pageable])
    }

    public findProjects(organizationId: string, pageable: Pageable): Promise<Page<Project>> {
        return this.serviceProxy.invoke('findProjects', [organizationId, pageable])
    }

    public findMembers(organizationId: string, pageable: Pageable): Promise<Page<OrganizationParticipantIdentity>> {
        return this.serviceProxy.invoke('findMembers', [organizationId, pageable])
    }

    public searchMembers(searchText: string, organizationId: string, pageable: Pageable): Promise<Page<OrganizationParticipantIdentity>> {
        return this.serviceProxy.invoke('searchMembers', [searchText, organizationId, pageable])
    }

    public findApplicationUsers(organizationId: string, applicationId: string, pageable: Pageable): Promise<Page<ApplicationParticipantIdentity>> {
        return this.serviceProxy.invoke('findApplicationUsers', [organizationId, applicationId, pageable])
    }

    public searchApplicationUsers(searchText: string, organizationId: string, applicationId: string, pageable: Pageable): Promise<Page<ApplicationParticipantIdentity>> {
        return this.serviceProxy.invoke('searchApplicationUsers', [searchText, organizationId, applicationId, pageable])
    }

    public findPendingInvites(organizationId: string, applicationId: string | null, pageable: Pageable): Promise<Page<PendingInviteSummary>> {
        return this.serviceProxy.invoke('findPendingInvites', [organizationId, applicationId, pageable])
    }

}
