package org.kinotic.grind;

import io.vertx.core.Future;
import org.junit.jupiter.api.Test;
import org.kinotic.grind.api.model.ExecutionStatus;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.JobOwner;
import org.kinotic.grind.api.model.JobRun;
import org.kinotic.grind.api.model.JobRunHandle;
import org.kinotic.grind.api.model.JobScope;
import org.kinotic.grind.api.model.Tasks;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A definition with a time limit fails once it passes, whatever its task in flight waits on: the
 * run is FAILED and the task CANCELLED, the job can run again, and a parent continuing on failure
 * runs the tasks after it.
 */
public class TimeoutTest extends AbstractGrindTest {

    private static final Duration LIMIT = Duration.ofMillis(300);

    @Test
    public void aRunWaitingOnAFutureFailsWhenItsLimitPasses() throws Exception {
        AtomicBoolean executedAfter = new AtomicBoolean();
        JobDefinition job = JobDefinition.create("Hangs").name("hangs").version("1")
                                         .timeout(LIMIT)
                                         .task(Tasks.fromCallable("stuck", CompletableFuture::new))
                                         .task(Tasks.fromRunnable("after", () -> executedAfter.set(true)));

        JobRunHandle handle = jobService.run(job, JobOwner.system());
        RunResult result = await(handle);

        assertInstanceOf(TimeoutException.class, result.error());
        assertFalse(executedAfter.get());
        JobRun run = repository.savedRuns.get(handle.getJobRunId());
        assertEquals(ExecutionStatus.FAILED, run.getStatus());
        assertTrue(run.getError().contains("\"Hangs\" did not finish within"), run.getError());
        assertEquals(ExecutionStatus.FAILED, repository.taskAt(handle.getJobRunId(), "0").getStatus());
        assertEquals(ExecutionStatus.CANCELLED, repository.taskAt(handle.getJobRunId(), "0/1").getStatus());
        assertEquals(ExecutionStatus.PENDING, repository.taskAt(handle.getJobRunId(), "0/2").getStatus());
    }

    @Test
    public void anExclusiveJobRunsAgainAfterItsRunTimedOut() throws Exception {
        JobDefinition job = JobDefinition.create("Hangs").name("hangs").version("1").exclusive()
                                         .timeout(LIMIT)
                                         .task(Tasks.fromCallable("stuck", CompletableFuture::new));

        assertInstanceOf(TimeoutException.class, await(jobService.run(job, JobOwner.system())).error());
        // refused with an ExclusiveJobRunningException while the first run still held the lock
        assertInstanceOf(TimeoutException.class, await(jobService.run(job, JobOwner.system())).error());
    }

    @Test
    public void theTasksAfterATimedOutDefinitionStillAwaitTheirFutures() throws Exception {
        JobDefinition job = JobDefinition.create("Each source").name("each").version("1").continueOnFailure()
                                         .task(Tasks.fromJobDefinition(JobDefinition.create("Hangs").timeout(LIMIT)
                                                                                    .task(Tasks.fromCallable("stuck", () -> Future.future(promise -> { }).await()))))
                                         .task(Tasks.fromCallable("after", () -> vertx.timer(20, TimeUnit.MILLISECONDS)))
                                         .task(Tasks.fromCallable("awaits in place", () -> vertx.timer(20, TimeUnit.MILLISECONDS).await()));

        JobRunHandle handle = jobService.run(job, JobOwner.system());

        assertNull(await(handle).error());
        assertEquals(ExecutionStatus.WARNING, repository.savedRuns.get(handle.getJobRunId()).getStatus());
        assertEquals(ExecutionStatus.FAILED, repository.taskAt(handle.getJobRunId(), "0/1").getStatus());
        assertEquals(ExecutionStatus.CANCELLED, repository.taskAt(handle.getJobRunId(), "0/1/1").getStatus());
        assertEquals(ExecutionStatus.COMPLETED, repository.taskAt(handle.getJobRunId(), "0/2").getStatus());
        assertEquals(ExecutionStatus.COMPLETED, repository.taskAt(handle.getJobRunId(), "0/3").getStatus());
    }

    @Test
    public void aTaskItsLimitStoppedIsRecordedCancelledWhileTheRunGoesOn() throws Exception {
        AtomicReference<String> runId = new AtomicReference<>();
        List<ExecutionStatus> seen = new CopyOnWriteArrayList<>();
        JobDefinition job = JobDefinition.create("Each source").name("each").version("1").continueOnFailure()
                                         .task(Tasks.fromJobDefinition(JobDefinition.create("Hangs").timeout(LIMIT)
                                                                                    .task(Tasks.fromJobDefinition(JobDefinition.create("Nested")
                                                                                                                               .task(Tasks.fromCallable("stuck", CompletableFuture::new))))))
                                         .task(Tasks.fromRunnable("after", () -> {
                                             for (String path : List.of("0/1", "0/1/1", "0/1/1/1")) {
                                                 seen.add(repository.taskAt(runId.get(), path).getStatus());
                                             }
                                         }));

        JobRunHandle handle = jobService.run(job, JobOwner.system());
        runId.set(handle.getJobRunId());
        await(handle);

        assertEquals(List.of(ExecutionStatus.FAILED, ExecutionStatus.CANCELLED, ExecutionStatus.CANCELLED), seen);
    }

    @Test
    public void aLastTaskThatReturnsInSpiteOfItsInterruptStillFailsTheDefinition() throws Exception {
        JobDefinition job = JobDefinition.create("Overruns").name("overruns").version("1")
                                         .timeout(LIMIT)
                                         .task(Tasks.fromRunnable("deaf", () -> {
                                             try {
                                                 Thread.sleep(60_000);
                                             } catch (InterruptedException e) {
                                                 // returns as if it had finished
                                             }
                                         }));

        JobRunHandle handle = jobService.run(job, JobOwner.system());

        assertInstanceOf(TimeoutException.class, await(handle).error());
        assertEquals(ExecutionStatus.FAILED, repository.savedRuns.get(handle.getJobRunId()).getStatus());
        assertEquals(ExecutionStatus.FAILED, repository.taskAt(handle.getJobRunId(), "0").getStatus());
        assertEquals(ExecutionStatus.COMPLETED, repository.taskAt(handle.getJobRunId(), "0/1").getStatus());
    }

    @Test
    public void everyTaskOfAParallelDefinitionIsCancelledWhenItsLimitPasses() throws Exception {
        JobDefinition job = JobDefinition.create("Hangs", JobScope.CHILD, true).name("hangs").version("1")
                                         .timeout(LIMIT)
                                         .task(Tasks.fromCallable("stuck", CompletableFuture::new))
                                         .task(Tasks.fromCallable("sleeping", () -> {
                                             Thread.sleep(60_000);
                                             return null;
                                         }));

        JobRunHandle handle = jobService.run(job, JobOwner.system());

        assertInstanceOf(TimeoutException.class, await(handle).error());
        assertEquals(ExecutionStatus.CANCELLED, repository.taskAt(handle.getJobRunId(), "0/1").getStatus());
        assertEquals(ExecutionStatus.CANCELLED, repository.taskAt(handle.getJobRunId(), "0/2").getStatus());
    }

    @Test
    public void aRunThatEndsInTimeKeepsItsOwnOutcome() throws Exception {
        JobDefinition completes = JobDefinition.create("Completes").name("completes").version("1")
                                               .timeout(Duration.ofMinutes(1))
                                               .task(Tasks.fromCallable("work", () -> vertx.timer(20, TimeUnit.MILLISECONDS)));
        JobDefinition fails = JobDefinition.create("Fails").name("fails").version("1")
                                           .timeout(Duration.ofMinutes(1))
                                           .task(Tasks.fromRunnable("work", () -> {
                                               throw new IllegalArgumentException("its own");
                                           }));

        assertNull(await(jobService.run(completes, JobOwner.system())).error());
        assertInstanceOf(IllegalArgumentException.class, await(jobService.run(fails, JobOwner.system())).error());
    }

    @Test
    public void aLimitTooLongToCountInNanosecondsIsNone() throws Exception {
        JobDefinition job = JobDefinition.create("Unlimited").name("unlimited").version("1")
                                         .timeout(Duration.ofSeconds(Long.MAX_VALUE))
                                         .task(Tasks.fromCallable("work", () -> vertx.timer(20, TimeUnit.MILLISECONDS)));

        assertNull(await(jobService.run(job, JobOwner.system())).error());
    }

    @Test
    public void aCancelledRunWithALimitIsCancelled() throws Exception {
        JobDefinition job = JobDefinition.create("Cancelled").name("cancelled").version("1")
                                         .timeout(Duration.ofMinutes(1))
                                         .task(Tasks.fromCallable("stuck", CompletableFuture::new));
        JobRunHandle handle = jobService.run(job, JobOwner.system());
        handle.getEvents().subscribe(event -> { }, error -> { });
        awaitUntil("the task to start", () -> {
            var record = repository.taskAt(handle.getJobRunId(), "0/1");
            return record != null && record.getStatus() == ExecutionStatus.RUNNING;
        });

        handle.cancel();

        awaitUntil("the run to record CANCELLED",
                   () -> repository.savedRuns.get(handle.getJobRunId()).getStatus() == ExecutionStatus.CANCELLED);
        assertEquals(ExecutionStatus.CANCELLED, repository.taskAt(handle.getJobRunId(), "0/1").getStatus());
    }

}
