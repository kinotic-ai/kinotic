package org.kinotic.grind;

import org.junit.jupiter.api.Test;
import org.kinotic.grind.api.model.ExecutionStatus;
import org.kinotic.grind.api.model.JobContext;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.JobOwner;
import org.kinotic.grind.api.model.JobRunHandle;
import org.kinotic.grind.api.model.JobScope;
import org.kinotic.grind.api.model.Store;
import org.kinotic.grind.api.model.Task;
import org.kinotic.grind.api.model.Tasks;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Parallel definitions: children overlap in time, and the first failure cancels the
 * in-flight siblings.
 */
public class ParallelTest extends AbstractGrindTest {

    @Test
    public void parallelChildrenOverlap() throws Exception {
        // both children must be inside the barrier at once - sequential execution times out
        CyclicBarrier bothRunning = new CyclicBarrier(2);
        JobDefinition job = JobDefinition.create("overlapping", JobScope.CHILD, true)
                .name("overlapping").version("1")
                .task(Tasks.fromCallable("left", () -> bothRunning.await(5, TimeUnit.SECONDS)))
                .task(Tasks.fromCallable("right", () -> bothRunning.await(5, TimeUnit.SECONDS)));

        RunResult result = await(jobService.run(job, JobOwner.system()));

        assertNull(result.error());
    }

    @Test
    public void firstFailureCancelsInFlightSiblings() throws Exception {
        IllegalStateException boom = new IllegalStateException("right side failed");
        CountDownLatch stuckRunning = new CountDownLatch(1);
        JobDefinition job = JobDefinition.create("fail fast", JobScope.CHILD, true)
                .name("fail-fast").version("1")
                .task(Tasks.fromCallable("stuck", () -> {
                    stuckRunning.countDown();
                    return new CompletableFuture<>();
                }))
                .task(Tasks.fromCallable("failing", () -> {
                    // the sibling must be in flight, or the failure has nothing to cancel
                    assertTrue(stuckRunning.await(5, TimeUnit.SECONDS), "stuck task did not start");
                    throw boom;
                }));

        JobRunHandle handle = jobService.run(job, JobOwner.system());
        RunResult result = await(handle);

        assertNotNull(result.error());
        assertTrue(result.error().getMessage().contains("right side failed"));
        assertEquals(ExecutionStatus.FAILED, repository.savedRuns.get(handle.getJobRunId()).getStatus());
        assertEquals(ExecutionStatus.FAILED, repository.taskAt(handle.getJobRunId(), "0/2").getStatus());
        assertEquals(ExecutionStatus.CANCELLED, repository.taskAt(handle.getJobRunId(), "0/1").getStatus());
    }

    @Test
    public void twoTasksStoringOneNameFailTheDefinition() throws Exception {
        JobDefinition fan = JobDefinition.create("fan", JobScope.PARENT, true)
                .task(Tasks.fromCallable("left", () -> new Widget("left")).store(Store.result()))
                // nested, and still a sibling of the task beside it
                .task(Tasks.fromJobDefinition(JobDefinition.create("right", JobScope.PARENT, true)
                                                           .task(Tasks.fromCallable("inner", () -> new Widget("right")).store(Store.result()))));
        JobDefinition job = JobDefinition.create("one name").name("one-name").version("1").task(Tasks.fromJobDefinition(fan));

        RunResult result = await(jobService.run(job, JobOwner.system()));

        assertInstanceOf(IllegalStateException.class, result.error());
        assertTrue(result.error().getMessage().contains("0/1/1") && result.error().getMessage().contains("0/1/2")
                           && result.error().getMessage().contains("'widget'"), result.error().getMessage());
    }

    @Test
    public void aParallelTaskReplacesAValueStoredBeforeItsDefinition() throws Exception {
        AtomicReference<Widget> seen = new AtomicReference<>();
        JobDefinition job = JobDefinition.create("replacing").name("replacing").version("1")
                .task(Tasks.fromCallable("before", () -> new Widget("before")).store(Store.result()))
                .task(Tasks.fromJobDefinition(JobDefinition.create("fan", JobScope.PARENT, true)
                                                           .task(Tasks.fromCallable("widget", () -> new Widget("fan")).store(Store.result()))
                                                           .task(Tasks.fromCallable("project", () -> new ProjectRef("p1")).store(Store.result()))))
                .task(inContext("use", context -> seen.set(context.getBean(Widget.class))));

        RunResult result = await(jobService.run(job, JobOwner.system()));

        assertNull(result.error());
        assertEquals(new Widget("fan"), seen.get());
    }

    @Test
    public void aValueIsFoundWhileASiblingReplacesIt() throws Exception {
        CountDownLatch replacing = new CountDownLatch(1);
        AtomicBoolean lookedUp = new AtomicBoolean();
        JobDefinition job = JobDefinition.create("replacing").name("replacing").version("1")
                .task(Tasks.fromCallable("before", () -> new Widget("before")).store(Store.result("widget")))
                .task(Tasks.fromJobDefinition(JobDefinition.create("fan", JobScope.PARENT, true)
                                                           .task(inContext("replace", context -> {
                                                               // goes on until the last lookup, so each is made during a replacement
                                                               while (!lookedUp.get() && !Thread.currentThread().isInterrupted()) {
                                                                   context.storeBean("widget", new Widget("replacement"));
                                                                   replacing.countDown();
                                                               }
                                                           }))
                                                           .task(inContext("look up", context -> {
                                                               assertTrue(awaitLatch(replacing), "the replacement did not start");
                                                               for (int i = 0; i < 20_000; i++) {
                                                                   context.getBean(Widget.class);
                                                               }
                                                               lookedUp.set(true);
                                                           }))));

        assertNull(await(jobService.run(job, JobOwner.system())).error());
    }

    @Test
    public void aSiblingCancelledByAFailureIsRecordedCancelledWhileTheRunGoesOn() throws Exception {
        AtomicReference<ExecutionStatus> seen = new AtomicReference<>();
        AtomicReference<String> runId = new AtomicReference<>();
        CountDownLatch stuckRunning = new CountDownLatch(1);
        JobDefinition job = JobDefinition.create("going on").name("going-on").version("1").continueOnFailure()
                .task(Tasks.fromJobDefinition(JobDefinition.create("fan", JobScope.CHILD, true)
                                                           .task(Tasks.fromCallable("stuck", () -> {
                                                               stuckRunning.countDown();
                                                               return new CompletableFuture<>();
                                                           }))
                                                           .task(Tasks.fromCallable("failing", () -> {
                                                               assertTrue(stuckRunning.await(5, TimeUnit.SECONDS), "stuck task did not start");
                                                               throw new IllegalStateException("boom");
                                                           }))))
                .task(Tasks.fromRunnable("next", () -> seen.set(repository.taskAt(runId.get(), "0/1/1").getStatus())));

        JobRunHandle handle = jobService.run(job, JobOwner.system());
        runId.set(handle.getJobRunId());
        await(handle);

        assertEquals(ExecutionStatus.CANCELLED, seen.get());
    }

    private static boolean awaitLatch(CountDownLatch latch) {
        try {
            return latch.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Task<Void> inContext(String description, Consumer<JobContext> work) {
        return Tasks.fromCallable(description, new Callable<>() {

            @Autowired
            private JobContext context;

            @Override
            public Void call() {
                work.accept(context);
                return null;
            }
        });
    }

}
