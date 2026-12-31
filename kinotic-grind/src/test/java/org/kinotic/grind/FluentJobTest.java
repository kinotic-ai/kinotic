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
import org.springframework.beans.factory.UnsatisfiedDependencyException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The fluent authoring surface: ordering, scope storage and injection, nesting, inputs, and
 * asynchronous task results.
 */
public class FluentJobTest extends AbstractGrindTest {

    @Test
    public void executesTasksInDeclaredOrder() throws Exception {
        List<String> seen = new ArrayList<>();
        JobDefinition job = JobDefinition.create("ordered")
                .name("ordered").version("1")
                .task(Tasks.fromRunnable("one", () -> seen.add("one")))
                .task(Tasks.fromRunnable("two", () -> seen.add("two")))
                .task(Tasks.fromRunnable("three", () -> seen.add("three")));

        RunResult result = await(jobService.run(job, JobOwner.system()));

        assertNull(result.error());
        assertEquals(List.of("one", "two", "three"), seen);
        assertEquals(ExecutionStatus.COMPLETED, repository.savedRuns.values().iterator().next().getStatus());
    }

    @Test
    public void storedResultInjectsByType() throws Exception {
        AtomicReference<Widget> seen = new AtomicReference<>();
        JobDefinition job = JobDefinition.create("inject")
                .name("inject").version("1")
                .task(Tasks.fromValue("produce widget", new Widget("w1")).store(Store.result()))
                .task(Tasks.fromCallable("consume widget", new Callable<Void>() {

                    @Autowired
                    private Widget widget;

                    @Override
                    public Void call() {
                        seen.set(widget);
                        return null;
                    }
                }));

        RunResult result = await(jobService.run(job, JobOwner.system()));

        assertNull(result.error());
        assertEquals(new Widget("w1"), seen.get());
    }

    @Test
    public void namedResultResolvesValuePlaceholder() throws Exception {
        AtomicReference<String> seen = new AtomicReference<>();
        JobDefinition job = JobDefinition.create("placeholders")
                .name("placeholders").version("1")
                .task(Tasks.fromValue("produce greeting", "hello grind").store(Store.result("greeting")))
                .task(Tasks.fromCallable("consume greeting", new Callable<Void>() {

                    @Value("${greeting}")
                    private String greeting;

                    @Override
                    public Void call() {
                        seen.set(greeting);
                        return null;
                    }
                }));

        RunResult result = await(jobService.run(job, JobOwner.system()));

        assertNull(result.error());
        assertEquals("hello grind", seen.get());
    }

    @Test
    public void childScopeValuesAreDiscarded() throws Exception {
        AtomicReference<Widget> seenAfterNested = new AtomicReference<>(new Widget("sentinel"));
        JobDefinition nested = JobDefinition.create("nested child", JobScope.CHILD)
                .task(Tasks.fromValue("produce widget", new Widget("scoped")).store(Store.result()));
        JobDefinition job = JobDefinition.create("child scope")
                .name("child-scope").version("1")
                .task(Tasks.fromJobDefinition(nested))
                .task(probe(seenAfterNested));

        RunResult result = await(jobService.run(job, JobOwner.system()));

        assertNull(result.error());
        assertNull(seenAfterNested.get());
    }

    @Test
    public void parentScopeValuesRemainVisible() throws Exception {
        AtomicReference<Widget> seenAfterNested = new AtomicReference<>();
        JobDefinition nested = JobDefinition.create("nested parent", JobScope.PARENT)
                .task(Tasks.fromValue("produce widget", new Widget("shared")).store(Store.result()));
        JobDefinition job = JobDefinition.create("parent scope")
                .name("parent-scope").version("1")
                .task(Tasks.fromJobDefinition(nested))
                .task(probe(seenAfterNested));

        RunResult result = await(jobService.run(job, JobOwner.system()));

        assertNull(result.error());
        assertEquals(new Widget("shared"), seenAfterNested.get());
    }

    @Test
    public void inputsSeedTheScope() throws Exception {
        AtomicReference<Widget> seen = new AtomicReference<>();
        JobDefinition job = JobDefinition.create("inputs")
                .name("inputs").version("1")
                .input(new Widget("seeded"))
                .task(probe(seen));

        RunResult result = await(jobService.run(job, JobOwner.system()));

        assertNull(result.error());
        assertEquals(new Widget("seeded"), seen.get());
    }

    @Test
    public void inputsOfANestedDefinitionSeedItsScope() throws Exception {
        AtomicReference<Widget> seenByNested = new AtomicReference<>();
        AtomicReference<Widget> seenByDynamic = new AtomicReference<>();
        AtomicReference<Widget> seenAfterwards = new AtomicReference<>();
        JobDefinition job = JobDefinition.create("nested inputs")
                .name("nested-inputs").version("1")
                .task(Tasks.fromJobDefinition(JobDefinition.create("nested").input(new Widget("nested")).task(probe(seenByNested))))
                .task(Tasks.fromCallable("generate",
                                         () -> JobDefinition.create("dynamic").input(new Widget("dynamic")).task(probe(seenByDynamic))))
                .task(probe(seenAfterwards));

        RunResult result = await(jobService.run(job, JobOwner.system()));

        assertNull(result.error());
        assertEquals(new Widget("nested"), seenByNested.get());
        assertEquals(new Widget("dynamic"), seenByDynamic.get());
        assertNull(seenAfterwards.get());
    }

    @Test
    public void aNamedResultIsFoundBeforeAnInputOfItsType() throws Exception {
        AtomicReference<Widget> seen = new AtomicReference<>();
        JobDefinition job = JobDefinition.create("painting")
                .name("painting").version("1")
                .input(new Widget("input"))
                .task(Tasks.fromCallable("paint", () -> new Widget("painted")).store(Store.result("painted")))
                .task(lookUp(context -> seen.set(context.getBean(Widget.class))));

        RunResult result = await(jobService.run(job, JobOwner.system()));

        assertNull(result.error());
        assertEquals(new Widget("painted"), seen.get());
    }

    @Test
    public void aResultStoredUnderTheNameOfAnInputLeavesTheInputInPlace() throws Exception {
        AtomicReference<Widget> input = new AtomicReference<>();
        AtomicReference<ProjectRef> stored = new AtomicReference<>();
        JobDefinition job = JobDefinition.create("sharing a name")
                .name("sharing-a-name").version("1")
                .input(new Widget("input"))
                .task(Tasks.fromCallable("project", () -> new ProjectRef("p1")).store(Store.result("widget")))
                .task(lookUp(context -> {
                    input.set(context.getBean(Widget.class));
                    stored.set(context.getBean(ProjectRef.class));
                }));

        RunResult result = await(jobService.run(job, JobOwner.system()));

        assertNull(result.error());
        assertEquals(new Widget("input"), input.get());
        assertEquals(new ProjectRef("p1"), stored.get());
    }

    @Test
    public void aDefinitionInItsParentsScopeTakesNoInputs() {
        JobDefinition nested = JobDefinition.create("nested", JobScope.PARENT);

        assertThrows(IllegalStateException.class, () -> nested.input(new Widget("nested")));
    }

    @Test
    public void twoInputsOfOneClassAreRefused() {
        JobDefinition job = JobDefinition.create("inputs").input(new Widget("first"));

        assertThrows(IllegalArgumentException.class, () -> job.input(new Widget("second")));
    }

    @Test
    public void twoInputsWhoseClassesShareANameAreRefused() {
        JobDefinition job = JobDefinition.create("inputs").input(new Widget("first"));
        class Widget {
        }
        // stored under the same name as a Widget, which a bean name starts in lower case
        class widget {
        }

        assertThrows(IllegalArgumentException.class, () -> job.input(new Widget()));
        assertThrows(IllegalArgumentException.class, () -> job.input(new widget()));
    }

    @Test
    public void anUnnamedResultReplacesTheEarlierOneOfItsType() throws Exception {
        AtomicReference<Widget> seen = new AtomicReference<>();
        JobDefinition job = JobDefinition.create("replacing")
                .name("replacing").version("1")
                .task(Tasks.fromCallable("first", () -> new Widget("first")).store(Store.result()))
                .task(Tasks.fromCallable("second", () -> new Widget("second")).store(Store.result()))
                .task(probe(seen));

        RunResult result = await(jobService.run(job, JobOwner.system()));

        assertNull(result.error());
        assertEquals(new Widget("second"), seen.get());
    }

    @Test
    public void aValueOfTheNearestScopeIsInjected() throws Exception {
        appCtx.getBeanFactory().registerSingleton("applicationWidget", new Widget("application"));
        AtomicReference<Widget> seenByNested = new AtomicReference<>();
        AtomicReference<Widget> seenAfterwards = new AtomicReference<>();
        JobDefinition job = JobDefinition.create("scopes")
                .name("scopes").version("1")
                .task(Tasks.fromCallable("outer", () -> new Widget("outer")).store(Store.result("outer")))
                .task(Tasks.fromJobDefinition(JobDefinition.create("nested")
                                                           .task(Tasks.fromCallable("inner", () -> new Widget("inner")).store(Store.result("inner")))
                                                           .task(probe(seenByNested))))
                .task(probe(seenAfterwards));

        RunResult result = await(jobService.run(job, JobOwner.system()));

        assertNull(result.error());
        assertEquals(new Widget("inner"), seenByNested.get());
        assertEquals(new Widget("outer"), seenAfterwards.get());
    }

    @Test
    public void aFieldNamedAsAStoredValueTakesItOverANearerOne() throws Exception {
        AtomicReference<Widget> seen = new AtomicReference<>();
        JobDefinition job = JobDefinition.create("names")
                .name("names").version("1")
                .task(Tasks.fromCallable("outer", () -> new Widget("outer")).store(Store.result("widget")))
                .task(Tasks.fromJobDefinition(JobDefinition.create("nested")
                                                           .task(Tasks.fromCallable("inner", () -> new Widget("inner")).store(Store.result("inner")))
                                                           .task(probe(seen))));

        RunResult result = await(jobService.run(job, JobOwner.system()));

        assertNull(result.error());
        assertEquals(new Widget("outer"), seen.get());
    }

    @Test
    public void twoValuesOfOneScopeAreAmbiguousToAFieldThatNamesNeither() throws Exception {
        JobDefinition job = JobDefinition.create("ambiguous")
                .name("ambiguous").version("1")
                .task(Tasks.fromCallable("first", () -> new Widget("first")).store(Store.result("first")))
                .task(Tasks.fromCallable("second", () -> new Widget("second")).store(Store.result("second")))
                .task(probe(new AtomicReference<>()));

        RunResult result = await(jobService.run(job, JobOwner.system()));

        assertInstanceOf(UnsatisfiedDependencyException.class, result.error());
    }

    @Test
    public void awaitsAsynchronousTaskResults() throws Exception {
        AtomicReference<Widget> seen = new AtomicReference<>();
        JobDefinition job = JobDefinition.create("async")
                .name("async").version("1")
                .task(Tasks.fromCallable("produce later",
                                         () -> CompletableFuture.supplyAsync(
                                                 () -> new Widget("eventually"),
                                                 CompletableFuture.delayedExecutor(50, TimeUnit.MILLISECONDS,
                                                                                   Executors.newSingleThreadExecutor())))
                      .store(Store.result()))
                .task(probe(seen));

        RunResult result = await(jobService.run(job, JobOwner.system()));

        assertNull(result.error());
        assertEquals(new Widget("eventually"), seen.get());
    }

    @Test
    public void aNestedDefinitionTakesNoStoreOrViewOfItsOwn() {
        Task<JobDefinition> nested = Tasks.fromJobDefinition(JobDefinition.create("nested").task(Tasks.noop("work")));

        assertThrows(UnsupportedOperationException.class, () -> nested.store(Store.result()));
        assertThrows(UnsupportedOperationException.class, () -> nested.startView(Widget.class, widget -> null));
        assertThrows(UnsupportedOperationException.class, () -> nested.resultView(result -> null));
    }

    @Test
    public void storeReturnsACopyLeavingTheOriginalTaskAsItWas() throws Exception {
        Task<Widget> base = Tasks.fromValue("produce widget", new Widget("shared"));
        JobDefinition job = JobDefinition.create("copies")
                .name("copies").version("1")
                .task(base.store(Store.result("first")))
                .task(base.store(Store.result("second")))
                .task(base);

        JobRunHandle handle = jobService.run(job, JobOwner.system());
        RunResult result = await(handle);

        assertNull(result.error());
        assertNull(base.getStore());
        assertEquals("first", repository.taskAt(handle.getJobRunId(), "0/1").getStoredName());
        assertEquals("second", repository.taskAt(handle.getJobRunId(), "0/2").getStoredName());
        assertNull(repository.taskAt(handle.getJobRunId(), "0/3").getStoredName());
    }

    private Task<Void> lookUp(Consumer<JobContext> lookups) {
        return Tasks.fromCallable("look up", new Callable<>() {

            @Autowired
            private JobContext context;

            @Override
            public Void call() {
                lookups.accept(context);
                return null;
            }
        });
    }

    private Task<Void> probe(AtomicReference<Widget> target) {
        return Tasks.fromCallable("probe widget", new Callable<>() {

            @Autowired(required = false)
            private Widget widget;

            @Override
            public Void call() {
                target.set(widget);
                return null;
            }
        });
    }

}
