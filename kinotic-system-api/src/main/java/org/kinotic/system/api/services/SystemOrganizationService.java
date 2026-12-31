package org.kinotic.system.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.model.security.identity.OrganizationParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.ApplicationParticipantIdentity;
import org.kinotic.grind.api.model.JobRun;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.PendingInviteSummary;
import org.kinotic.management.api.model.deployment.UiDeployment;

import java.util.List;

/**
 * Cross-organization reads for system users, and the delete of an organization. Published in the system zone, which only
 * SYSTEM participants may address, so every method takes the target organization explicitly
 * instead of resolving it from the caller's scope.
 */
@Publish
public interface SystemOrganizationService {

    /**
     * Returns every organization on the platform.
     *
     * @param pageable the page settings to use
     * @return a page of {@link Organization}s
     */
    Future<Page<Organization>> findOrganizations(Pageable pageable);

    /**
     * Searches every organization on the platform.
     *
     * @param searchText the text to match organizations against
     * @param pageable the page settings to use
     * @return a page of matching {@link Organization}s
     */
    Future<Page<Organization>> searchOrganizations(String searchText, Pageable pageable);

    /**
     * Returns the organization with the given id, or null if none exists.
     *
     * @param organizationId the id of the organization to return
     * @return the {@link Organization}, or null when not found
     */
    Future<Organization> findOrganizationById(String organizationId);

    /**
     * Counts every organization on the platform.
     *
     * @return the number of organizations
     */
    Future<Long> countOrganizations();

    /**
     * Returns the applications owned by the given organization.
     *
     * @param organizationId the organization whose applications to return
     * @param pageable the page settings to use
     * @return a page of the organization's {@link Application}s
     */
    Future<Page<Application>> findApplications(String organizationId, Pageable pageable);

    /**
     * Returns the projects owned by the given organization, across all of its applications.
     *
     * @param organizationId the organization whose projects to return
     * @param pageable the page settings to use
     * @return a page of the organization's {@link Project}s
     */
    Future<Page<Project>> findProjects(String organizationId, Pageable pageable);

    /**
     * Returns the UI deployments of all the projects of one of the given organization's applications,
     * ordered by UI name: the sites serving the UIs those projects publish.
     *
     * @param organizationId the organization that owns the application
     * @param applicationId the application whose UI deployments to return
     * @return the deployments, empty when the application's projects never published a UI
     */
    Future<List<UiDeployment>> findApplicationUiDeployments(String organizationId, String applicationId);

    /**
     * Returns the UI deployments of one of the given organization's projects, ordered by UI name.
     *
     * @param organizationId the organization that owns the project
     * @param projectId the project whose UI deployments to return
     * @return the deployments, empty when the project never published a UI
     */
    Future<List<UiDeployment>> findProjectUiDeployments(String organizationId, String projectId);

    /**
     * Returns the given organization's members.
     *
     * @param organizationId the organization whose members to return
     * @param pageable the page settings to use
     * @return a page of {@link OrganizationParticipantIdentity}s
     */
    Future<Page<OrganizationParticipantIdentity>> findMembers(String organizationId, Pageable pageable);

    /**
     * Searches the given organization's members by email and display name.
     *
     * @param searchText the text to match members against
     * @param organizationId the organization whose members to search
     * @param pageable the page settings to use
     * @return a page of matching {@link OrganizationParticipantIdentity}s
     */
    Future<Page<OrganizationParticipantIdentity>> searchMembers(String searchText, String organizationId, Pageable pageable);

    /**
     * Returns the users of one of the given organization's applications.
     *
     * @param organizationId the organization that owns the application
     * @param applicationId the application whose users to return
     * @param pageable the page settings to use
     * @return a page of the application's users
     */
    Future<Page<ApplicationParticipantIdentity>> findApplicationUsers(String organizationId,
                                                       String applicationId,
                                                       Pageable pageable);

    /**
     * Searches the users of one of the given organization's applications by email and display name.
     *
     * @param searchText the text to match users against
     * @param organizationId the organization that owns the application
     * @param applicationId the application whose users to search
     * @param pageable the page settings to use
     * @return a page of the application's matching users
     */
    Future<Page<ApplicationParticipantIdentity>> searchApplicationUsers(String searchText,
                                                         String organizationId,
                                                         String applicationId,
                                                         Pageable pageable);

    /**
     * Returns the given organization's pending invitations, or one application's when
     * {@code applicationId} is set.
     *
     * @param organizationId the organization whose invitations to return
     * @param applicationId the application to narrow to, or null for organization invitations
     * @param pageable the page settings to use
     * @return a page of {@link PendingInviteSummary}s
     */
    Future<Page<PendingInviteSummary>> findPendingInvites(String organizationId,
                                                                     String applicationId,
                                                                     Pageable pageable);

    /**
     * Starts the job that deletes the given organization with everything kept for it, and answers once its run is
     * recorded, while it executes. The run deletes the invitations into the organization and its applications; its
     * members and the users, machines and delegates of its applications; its applications, each as
     * {@link org.kinotic.management.api.services.ApplicationService} deletes an application, as steps of the same
     * run; its sign-in providers, feature flags, GitHub link and alerts; what the User Specific Experience kept for
     * its members; the organization the system's Gitea keeps for its repositories, with every repository it holds;
     * its earlier job runs that have ended; and the organization itself. The system's customer insights keep what
     * they recorded of the organization under an id that names nothing, without what identifies a person. The run is
     * owned by the system and outlives the organization as the system's record of the delete. A run that fails
     * leaves whatever it had not yet deleted; deleting the organization again continues. The bound participant must
     * be a system user; every task acts with the authority of a participant of the organization that carries the
     * system user's id.
     *
     * @param organizationId the organization to delete
     * @return the run, null when no organization has the id; fails while a run is deleting the organization
     */
    Future<JobRun> startOrganizationDelete(String organizationId);
}
