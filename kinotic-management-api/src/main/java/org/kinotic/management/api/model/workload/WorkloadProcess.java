package org.kinotic.management.api.model.workload;

/**
 * What the process a {@link Workload}'s VM exists to run is doing, as the software in the guest reports
 * it: one VM may run a process many times over.
 *
 * @param commitSha  the commit the process was started from, or null when the guest names none
 * @param up         whether the process is up; false while it starts and while it waits to be started again
 * @param exitCode   how the process last ended on its own, 128 plus the signal number for a signal, or null
 *                   when it has not since it was last stable
 * @param crashCount how many times in a row the process has ended soon after it was started
 */
public record WorkloadProcess(String commitSha, boolean up, Integer exitCode, int crashCount) {
}
