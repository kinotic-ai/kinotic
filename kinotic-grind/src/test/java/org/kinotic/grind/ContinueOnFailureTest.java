package org.kinotic.grind;

import org.junit.jupiter.api.Test;
import org.kinotic.grind.api.model.ExecutionStatus;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.JobOwner;
import org.kinotic.grind.api.model.JobRunHandle;
import org.kinotic.grind.api.model.JobScope;
import org.kinotic.grind.api.model.Task;
import org.kinotic.grind.api.model.Tasks;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.kinotic.grind.api.model.ExecutionStatus.CANCELLED;
import static org.kinotic.grind.api.model.ExecutionStatus.COMPLETED;
import static org.kinotic.grind.api.model.ExecutionStatus.FAILED;
import static org.kinotic.grind.api.model.ExecutionStatus.PENDING;

/**
 * A task that continues on failure leaves the others of its definition to run, any other stops them,
 * and the run fails with the first failure either way.
 */
public class ContinueOnFailureTest extends AbstractGrindTest {

    @Test
    public void onlyATaskThatContinuesLeavesTheNextOnesToRun() throws Exception {
        JobDefinition job = JobDefinition.create("sequence").name("sequence").version("1")
                                         .task(failing("first").continueOnFailure())
                                         .task(failing("second"))
                                         .task(Tasks.noop("third"));

        assertStatuses(job, "first failed", FAILED, FAILED, PENDING);
    }

    @Test
    public void aRunWhoseLastTasksCompleteStillFails() throws Exception {
        JobDefinition job = JobDefinition.create("sequence").name("sequence").version("1")
                                         .task(failing("first").continueOnFailure())
                                         .task(Tasks.noop("second"));

        assertStatuses(job, "first failed", FAILED, COMPLETED);
    }

    @Test
    public void aNestedDefinitionThatContinuesLeavesItsParentsTasksToRunAndNotItsOwn() throws Exception {
        JobDefinition job = JobDefinition.create("outer").name("outer").version("1")
                                         .jobDefinition(JobDefinition.create("nested").continueOnFailure()
                                                                     .task(failing("first"))
                                                                     .task(Tasks.noop("skipped")))
                                         .task(Tasks.noop("after"));

        String runId = assertStatuses(job, "first failed", FAILED, COMPLETED);
        assertEquals(PENDING, repository.taskAt(runId, "0/1/2").getStatus());
    }

    @Test
    public void aParallelTaskThatContinuesLeavesItsSiblingsExecuting() throws Exception {
        CountDownLatch siblingStarted = new CountDownLatch(1);
        CompletableFuture<Void> siblingWork = new CompletableFuture<>();
        JobDefinition job = JobDefinition.create("siblings", JobScope.CHILD, true).name("siblings").version("1")
                                         .task(Tasks.fromCallable("sibling", () -> {
                                             siblingStarted.countDown();
                                             return siblingWork;
                                         }))
                                         .task(Tasks.fromRunnable("first", () -> {
                                             awaitLatch(siblingStarted);
                                             // the sibling ends well after the failure had time to cancel it
                                             siblingWork.completeOnTimeout(null, 200, TimeUnit.MILLISECONDS);
                                             throw new IllegalStateException("first failed");
                                         }).continueOnFailure());

        assertStatuses(job, "first failed", COMPLETED, FAILED);
    }

    @Test
    public void aParallelTaskThatStopsTheOthersDoesSoAfterOneThatContinued() throws Exception {
        CountDownLatch siblingStarted = new CountDownLatch(1);
        CountDownLatch firstFailed = new CountDownLatch(1);
        JobDefinition job = JobDefinition.create("siblings", JobScope.CHILD, true).name("siblings").version("1")
                                         .task(Tasks.fromCallable("stuck", () -> {
                                             siblingStarted.countDown();
                                             return new CompletableFuture<>();
                                         }))
                                         .jobDefinition(JobDefinition.create("first").continueOnFailure()
                                                                     .task(failing("first")))
                                         .task(Tasks.fromRunnable("second", () -> {
                                             awaitLatch(siblingStarted);
                                             awaitLatch(firstFailed);
                                             throw new IllegalStateException("second failed");
                                         }));

        JobRunHandle handle = jobService.run(job, JobOwner.system());
        handle.getEvents().subscribe(event -> { }, error -> { });
        awaitUntil("the first failure", () -> {
            var first = repository.taskAt(handle.getJobRunId(), "0/2");
            return first != null && first.getStatus() == FAILED;
        });
        firstFailed.countDown();

        assertNotNull(await(handle).error());
        assertEquals(List.of(CANCELLED, FAILED, FAILED), statuses(handle.getJobRunId(), 3));
    }

    @Test
    public void aTaskClassDeclaresItOnItsMethods() throws Exception {
        JobDefinition job = JobDefinition.fromTasks(IndependentTasks.class).name("independent").version("1");

        assertStatuses(job, "first failed", FAILED, FAILED, PENDING);
    }

    @Test
    public void aTransformedTaskContinuesAsTheOneItTransforms() throws Exception {
        JobDefinition job = JobDefinition.create("transformed").name("transformed").version("1")
                                         .task(Tasks.transformResult(failing("first").continueOnFailure(), value -> value))
                                         .task(Tasks.noop("second"));

        assertStatuses(job, "first failed", FAILED, COMPLETED);
    }

    private String assertStatuses(JobDefinition job, String error, ExecutionStatus... expected) throws Exception {
        JobRunHandle handle = jobService.run(job, JobOwner.system());
        RunResult result = await(handle);

        assertNotNull(result.error());
        assertTrue(result.error().getMessage().contains(error), result.error().getMessage());
        assertEquals(FAILED, repository.savedRuns.get(handle.getJobRunId()).getStatus());
        assertEquals(List.of(expected), statuses(handle.getJobRunId(), expected.length));
        return handle.getJobRunId();
    }

    private List<ExecutionStatus> statuses(String runId, int tasks) {
        return Stream.iterate(1, i -> i <= tasks, i -> i + 1)
                     .map(i -> repository.taskAt(runId, "0/" + i).getStatus())
                     .toList();
    }

    private static Task<Void> failing(String name) {
        return Tasks.fromRunnable(name, () -> {
            throw new IllegalStateException(name + " failed");
        });
    }

    private static void awaitLatch(CountDownLatch latch) {
        try {
            assertTrue(latch.await(5, TimeUnit.SECONDS));
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

}
