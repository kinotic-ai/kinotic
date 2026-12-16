package org.kinotic.management.api.model.deployment;

/**
 * Why one of a project's deployment workloads failed, as the workload reported it before it exited.
 *
 * @param workloadId the workload that failed
 * @param reason     the step that failed and the end of what it printed
 */
public record WorkloadFailure(String workloadId, String reason) {
}
