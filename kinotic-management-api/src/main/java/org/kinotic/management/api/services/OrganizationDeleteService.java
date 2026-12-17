package org.kinotic.management.api.services;

import io.vertx.core.Future;
import org.kinotic.grind.api.model.JobRun;

/**
 * Deletes organizations, for the system's users. Deleting an organization runs a job owned by the organization,
 * listed among the system's job runs, which deletes everything kept for it: the invitations into it and its
 * applications; its members and the users, machines and delegates of its applications; its applications, each as
 * {@link ApplicationService} deletes an application, as steps of the same run; its sign-in providers, feature
 * flags, GitHub link and alerts; what the User Specific Experience kept for its members; the organization the
 * system's Gitea keeps for its repositories; its earlier job runs that have ended; and the organization itself.
 * The run of the delete outlives the organization as its record. A job that fails leaves whatever it had not yet
 * deleted, and deleting the organization again continues.
 */
public interface OrganizationDeleteService {

    /**
     * Starts the job that deletes the organization, and answers once its run is recorded, while it executes. The
     * bound participant must be a system user; every task acts with the authority of a participant of the
     * organization that carries the system user's id.
     *
     * @param organizationId the id of the organization to delete
     * @return a future completed with the run, with {@code null} when no organization has the id, or failed with
     *         an {@link org.kinotic.grind.api.model.ExclusiveJobRunningException} while a run is deleting the
     *         organization
     */
    Future<JobRun> startDelete(String organizationId);

}
