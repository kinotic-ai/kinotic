package org.kinotic.grind.internal.api.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.core.api.crud.CursorPage;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.JobRun;
import org.kinotic.grind.api.model.Tasks;
import org.kinotic.grind.api.repositories.JobRunRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Deletes the job runs that ended more than {@link #RETENTION} ago, each with its task records, as a
 * system job the cluster's job manager runs daily. A run still executing is kept however long ago it
 * started. The latest run of each job, by the job's name, the organization it ran for and the record
 * that made it, is kept however long ago it ended, since that is the run a deployment shows as its latest.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JobRunRetentionJob {

    // As long as the change ledger keeps the entries of a run's changes (kinotic_watch_event's DATA_RETENTION)
    static final Duration RETENTION = Duration.ofDays(30);

    private static final int PAGE_SIZE = 100;

    private final JobRunRepository jobRuns;

    @Bean
    public JobDefinition jobRunRetentionSweep() {
        return JobDefinition.create("Deletes the job runs that ended more than " + RETENTION.toDays()
                                            + " days ago, with their task records, keeping the latest run of each job")
                            .name("job-run-retention-sweep")
                            .version("1")
                            .every(Duration.ofDays(1))
                            // a sweep that hangs would otherwise have every later one refused
                            .timeout(Duration.ofHours(1))
                            .task(Tasks.fromRunnable("Delete expired job runs", this::sweep));
    }

    // Every step is awaited on the run thread rather than composed into one future: a wait ends when the
    // run is cancelled, so a sweep that lost its lock starts nothing more. The call it was waiting for can
    // still finish afterwards, and a sweep started meanwhile may fail on the page being deleted, whose
    // runs the next one finds.
    private void sweep() {
        Date cutoff = new Date(System.currentTimeMillis() - RETENTION.toMillis());
        // paged by cursor, since the runs that are kept stay in the listing
        String cursor = null;
        do {
            Page<JobRun> page = RunThread.await(jobRuns.findEndedBefore(cutoff, Pageable.create(cursor, PAGE_SIZE, Sort.by("id"))));
            deleteExpired(page.getContent());
            // a page that is not full is the last one, though it carries a cursor too
            cursor = page instanceof CursorPage<JobRun> cursorPage && page.getContent().size() == PAGE_SIZE
                    ? cursorPage.getCursor()
                    : null;
        } while (cursor != null);
    }

    private void deleteExpired(List<JobRun> ended) {
        List<String> expired = new ArrayList<>();
        for (JobRun run : ended) {
            JobRun latest = RunThread.await(jobRuns.findLatestRun(run.getName(), run.getOrganizationId(),
                                                                  run.getState().getParent()));
            if (latest != null && !latest.getId().equals(run.getId())) {
                expired.add(run.getId());
            }
        }
        if (!expired.isEmpty()) {
            RunThread.await(jobRuns.deleteRuns(expired));
            log.info("Deleted {} job runs that ended more than {} days ago", expired.size(), RETENTION.toDays());
        }
    }

}
