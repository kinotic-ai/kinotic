package org.kinotic.grind;

import org.junit.jupiter.api.Test;
import org.kinotic.grind.api.model.ExecutionStatus;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.JobOwner;
import org.kinotic.grind.api.model.JobRun;
import org.kinotic.grind.api.model.JobRunHandle;
import org.kinotic.grind.api.model.JobScope;
import org.kinotic.grind.api.model.Task;
import org.kinotic.grind.api.model.Tasks;
import org.kinotic.grind.api.model.events.TaskCompletedEvent;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.kinotic.grind.api.model.ExecutionStatus.CANCELLED;
import static org.kinotic.grind.api.model.ExecutionStatus.COMPLETED;
import static org.kinotic.grind.api.model.ExecutionStatus.FAILED;
import static org.kinotic.grind.api.model.ExecutionStatus.PENDING;
import static org.kinotic.grind.api.model.ExecutionStatus.WARNING;

/**
 * A job goes on after the failure of a task it does not need, and ends as WARNING; any other failure
 * stops it, and it ends as FAILED.
 */
public class ContinueOnFailureTest extends AbstractGrindTest {

    @Test
    public void aTaskThatContinuesLeavesTheJobToFinish() throws Exception {
        String runId = assertWarns(job().task(failing("first").continueOnFailure())
                                        .task(failing("second").continueOnFailure())
                                        .task(Tasks.noop("third")),
                                   FAILED, FAILED, COMPLETED);

        assertTrue(run(runId).getError().contains("first failed"), run(runId).getError());
    }

    @Test
    public void aTaskThatDoesNotContinueFailsTheJobWithItsOwnFailure() throws Exception {
        assertFails(job().task(failing("first").continueOnFailure())
                         .task(failing("second"))
                         .task(Tasks.noop("third")),
                    "second failed", FAILED, FAILED, PENDING);
    }

    @Test
    public void aJobWhoseTasksCompleteEndsWithoutAWarning() throws Exception {
        JobRunHandle handle = jobService.run(job().task(Tasks.noop("first").continueOnFailure()), JobOwner.system());

        assertNull(await(handle).error());
        assertEquals(COMPLETED, run(handle.getJobRunId()).getStatus());
        assertNull(run(handle.getJobRunId()).getError());
    }

    @Test
    public void aDefinitionThatContinuesCoversEveryTaskOfIt() throws Exception {
        String runId = assertWarns(job().continueOnFailure()
                                        .task(failing("first"))
                                        .task(Tasks.fromJobDefinition(JobDefinition.create("nested")
                                                                                   .task(failing("second"))
                                                                                   .task(Tasks.noop("skipped"))))
                                        .task(Tasks.noop("last")),
                                   FAILED, FAILED, COMPLETED);

        assertEquals(PENDING, repository.taskAt(runId, "0/2/2").getStatus());
    }

    @Test
    public void aNestedDefinitionThatNeedsNoneOfItsTasksDoesNotFailItsParent() throws Exception {
        String runId = assertWarns(job().task(Tasks.fromJobDefinition(JobDefinition.create("nested").continueOnFailure()
                                                                                   .task(failing("first"))
                                                                                   .task(Tasks.noop("second"))))
                                        .task(Tasks.noop("after")),
                                   WARNING, COMPLETED);

        assertEquals(COMPLETED, repository.taskAt(runId, "0/1/2").getStatus());
    }

    @Test
    public void aNestedDefinitionThatContinuesLeavesTheOneAfterItToFailTheJob() throws Exception {
        String runId = assertFails(job().task(Tasks.fromJobDefinition(JobDefinition.create("usage")
                                                                                   .task(failing("first"))
                                                                                   .task(Tasks.noop("skipped")))
                                                   .continueOnFailure())
                                        .task(Tasks.fromJobDefinition(JobDefinition.create("billing").task(failing("second"))))
                                        .task(Tasks.noop("report")),
                                   "second failed", FAILED, FAILED, PENDING);

        assertEquals(PENDING, repository.taskAt(runId, "0/1/2").getStatus());
    }

    @Test
    public void aDefinitionNestedInTwoJobsContinuesInTheOneThatDeclaresIt() throws Exception {
        JobDefinition shared = JobDefinition.create("shared").task(failing("first"));

        assertWarns(job().task(Tasks.fromJobDefinition(shared).continueOnFailure()).task(Tasks.noop("after")), FAILED, COMPLETED);
        assertFails(job().task(Tasks.fromJobDefinition(shared)).task(Tasks.noop("after")), "first failed", FAILED, PENDING);
    }

    @Test
    public void aDefinitionContinuesWhereverItDeclaresIt() throws Exception {
        assertWarns(job().task(failing("first"))
                         .task(Tasks.fromJobDefinition(JobDefinition.create("nested").task(Tasks.noop("second"))))
                         .continueOnFailure()
                         .task(failing("third"))
                         .task(Tasks.noop("fourth")),
                    FAILED, COMPLETED, FAILED, COMPLETED);
    }

    @Test
    public void aTaskThatReturnsANestedDefinitionEndsAsItDoes() throws Exception {
        JobDefinition warns = JobDefinition.create("warns").task(failing("first").continueOnFailure());

        assertWarns(job().task(Tasks.fromCallable("returns one that warns", () -> Tasks.fromJobDefinition(warns)))
                         .task(Tasks.noop("after")),
                    WARNING, COMPLETED);
    }

    @Test
    public void aParallelTaskThatContinuesLeavesItsSiblingsExecuting() throws Exception {
        CountDownLatch siblingStarted = new CountDownLatch(1);
        CompletableFuture<Void> siblingWork = new CompletableFuture<>();

        assertWarns(parallelJob().task(sibling(siblingStarted, siblingWork))
                                 .task(failingBeside(siblingStarted, siblingWork).continueOnFailure()),
                    COMPLETED, FAILED);
    }

    @Test
    public void aParallelDefinitionNeedsNoneOfItsTasks() throws Exception {
        CountDownLatch siblingStarted = new CountDownLatch(1);
        CompletableFuture<Void> siblingWork = new CompletableFuture<>();

        assertWarns(parallelJob().continueOnFailure()
                                 .task(sibling(siblingStarted, siblingWork))
                                 .task(failingBeside(siblingStarted, siblingWork)),
                    COMPLETED, FAILED);
    }

    @Test
    public void aParallelTaskThatDoesNotContinueStopsTheOthersAfterOneThatDid() throws Exception {
        CountDownLatch siblingStarted = new CountDownLatch(1);
        CountDownLatch firstFailed = new CountDownLatch(1);
        JobDefinition job = parallelJob().task(sibling(siblingStarted, new CompletableFuture<>()))
                                         .task(failing("first").continueOnFailure())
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

        assertTrue(await(handle).error().getMessage().contains("second failed"));
        assertEquals(List.of(CANCELLED, FAILED, FAILED), statuses(handle.getJobRunId(), 3));
    }

    @Test
    public void aTaskClassDeclaresItOnItsMethods() throws Exception {
        assertWarns(JobDefinition.fromTasks(IndependentTasks.class).name("independent").version("1"), FAILED, COMPLETED);
    }

    @Test
    public void aTransformedTaskContinuesAsTheOneItTransforms() throws Exception {
        assertWarns(job().task(Tasks.transformResult(failing("first").continueOnFailure(), value -> value))
                         .task(Tasks.noop("second")),
                    FAILED, COMPLETED);
    }

    @Test
    public void aTaskEndsAsTheDefinitionItReturnsDoes() throws Exception {
        JobDefinition warns = JobDefinition.create("warns").task(failing("first").continueOnFailure());
        JobDefinition timesOut = JobDefinition.create("times out").timeout(Duration.ofMillis(300))
                                              .task(Tasks.fromCallable("stuck", CompletableFuture::new));

        assertWarns(job().task(Tasks.fromCallable("returns one that warns", () -> warns))
                         .task(Tasks.fromCallable("returns one that fails", () -> timesOut).continueOnFailure())
                         .task(Tasks.noop("after")),
                    WARNING, FAILED, COMPLETED);
    }

    @Test
    public void aReturnedTaskThatContinuesLeavesTheJobToFinish() throws Exception {
        JobDefinition fails = JobDefinition.create("fails").task(failing("second"));

        String runId = assertWarns(job().task(Tasks.fromCallable("returns a task", () -> failing("first").continueOnFailure()))
                                        .task(Tasks.fromCallable("returns a definition",
                                                                 () -> Tasks.fromJobDefinition(fails).continueOnFailure()))
                                        .task(Tasks.noop("after")),
                                   WARNING, WARNING, COMPLETED);

        assertEquals(FAILED, repository.taskAt(runId, "0/1/1").getStatus());
        assertEquals(FAILED, repository.taskAt(runId, "0/2/1").getStatus());
    }

    @Test
    public void aReturnedTaskThatDoesNotContinueFailsTheTaskThatReturnedIt() throws Exception {
        assertFails(job().task(Tasks.fromCallable("returns a task", () -> failing("first")))
                         .task(Tasks.noop("after")),
                    "first failed", FAILED, PENDING);
    }

    @Test
    public void aRunKeepsTheErrorOfTheFirstTaskToFail() throws Exception {
        String runId = assertWarns(job().continueOnFailure()
                                        .task(failing("first"))
                                        .task(failing("second")),
                                   FAILED, FAILED);

        assertTrue(run(runId).getError().contains("first failed"), run(runId).getError());
    }

    @Test
    public void aWatcherSeesTheDefinitionEndAsAWarning() throws Exception {
        JobRunHandle handle = jobService.run(job().task(Tasks.fromJobDefinition(JobDefinition.create("nested")
                                                                                             .task(failing("first").continueOnFailure())
                                                                                             .task(Tasks.noop("second")))),
                                             JobOwner.system());

        List<String> completions = await(handle).events().stream()
                                                .filter(TaskCompletedEvent.class::isInstance)
                                                .map(TaskCompletedEvent.class::cast)
                                                .map(event -> event.taskPath() + " " + event.status())
                                                .toList();
        assertEquals(List.of("0/1/2 COMPLETED", "0/1 WARNING", "0 WARNING"), completions);
    }

    private static JobDefinition job() {
        return JobDefinition.create("job").name("job").version("1");
    }

    private static JobDefinition parallelJob() {
        return JobDefinition.create("siblings", JobScope.CHILD, true).name("siblings").version("1");
    }

    private String assertWarns(JobDefinition job, ExecutionStatus... tasks) throws Exception {
        JobRunHandle handle = jobService.run(job, JobOwner.system());

        assertNull(await(handle).error());
        assertEquals(List.of(tasks), statuses(handle.getJobRunId(), tasks.length));
        assertEquals(WARNING, run(handle.getJobRunId()).getStatus());
        assertNotNull(run(handle.getJobRunId()).getError());
        return handle.getJobRunId();
    }

    private String assertFails(JobDefinition job, String error, ExecutionStatus... tasks) throws Exception {
        JobRunHandle handle = jobService.run(job, JobOwner.system());
        RunResult result = await(handle);

        assertNotNull(result.error());
        assertTrue(result.error().getMessage().contains(error), result.error().getMessage());
        assertEquals(List.of(tasks), statuses(handle.getJobRunId(), tasks.length));
        assertEquals(FAILED, run(handle.getJobRunId()).getStatus());
        return handle.getJobRunId();
    }

    private JobRun run(String runId) {
        return repository.savedRuns.get(runId);
    }

    private List<ExecutionStatus> statuses(String runId, int tasks) {
        return IntStream.rangeClosed(1, tasks)
                        .mapToObj(i -> repository.taskAt(runId, "0/" + i).getStatus())
                        .toList();
    }

    private static Task<Void> failing(String name) {
        return Tasks.fromRunnable(name, () -> {
            throw new IllegalStateException(name + " failed");
        });
    }

    private static Task<?> sibling(CountDownLatch started, CompletableFuture<Void> work) {
        return Tasks.fromCallable("sibling", () -> {
            started.countDown();
            return work;
        });
    }

    // Fails while the sibling executes, which ends well after the failure had time to cancel it
    private static Task<Void> failingBeside(CountDownLatch siblingStarted, CompletableFuture<Void> siblingWork) {
        return Tasks.fromRunnable("first", () -> {
            awaitLatch(siblingStarted);
            siblingWork.completeOnTimeout(null, 200, TimeUnit.MILLISECONDS);
            throw new IllegalStateException("first failed");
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
