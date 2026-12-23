package org.kinotic.management.api.services;

import io.vertx.core.Future;
import org.kinotic.domain.api.model.WatchedParent;

import java.util.Date;
import java.util.List;

/**
 * Deletes the records of workload runs together with the log lines the runs wrote to their organization's log
 * store. A record is the only link to its logs, so the logs are deleted first: a failure leaves a record that
 * can be deleted again, never logs that can no longer be found.
 */
public interface WorkloadRemovalService {

    /**
     * Deletes the given workloads, with the log store asked once per organization for all of its workloads
     * among them. A workload that is not found, or whose run is still open on its node, refuses all of them
     * before anything is deleted.
     *
     * @param workloadIds the ids of the workloads to delete
     * @return a future completing once the records and their logs are gone
     */
    Future<Void> deleteAll(List<String> workloadIds);

    /**
     * Deletes every workload the given record made whose run has ended.
     *
     * @param parent the record that made the workloads
     * @return a future completing once the records and their logs are gone
     */
    Future<Void> deleteEndedMadeBy(WatchedParent parent);

    /**
     * Deletes every workload run for the given application whose run has ended.
     *
     * @param applicationId  the application the workloads ran for
     * @param organizationId the organization the application belongs to
     * @return a future completing once the records and their logs are gone
     */
    Future<Void> deleteEndedForApplication(String applicationId, String organizationId);

    /**
     * Deletes the workloads whose run ended before the cutoff, oldest first.
     *
     * @param cutoff the time before which a run has to have ended
     * @param limit  the most workloads to delete
     * @return a future completing once the records and their logs are gone
     */
    Future<Void> deleteEndedBefore(Date cutoff, int limit);

    /**
     * Deletes the workloads whose run failed, oldest first, however recently.
     *
     * @param limit the most workloads to delete
     * @return a future completing once the records and their logs are gone
     */
    Future<Void> deleteFailed(int limit);

}
