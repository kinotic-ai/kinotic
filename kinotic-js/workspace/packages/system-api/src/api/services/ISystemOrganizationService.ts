import { Application,
         Organization,
         Project,
         SYSTEM_API_ZONE,
         type ApplicationParticipantIdentity,
         type JobRun,
         type OrganizationParticipantIdentity,
         type PendingInviteSummary,
         type UiDeployment } from '@kinotic-ai/management-api'
import type { IKinotic, IServiceProxy, Page, Pageable } from '@kinotic-ai/core'

/**
 * Cross-organization reads for system users, and the delete of an organization. Published in the system zone, which only
 * SYSTEM participants may address, so every method takes the target organization explicitly
 * instead of resolving it from the caller's scope.
 */
export interface ISystemOrganizationService {

    findOrganizations(pageable: Pageable): Promise<Page<Organization>>

    searchOrganizations(searchText: string, pageable: Pageable): Promise<Page<Organization>>

    /** Resolves null when no organization has the given id. */
    findOrganizationById(organizationId: string): Promise<Organization | null>

    countOrganizations(): Promise<number>

    findApplications(organizationId: string, pageable: Pageable): Promise<Page<Application>>

    findProjects(organizationId: string, pageable: Pageable): Promise<Page<Project>>

    /** The UI deployments of all the projects of one of the organization's applications, ordered by UI name. */
    findApplicationUiDeployments(organizationId: string, applicationId: string): Promise<UiDeployment[]>

    /** The UI deployments of one of the organization's projects, ordered by UI name. */
    findProjectUiDeployments(organizationId: string, projectId: string): Promise<UiDeployment[]>

    findMembers(organizationId: string, pageable: Pageable): Promise<Page<OrganizationParticipantIdentity>>

    searchMembers(searchText: string, organizationId: string, pageable: Pageable): Promise<Page<OrganizationParticipantIdentity>>

    findApplicationUsers(organizationId: string, applicationId: string, pageable: Pageable): Promise<Page<ApplicationParticipantIdentity>>

    searchApplicationUsers(searchText: string, organizationId: string, applicationId: string, pageable: Pageable): Promise<Page<ApplicationParticipantIdentity>>

    findPendingInvites(organizationId: string, applicationId: string | null, pageable: Pageable): Promise<Page<PendingInviteSummary>>

    /**
     * Starts the job that deletes the organization with everything kept for it: its members, its applications
     * with their projects, users and data, its sign-in providers, feature flags, GitHub link and alerts, and its
     * earlier job runs. Resolves with the run once it is recorded, while it executes, or null when no organization
     * has the id; rejects while a run is deleting the organization. The run is listed among the system's job runs
     * while it executes and is deleted once it completes; a run that fails stays.
     * @param organizationId the organization to delete
     */
    startOrganizationDelete(organizationId: string): Promise<JobRun | null>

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

    public findApplications(organizationId: string, pageable: Pageable): Promise<Page<Application>> {
        return this.serviceProxy.invoke('findApplications', [organizationId, pageable])
    }

    public findProjects(organizationId: string, pageable: Pageable): Promise<Page<Project>> {
        return this.serviceProxy.invoke('findProjects', [organizationId, pageable])
    }

    public findApplicationUiDeployments(organizationId: string, applicationId: string): Promise<UiDeployment[]> {
        return this.serviceProxy.invoke('findApplicationUiDeployments', [organizationId, applicationId])
    }

    public findProjectUiDeployments(organizationId: string, projectId: string): Promise<UiDeployment[]> {
        return this.serviceProxy.invoke('findProjectUiDeployments', [organizationId, projectId])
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

    public startOrganizationDelete(organizationId: string): Promise<JobRun | null> {
        return this.serviceProxy.invoke('startOrganizationDelete', [organizationId])
    }

}
