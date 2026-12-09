package org.kinotic.system.internal.api.services.workload;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.Tasks;
import org.kinotic.management.api.services.WorkloadRemovalService;
import org.kinotic.system.api.config.KinoticSystemApiProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Date;

/**
 * The system job that deletes the records of workload runs that ended longer ago than
 * {@code kinotic.systemApi.workload.retentionDays}, with their logs. It runs hourly, and a system user can
 * run it ahead of the schedule. One sweep runs at a time across the cluster: a run started while
 * another is going is refused. A sweep deletes at most {@value #MAX_PER_SWEEP} workloads, oldest first,
 * and leaves the rest to the next; one that fails leaves what it had not deleted to the next as well.
 */
@Component
@RequiredArgsConstructor
public class WorkloadRetentionJob {

    static final int MAX_PER_SWEEP = 5000;

    private final WorkloadRemovalService workloadRemovalService;
    private final KinoticSystemApiProperties properties;

    @Bean
    public JobDefinition workloadRetentionSweep() {
        return JobDefinition.create("Deletes the records and logs of workload runs that ended more than "
                                            + retentionDays() + " days ago")
                            .name("workload-retention-sweep")
                            .version("2")
                            .every(Duration.ofHours(1))
                            .task(Tasks.fromCallable("Delete expired workloads", this::sweep));
    }

    private Future<Void> sweep() {
        Date cutoff = new Date(System.currentTimeMillis() - Duration.ofDays(retentionDays()).toMillis());
        return workloadRemovalService.deleteEndedBefore(cutoff, MAX_PER_SWEEP);
    }

    private int retentionDays() {
        return properties.getSystemApi().getWorkload().getRetentionDays();
    }
}
