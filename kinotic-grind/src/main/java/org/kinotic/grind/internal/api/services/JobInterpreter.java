package org.kinotic.grind.internal.api.services;

import org.kinotic.grind.internal.api.model.DefaultJobContext;
import org.kinotic.grind.internal.api.model.DefaultJobDefinition;
import org.kinotic.grind.internal.api.model.JobDefinitionTask;
import org.kinotic.grind.internal.model.DefinitionNode;
import org.kinotic.grind.internal.model.ReplayEntry;
import org.kinotic.grind.internal.model.RunCancelledException;
import org.kinotic.grind.internal.model.SerializedState;
import org.kinotic.grind.internal.model.JobNode;
import org.kinotic.grind.internal.model.TaskNode;
import io.vertx.core.Context;
import io.vertx.core.Future;
import io.vertx.core.Promise;
import io.vertx.core.Vertx;
import io.vertx.core.internal.ContextInternal;
import lombok.SneakyThrows;
import org.apache.commons.lang3.Validate;
import org.apache.commons.lang3.time.DurationFormatUtils;
import org.kinotic.grind.api.model.ExecutionStatus;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.JobScope;
import org.kinotic.grind.api.model.TaskReporter;
import org.kinotic.grind.api.model.TaskView;
import org.kinotic.grind.api.model.ViewProducer;
import org.kinotic.grind.api.model.TaskRecord;
import org.kinotic.grind.api.model.Store;
import org.kinotic.grind.api.model.StoreType;
import org.kinotic.grind.api.model.Task;
import org.reactivestreams.Publisher;
import org.springframework.context.ConfigurableApplicationContext;
import reactor.core.publisher.Flux;
import tools.jackson.databind.JsonNode;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Executes one run of a {@link JobDefinition} by walking its task tree on the run's thread,
 * reporting every lifecycle transition to the {@link RunListener}s. Dynamic structure - a
 * task returning a {@link Task} or {@link JobDefinition} - is discovered, reported, and
 * descended into as it appears. Cancellation arrives as thread interruption and unwinds as
 * {@link RunCancelledException} without recording task failures.
 */
public class JobInterpreter {

    // The run contexts a task is in flight on, across every run of this process
    private static final Set<Context> TASK_CONTEXTS = ConcurrentHashMap.newKeySet();

    private final ConfigurableApplicationContext applicationContext;
    private final String runId;
    private final DefaultJobDefinition rootDefinition;
    private final List<RunListener> listeners;
    private final Map<String, ReplayEntry> replay;
    private final StateSerializer stateSerializer;
    private final RunThreadFactory runThreads;
    // Serializes listener dispatch so parallel definitions cannot interleave callbacks
    private final Object dispatchLock = new Object();

    public JobInterpreter(ConfigurableApplicationContext applicationContext,
                          String runId,
                          DefaultJobDefinition rootDefinition,
                          List<RunListener> listeners,
                          Map<String, ReplayEntry> replay,
                          StateSerializer stateSerializer,
                          RunThreadFactory runThreads) {
        this.applicationContext = applicationContext;
        this.runId = runId;
        this.rootDefinition = rootDefinition;
        this.listeners = listeners;
        this.replay = replay;
        this.stateSerializer = stateSerializer;
        this.runThreads = runThreads;
    }

    /**
     * @return true when the caller is a task of a run: its body, or a callback one of the task's
     *         futures dispatched on the run's context while the task is in flight
     */
    public static boolean calledByTask() {
        Context context = runContext();
        return context != null && TASK_CONTEXTS.contains(context);
    }

    /**
     * Executes the run to its terminal state. Never throws: the outcome is reported through
     * the listeners.
     */
    public void run() {
        DefaultJobContext rootScope = new DefaultJobContext(applicationContext);
        try {
            notifyRunStarted();
            List<TaskRecord> staticTree = new ArrayList<>();
            collectRecords("", new DefinitionNode(0, JobDefinitionTask.of(rootDefinition)), staticTree);
            notifyTasksDiscovered("0", staticTree, false);
            notifyRunCompleted(executeDefinition("0", rootScope, rootDefinition));
        } catch (RunCancelledException e) {
            notifyRunCancelled();
        } catch (Throwable t) {
            notifyRunFailed(t);
        } finally {
            rootScope.destroy();
        }
    }

    // Each execute method returns how what it executed ended: COMPLETED, or WARNING when a node the
    // definition goes on after failed at any depth of it. Any other failure it throws
    private ExecutionStatus executeDefinition(String path, DefaultJobContext parentScope, DefaultJobDefinition definition) {
        notifyTaskStarted(path, definition.getDescription(), null);
        // what is created for the definition, the scope its tasks store in first
        Deque<DefaultJobContext> created = new ArrayDeque<>();
        DefaultJobContext scope = parentScope;
        ExecutionStatus ret;
        try {
            // only a definition with a scope of its own takes inputs
            if (definition.getScope() == JobScope.CHILD) {
                if (!definition.getInputs().isEmpty()) {
                    // around the scope results are stored in, so a result is found before an input of
                    // its type, and one stored under an input's name leaves the input as it is
                    scope = scope.createChild();
                    created.push(scope);
                    for (Object input : definition.getInputs()) {
                        ScopeWriter.store(scope, StoreType.RESULT, null, input);
                    }
                }
                scope = scope.createChild();
                created.push(scope);
            }
            if (definition.getTimeout() != null) {
                ret = executeChildrenWithinTimeout(path, scope, definition);
            } else {
                ret = executeChildren(path, scope, definition);
            }
            notifyTaskCompleted(path, ret, Store.none(), null, null, null, null);
        } catch (Throwable t) {
            throw handleTaskFailure(path, t);
        } finally {
            created.forEach(DefaultJobContext::destroy);
        }
        return ret;
    }

    private ExecutionStatus executeChildren(String path, DefaultJobContext scope, DefaultJobDefinition definition) {
        ExecutionStatus ret;
        if (definition.isParallel()) {
            ret = executeChildrenParallel(path, scope, definition);
        } else {
            ret = executeChildrenInTurn(path, scope, definition);
        }
        return ret;
    }

    /**
     * Executes the children on a run thread of their own, which is cancelled when the definition's
     * time limit passes. The definition carries the failure, and the tasks that were in flight are
     * recorded CANCELLED with it.
     */
    private ExecutionStatus executeChildrenWithinTimeout(String path, DefaultJobContext scope, DefaultJobDefinition definition) {
        // A run thread stays cancelled once it is, so what executes after a timeout, the tasks of a
        // parent continuing on failure, needs another
        AtomicReference<ExecutionStatus> ret = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        RunThread thread = runThreads.start("grind-" + runId + "-" + path, () -> {
            try {
                ret.set(executeChildren(path, scope, definition));
            } catch (Throwable t) {
                error.set(t);
            }
        });
        boolean timedOut = false;
        try {
            timedOut = !thread.join(definition.getTimeout());
        } catch (InterruptedException e) {
            // the run itself was cancelled, which joinAll reports; the status is what it reads that from
            Thread.currentThread().interrupt();
        }
        if (timedOut) {
            thread.interrupt();
        }
        joinAll(List.of(thread));

        Throwable failure = error.get();
        // a task may return in spite of its interrupt, so the last one can end without a failure
        if (timedOut && (failure == null || failure instanceof RunCancelledException)) {
            failure = new TimeoutException("\"" + definition.getDescription() + "\" did not finish within "
                    + DurationFormatUtils.formatDurationWords(definition.getTimeout().toMillis(), true, true));
        }
        if (failure != null) {
            rethrow(failure);
        }
        return ret.get();
    }

    private ExecutionStatus executeChild(String parentPath, DefaultJobContext scope, DefaultJobDefinition definition, JobNode child) {
        // a cancellation is recorded before its interrupt lands, so a child that follows a failed one
        // checks both
        if (Thread.currentThread().isInterrupted() || RunThread.cancelled()) {
            throw new RunCancelledException();
        }
        return executeNode(parentPath + "/" + child.sequence(), scope, child, definition.continuesAfterFailureOf(child));
    }

    /**
     * Executes the node, and ends it as {@link ExecutionStatus#WARNING} when it fails though what it
     * belongs to goes on without it.
     */
    private ExecutionStatus executeNode(String path, DefaultJobContext scope, JobNode node, boolean continueOnFailure) {
        ExecutionStatus ret;
        try {
            ret = switch (node) {
                case TaskNode taskNode -> executeTask(path, scope, taskNode);
                case DefinitionNode definitionNode -> executeDefinition(path, scope, definitionNode.definition());
            };
        } catch (RunCancelledException e) {
            throw e;
        } catch (Throwable t) {
            if (!continueOnFailure) {
                rethrow(t);
            }
            ret = ExecutionStatus.WARNING;
        }
        return ret;
    }

    private ExecutionStatus executeTask(String path, DefaultJobContext scope, TaskNode node) {
        ReplayEntry entry = replay.get(path);
        // A task that produced dynamic tasks must re-execute so they are regenerated;
        // the regenerated tasks then consult the replay entries at their own paths
        boolean completedInOriginal = entry != null && !entry.dynamicTasks();

        ExecutionStatus ret;
        if (completedInOriginal && node.store().getType() == StoreType.NONE) {
            // a skipped task keeps what it showed and what it published when the original run completed it
            SerializedState wired = entry.wireValue() != null ? new SerializedState(null, entry.wireValue()) : null;
            notifyTaskStarted(path, node.description(), null);
            ret = ExecutionStatus.COMPLETED;
            notifyTaskCompleted(path, ret, node.store(), null, null, wired, entry.view());
        } else {
            try {
                if (completedInOriginal && node.store().getType() == StoreType.STATE && entry.value() != null) {
                    replayState(path, scope, node, entry);
                    ret = ExecutionStatus.COMPLETED;
                } else {
                    ret = runTask(path, scope, node, completedInOriginal);
                }
            } catch (Throwable t) {
                throw handleTaskFailure(path, t);
            }
        }
        return ret;
    }

    /**
     * Restores a completed task's durable state instead of executing it. Its declared views are
     * built as an execution would build them, from the scope and the replayed value; a task that
     * declares no result view ends on what it showed last when the original run completed it.
     */
    private void replayState(String path, DefaultJobContext scope, TaskNode node, ReplayEntry entry) {
        startTask(path, scope, node);
        String storedName = ScopeWriter.store(scope, node.store().getType(), node.store().getName(), entry.value());
        SerializedState state = stateSerializer.serialize(node.description(), entry.value());
        JsonNode view = node.resultView() != null
                ? buildView(node, node.resultView(), entry.value(), scope)
                : entry.view();
        notifyTaskCompleted(path, ExecutionStatus.COMPLETED, node.store(), storedName, entry.value(), state, view);
    }

    private ExecutionStatus runTask(String path, DefaultJobContext scope, TaskNode node, boolean completedInOriginal) throws Exception {
        // RESULT reloads from its source of truth: the declared reload task when there is one,
        // otherwise the task itself, which must then be safe to re-run
        Task<?> taskToRun = completedInOriginal && node.store().getReloadTask() != null
                ? node.store().getReloadTask() : node.task();
        startTask(path, scope, node);
        // the task executes in a scope of its own holding its TaskReporter, which stays in flight until
        // the result is awaited so callbacks of the task's futures report for it; only a Task or
        // JobDefinition the task returns directly is dynamic work, one a future completes with is a value
        AtomicBoolean inFlight = new AtomicBoolean(true);
        Context context = runContext();
        Object raw;
        Object result;
        TASK_CONTEXTS.add(context);
        try {
            raw = taskToRun.execute(scope.createTaskScope(taskReporter(path, node.description(), context, inFlight)));
            result = raw instanceof Task<?> || raw instanceof JobDefinition ? raw : awaitValue(raw);
        } finally {
            inFlight.set(false);
            TASK_CONTEXTS.remove(context);
        }
        ExecutionStatus ret;
        if (raw instanceof Task<?> dynamicTask) {
            // A dynamic task that declares no store of its own keeps the value as this task's store does
            Store dynamicStore = dynamicTask.getStore() != null ? dynamicTask.getStore() : node.store();
            TaskNode dynamicNode = new TaskNode(1, dynamicTask, dynamicStore);
            discoverDynamic(path, dynamicNode);
            ret = executeNode(path + "/1", scope, dynamicNode, dynamicNode.continueOnFailure());
            notifyTaskCompleted(path, ret, Store.none(), null, null, null, null);
        } else if (raw instanceof JobDefinition dynamicDefinition) {
            DefinitionNode dynamicNode = new DefinitionNode(1, JobDefinitionTask.of(dynamicDefinition));
            discoverDynamic(path, dynamicNode);
            ret = executeDefinition(path + "/1", scope, dynamicNode.definition());
            notifyTaskCompleted(path, ret, Store.none(), null, null, null, null);
        } else {
            JsonNode view = buildView(node, node.resultView(), result, scope);
            String storedName = ScopeWriter.store(scope, node.store().getType(), node.store().getName(), result);
            ret = ExecutionStatus.COMPLETED;
            notifyTaskCompleted(path, ret, node.store(), storedName, result, serializeIfNeeded(node, result), view);
        }
        return ret;
    }

    /**
     * Reports the task started, with the view it declares for its start. A view that cannot be
     * built fails the task once it is reported started, so its record shows where it failed.
     */
    private void startTask(String path, DefaultJobContext scope, TaskNode node) {
        JsonNode view;
        try {
            view = buildView(node, node.startView(), null, scope);
        } catch (RuntimeException e) {
            notifyTaskStarted(path, node.description(), null);
            throw e;
        }
        notifyTaskStarted(path, node.description(), view);
    }

    /**
     * Builds a declared view as JSON, or returns null for none.
     * @throws IllegalStateException when the scope holds no value of the view's source type, or the
     *         view does not serialize
     */
    private JsonNode buildView(TaskNode node, ViewProducer producer, Object result, DefaultJobContext scope) {
        JsonNode ret = null;
        if (producer != null) {
            Object source = null;
            if (producer.source() != null) {
                source = scope.getBeanOrNull(producer.source());
                if (source == null) {
                    throw new IllegalStateException("Task '" + node.description() + "' shows a view built from a "
                            + producer.source().getSimpleName() + " but nothing in the job scope provides one");
                }
            }
            ret = stateSerializer.serializeView(node.description(), producer.producer().apply(result, source));
        }
        return ret;
    }

    // A duplicate of the run context shares the run's task, so it resolves to the context it wraps
    private static Context runContext() {
        Context current = Vertx.currentContext();
        return current instanceof ContextInternal internal ? internal.unwrap() : current;
    }

    /**
     * The {@link TaskReporter} one task is given: its reports attach to that task while it is in
     * flight, from its body or a callback dispatched on the run context it executes on.
     */
    private TaskReporter taskReporter(String path, String description, Context context, AtomicBoolean inFlight) {
        return new TaskReporter() {
            @Override
            public void progress(int percentageComplete, String message) {
                if (accepts()) {
                    notifyTaskProgress(path, percentageComplete, message);
                }
            }

            @Override
            public void view(TaskView<?> view) {
                Validate.notNull(view, "view cannot be null");
                if (accepts()) {
                    notifyTaskViewed(path, stateSerializer.serializeView(description, view));
                }
            }

            // a report blocks the caller on the ledger write, which only the run's own virtual-thread
            // context may do, so a report from a thread the task spawned is dropped
            private boolean accepts() {
                return inFlight.get() && runContext() == context;
            }
        };
    }

    /**
     * Serializes the completed value when something needs its JSON form: durable state always,
     * under the strict {@link StoreType#STATE} contract, otherwise a wire-published value,
     * which only has to serialize since it is never restored.
     */
    private SerializedState serializeIfNeeded(TaskNode node, Object value) {
        SerializedState ret = null;
        if (node.store().getType() == StoreType.STATE) {
            ret = stateSerializer.serialize(node.description(), value);
        } else if (node.store().isWire()) {
            ret = stateSerializer.serializeWireValue(node.description(), value);
        }
        return ret;
    }

    private ExecutionStatus executeChildrenInTurn(String parentPath, DefaultJobContext scope, DefaultJobDefinition definition) {
        ExecutionStatus ret = ExecutionStatus.COMPLETED;
        for (JobNode child : definition.getTasks()) {
            if (executeChild(parentPath, scope, definition, child) == ExecutionStatus.WARNING) {
                ret = ExecutionStatus.WARNING;
            }
        }
        return ret;
    }

    private ExecutionStatus executeChildrenParallel(String parentPath, DefaultJobContext scope, DefaultJobDefinition definition) {
        // each child gets its own virtual-thread context, so context-locals never cross siblings
        List<RunThread> threads = new CopyOnWriteArrayList<>();
        AtomicReference<ExecutionStatus> ret = new AtomicReference<>(ExecutionStatus.COMPLETED);
        AtomicReference<Throwable> firstError = new AtomicReference<>();
        Map<String, String> storedBy = new ConcurrentHashMap<>();
        for (JobNode child : definition.getTasks()) {
            String childPath = parentPath + "/" + child.sequence();
            threads.add(runThreads.start("grind-" + runId + "-" + childPath,
                                         () -> {
                                             try {
                                                 DefaultJobContext childScope = scope.createParallelScope(childPath, storedBy);
                                                 if (executeChild(parentPath, childScope, definition, child) == ExecutionStatus.WARNING) {
                                                     ret.set(ExecutionStatus.WARNING);
                                                 }
                                             } catch (Throwable t) {
                                                 // first failure wins and cancels the siblings; a sibling's
                                                 // own RunCancelledException from that interrupt is
                                                 // swallowed here. Interrupting the failed child itself is
                                                 // harmless - its body is already unwinding
                                                 if (firstError.compareAndSet(null, t)) {
                                                     threads.forEach(RunThread::interrupt);
                                                 }
                                             }
                                         }));
        }
        if (firstError.get() != null) {
            // an early failure may have run before later siblings were added to the list
            threads.forEach(RunThread::interrupt);
        }
        joinAll(threads);
        Throwable error = firstError.get();
        if (error != null) {
            rethrow(error);
        }
        return ret.get();
    }

    private void joinAll(List<RunThread> threads) {
        boolean cancelled = false;
        for (RunThread thread : threads) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                // the run itself was cancelled: stop the children, then keep joining so no
                // child outlives the run
                cancelled = true;
                threads.forEach(RunThread::interrupt);
                joinUninterruptibly(thread);
            }
        }
        if (cancelled) {
            throw new RunCancelledException();
        }
    }

    private void joinUninterruptibly(RunThread thread) {
        boolean joined = false;
        while (!joined) {
            try {
                thread.join();
                joined = true;
            } catch (InterruptedException e) {
                // already cancelling; keep waiting for the child to unwind
            }
        }
    }

    /**
     * Awaits an asynchronous task result: a {@code CompletionStage}, Vert.x {@code Future},
     * or {@code Publisher} (whose last emission is the value). Any other object is the value
     * itself.
     */
    private Object awaitValue(Object raw) {
        Object ret;
        if (raw instanceof CompletionStage<?> stage) {
            ret = awaitStage(stage);
        } else if (raw instanceof Future<?> future) {
            ret = RunThread.await(future);
        } else if (raw instanceof Publisher<?> publisher) {
            ret = awaitPublisher(publisher);
        } else {
            ret = raw;
        }
        return ret;
    }

    private Object awaitStage(CompletionStage<?> stage) {
        Promise<Object> bridged = Promise.promise();
        stage.whenComplete((value, error) -> {
            if (error != null) {
                // a failure that crossed a dependent stage arrives CompletionException-wrapped;
                // strip it so the task sees the raw cause
                bridged.fail(error instanceof CompletionException && error.getCause() != null
                                     ? error.getCause() : error);
            } else {
                bridged.complete(value);
            }
        });
        return RunThread.await(bridged.future());
    }

    private Object awaitPublisher(Publisher<?> publisher) {
        CompletableFuture<?> last = Flux.from(publisher).takeLast(1).next().toFuture();
        try {
            return awaitStage(last);
        } catch (RunCancelledException e) {
            // cancels the subscription, so the publisher stops emitting
            last.cancel(true);
            throw e;
        }
    }

    /**
     * Reports the failure and rethrows it. Cancellation passes through unreported: the
     * recorder marks in-flight tasks CANCELLED when a definition above them fails or the run
     * terminates.
     * @return never, declared so that a caller can throw the call
     */
    @SneakyThrows
    private RuntimeException handleTaskFailure(String path, Throwable error) {
        // a task whose blocking call the cancellation interrupted fails with an exception of its own,
        // and is cancelled all the same
        if (!(error instanceof RunCancelledException) && RunThread.cancelled()) {
            throw new RunCancelledException();
        }
        if (!(error instanceof RunCancelledException)) {
            notifyTaskFailed(path, error);
        }
        throw error;
    }

    @SneakyThrows
    private void rethrow(Throwable error) {
        throw error;
    }

    private void discoverDynamic(String producerPath, JobNode node) {
        List<TaskRecord> records = new ArrayList<>();
        collectRecords(producerPath, node, records);
        notifyTasksDiscovered(producerPath, records, true);
    }

    private void collectRecords(String parentPath, JobNode node, List<TaskRecord> collected) {
        String path = parentPath.isEmpty() ? String.valueOf(node.sequence())
                                           : parentPath + "/" + node.sequence();
        TaskRecord record = new TaskRecord().setId(runId + ":" + path)
                                            .setJobRunId(runId)
                                            .setTaskPath(path)
                                            .setDescription(node.description())
                                            .setIcon(node.icon())
                                            .setStatus(ExecutionStatus.PENDING);
        if (node instanceof TaskNode taskNode) {
            // A store named in the definition is a fact of the task, not of its completion:
            // recorded now so a watcher can tell the tasks apart by what they will store
            if (taskNode.store().getName() != null) {
                record.setStoreType(taskNode.store().getType())
                      .setStoredName(taskNode.store().getName());
            }
        }
        collected.add(record);
        if (node instanceof DefinitionNode definitionNode) {
            for (JobNode child : definitionNode.definition().getTasks()) {
                collectRecords(path, child, collected);
            }
        }
    }

    private void notifyRunStarted() {
        synchronized (dispatchLock) {
            listeners.forEach(RunListener::runStarted);
        }
    }

    private void notifyTasksDiscovered(String parentPath, List<TaskRecord> discovered, boolean dynamic) {
        synchronized (dispatchLock) {
            listeners.forEach(listener -> listener.tasksDiscovered(parentPath, discovered, dynamic));
        }
    }

    private void notifyTaskStarted(String taskPath, String description, JsonNode view) {
        synchronized (dispatchLock) {
            listeners.forEach(listener -> listener.taskStarted(taskPath, description, view));
        }
    }

    private void notifyTaskProgress(String taskPath, int percentageComplete, String message) {
        synchronized (dispatchLock) {
            listeners.forEach(listener -> listener.taskProgress(taskPath, percentageComplete, message));
        }
    }

    private void notifyTaskViewed(String taskPath, JsonNode view) {
        synchronized (dispatchLock) {
            listeners.forEach(listener -> listener.taskViewed(taskPath, view));
        }
    }

    private void notifyTaskCompleted(String taskPath, ExecutionStatus status, Store store, String storedName,
                                     Object storedValue, SerializedState serializedState, JsonNode view) {
        synchronized (dispatchLock) {
            listeners.forEach(listener -> listener.taskCompleted(taskPath, status, store, storedName,
                                                                 storedValue, serializedState, view));
        }
    }

    private void notifyTaskFailed(String taskPath, Throwable error) {
        synchronized (dispatchLock) {
            listeners.forEach(listener -> listener.taskFailed(taskPath, error));
        }
    }

    private void notifyRunCompleted(ExecutionStatus status) {
        synchronized (dispatchLock) {
            listeners.forEach(listener -> listener.runCompleted(status));
        }
    }

    private void notifyRunFailed(Throwable error) {
        synchronized (dispatchLock) {
            listeners.forEach(listener -> listener.runFailed(error));
        }
    }

    private void notifyRunCancelled() {
        synchronized (dispatchLock) {
            listeners.forEach(RunListener::runCancelled);
        }
    }

}
