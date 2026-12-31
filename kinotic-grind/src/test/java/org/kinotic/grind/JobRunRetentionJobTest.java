package org.kinotic.grind;

import io.vertx.core.Future;
import io.vertx.core.Promise;
import org.junit.jupiter.api.Test;
import org.kinotic.core.api.crud.CursorPage;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.WatchedParent;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.JobOwner;
import org.kinotic.grind.api.model.JobRun;
import org.kinotic.grind.internal.api.services.JobRunRetentionJob;

import java.time.Duration;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * A retention sweep its time limit stopped starts nothing more, whenever the store answers the call the
 * sweep was waiting for.
 */
public class JobRunRetentionJobTest extends AbstractGrindTest {

    // the size of the sweep's page, so the page is followed by another
    private static final int FULL_PAGE = 100;

    private final Page<JobRun> fullPage = new CursorPage<>(IntStream.range(0, FULL_PAGE)
                                                                    .mapToObj(i -> new JobRun().setId("expired-" + i).setName("job"))
                                                                    .toList(),
                                                           "next", null);

    @Test
    public void aSweepStoppedWhileReadingAPageDeletesNothing() throws Exception {
        Promise<Page<JobRun>> page = Promise.promise();
        SweptRepository swept = new SweptRepository(page.future(), Future.succeededFuture());

        stopByItsLimit(swept);
        page.complete(fullPage);
        settle();

        assertEquals(List.of("read"), swept.calls);
    }

    @Test
    public void aSweepStoppedWhileDeletingAPageReadsNoOther() throws Exception {
        Promise<Void> deleted = Promise.promise();
        SweptRepository swept = new SweptRepository(Future.succeededFuture(fullPage), deleted.future());

        stopByItsLimit(swept);
        deleted.complete();
        settle();

        assertEquals(List.of("read", "delete"), swept.calls);
    }

    private void stopByItsLimit(SweptRepository swept) throws Exception {
        JobDefinition sweep = new JobRunRetentionJob(swept).jobRunRetentionSweep().timeout(Duration.ofMillis(500));
        assertInstanceOf(TimeoutException.class, await(jobService.run(sweep, JobOwner.system())).error());
    }

    // long enough for whatever the store's answer sets going to reach the store
    private void settle() throws Exception {
        vertx.timer(300, TimeUnit.MILLISECONDS).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
    }

    /**
     * Answers every read of a page and every delete with the given futures, and records the calls.
     */
    private static class SweptRepository extends InMemoryJobRunRepository {

        private final List<String> calls = new CopyOnWriteArrayList<>();
        private final Future<Page<JobRun>> page;
        private final Future<Void> deleted;

        private SweptRepository(Future<Page<JobRun>> page, Future<Void> deleted) {
            this.page = page;
            this.deleted = deleted;
        }

        @Override
        public Future<Page<JobRun>> findEndedBefore(Date cutoff, Pageable pageable) {
            calls.add("read");
            return page;
        }

        @Override
        public synchronized Future<JobRun> findLatestRun(String name, String organizationId, WatchedParent parent) {
            return Future.succeededFuture(new JobRun().setId("latest"));
        }

        @Override
        public Future<Void> deleteRuns(List<String> jobRunIds) {
            calls.add("delete");
            return deleted;
        }
    }

}
