---
title: "Grind Jobs"
description: "The declarative job framework for long-running platform work."
canonical_url: "https://kinotic.ai/platform/reference/grind-jobs"
---
# Grind Jobs

> The declarative job framework for long-running platform work.

## Overview

Grind (the `kinotic-grind` module) is the platform's job framework: multi-step work such as a project deployment or a provisioning pipeline, expressed as a **job** of **tasks** that share a scope. Its core idea is declarative state injection — instead of threading an ever-growing context object through every step, each task declares what it consumes, injected from the job scope, and what it produces, stored back under a `Store`. Every run is recorded, resumable after a failure, and observable as a live event stream.

## Defining a job

A `JobDefinition` is built fluently. Tasks execute in the order they are added, and each task's result is kept according to the `Store` the task declares:

```java
JobDefinition job = JobDefinition.create("Deploy project")
        .name("project-deploy").version("1")
        .input(project)                       // seeds the scope before the first task
        .task(Tasks.fromCallable("Resolve deploy target", new Callable<DeployTarget>() {

            @Autowired
            private Project project;          // injected from the job scope

            @Override
            public DeployTarget call() {
                return resolveTarget(project);
            }
        }).store(Store.state("deployTarget")))
        .task(Tasks.fromCallable("Sync project source", new Callable<String>() {

            @Autowired
            private DeployTarget target;      // stored by the previous task

            @Override
            public String call() {
                return syncSource(target);
            }
        }));
```

`name` identifies the job across runs and is required to run it. `version` names the shape of its tasks and is recorded on every run: change it whenever the tasks, their order or what they store changes, since a run recorded with a version is [resumed](#resuming-a-run) only by a definition of that version. `input(...)` stores values in the scope as beans, so the first task's dependencies resolve the same way as any other.

A definition holds nothing of a run, so one definition serves any number of runs, including runs that execute at the same time. The two tasks above declare what they take from the scope as `@Autowired` fields, and every execution is given an instance of its own to hold them (see [Task factories](#task-factories)).

Definitions nest: `jobDefinition(...)` adds a whole `JobDefinition` as one task of another. A nested definition declares a `JobScope` — `CHILD` (the default) gives it a scope of its own that is destroyed when it finishes, while `PARENT` lets it store directly into its parent's scope. Passing `parallel = true` to `JobDefinition.create` makes the definition's tasks execute concurrently; the first failure cancels the in-flight siblings. A sequential definition stops at its first failure, unless it is built with `continueOnFailure()`: then every task runs, and the definition fails once all have run, with the first failure — for tasks that do not depend on one another, such as one import per source.

### Task factories

The `Tasks` class adapts plain functional types into tasks. Each factory takes what every task needs, its description and its work; everything else is set with the fluent methods of the returned `Task`. A `Task` is immutable: each fluent method returns a copy, so one instance can be added to several definitions, or serve as a step and as another step's reload task, without either seeing the other's settings. An instance the job scope injects, through an `@Autowired` or `@Value` field, an injected method or a lifecycle callback, written inline as an anonymous class, is the pattern of its task: every execution invokes a new instance of that class, holding what the given one captured and injected against the job scope, so executions that run at the same time, in a parallel definition or in concurrent runs, each hold their own values. A lambda or a method reference has nothing to inject and is invoked by every execution. An injected instance of a named class, or of an inline subclass of a class (`new BaseTask() { ... }`), is refused when the task is built; such a task is written as a named `Callable` class and the class is given to `Tasks.fromClass`, which constructs an instance per execution:

- `Tasks.fromCallable(description, callable)` — the result is the callable's return value
- `Tasks.fromSupplier(description, supplier)` / `Tasks.fromRunnable(description, runnable)`
- `Tasks.fromValue(description, value)` — a constant
- `Tasks.fromClass(description, callableClass)` — a new instance is constructed on each execution, with full injection against the scope
- `Tasks.noop(description)` — does nothing
- `Tasks.transformResult(task, transformer)` — maps another task's result

### Task classes

A whole job can be one annotated class, compiled with `JobDefinition.fromTasks(...)`. Each `@Task` method is a task, executed in `order`; parameters are injected from the scope by type, and the return value is stored back under the method's `store` mode with a name derived from the returned type:

```java
public class ProvisioningTasks {

    @Task(order = 1)
    public ClusterSpec resolveCluster(Project project) { ... }   // stored as "clusterSpec"

    @Task(order = 2, store = StoreType.STATE)
    public TopicPlan planTopics(ClusterSpec cluster) { ... }     // durable decision

}

JobDefinition job = JobDefinition.fromTasks(ProvisioningTasks.class)
                                 .name("provision-kafka").version("1");
```

The class is instantiated once per run with constructor arguments resolved against the application context — it is never a Spring bean itself. Compilation fails fast on duplicate orders and on a task consuming a type that only a later task produces.

## The job scope

`JobContext` is the scope tasks share. Values stored by earlier tasks are available to later ones: beans by type through `@Autowired` injection or `getBean(Class)`, named values through `@Value("${name}")` or `getProperty(String)`. Lookups fall through parent scopes down to the application's own beans and configuration, so a task can inject platform services and job-produced values through the same mechanism.

## Storing results

How a value behaves on resume and whether watchers of the run may see it are independent choices, declared together on an immutable `Store`:

```java
.task(task)                                // keep nothing
.task(task.store(Store.none().wire()))     // keep nothing, publish to watchers
.task(task.store(Store.result("widget")))  // scope value, re-derived on resume
.task(task.store(Store.result("widget").wire()))
.task(task.store(Store.state("decision"))) // durable, replayed on resume
.task(task.store(Store.state("decision").wire()))
```

The `StoreType` axis answers *what survives a resume*:

- **NONE** — the value is discarded. On resume a completed task is skipped.
- **RESULT** — the value is stored in the scope but not persisted. On resume the task re-executes to regenerate it — or its declared reload task runs instead: `Store.result("workload").reload(reloadTask)` pairs a task that creates external state with the task that reloads it from its source of truth, so the creation is never repeated.
- **STATE** — the value is stored in the scope and serialized into the run's `TaskRecord`. On resume it is replayed from the record without executing. The value must survive a JSON round trip: a plain class or record with concrete field types. Generic values such as `List`, `Map`, and `Optional` are rejected at completion, because type erasure would make the record unrestorable.

The `wire()` axis answers *who may see it*: a wired value is serialized as JSON onto the run's `TaskCompletedEvent` and kept on the task's record as its `wireValue`, so watchers — including remote ones, which never receive live objects — can read it while the run executes and after it has finished. The `StoreType` decides what a resume replays; `wire()` decides what watchers see. Durable state stays private unless it opts in — the `stateValue` a resume replays never leaves the server — a result store can publish without being durable, and `Store.none().wire()` publishes a value that exists only for observers. Wire values only have to serialize, never deserialize, so the `STATE` restrictions on generics do not apply to them.

Use `STATE` for decisions and allocations the rest of the run depends on; use `RESULT` for lookups whose source of truth can answer again; add `wire()` for a result the run's remote watchers consume as data. What a console shows for a task is its view, declared separately (see [Presenting a task](#presenting-a-task)).

## Dynamic tasks

Structure can be decided at runtime: a task may return another `Task`, or a whole `JobDefinition`, instead of a value. Only work the task returns directly is dynamic; a `Task` or `JobDefinition` an asynchronous result completes with is a value, stored as any other. The returned work is discovered, reported to watchers as a `TasksDiscoveredEvent` flagged `dynamic` and carrying the producing task's path, and executed in place under that path. A dynamic `Task` that declares no `Store` of its own keeps its value as the producing task's `Store` declares; one that declares its own keeps it that way.

## Asynchronous results and Vert.x

A task may return its value directly, or asynchronously as a `CompletionStage`, a Vert.x `Future`, or a `Publisher` (whose last emission is the value) — the framework awaits it before storing.

Prefer the Vert.x `Future`: it is the platform's async type, and every platform repository and service already returns one. Return a `CompletionStage` only when a library offers nothing else — the Elasticsearch and Azure clients, for instance.

Every run executes on its own Vert.x virtual-thread context, and each parallel child gets its own. Inside a task, `Vertx.currentContext()` resolves, context-locals such as the platform `SecurityContext` participant work, blocking is permitted, and Vert.x futures can be awaited in place:

```java
String answer = vertx.timer(20).map(v -> "ticked").await();   // parks the virtual thread
```

**Never block on a future with CompletableFuture.get() or join() inside a task body.** Return the asynchronous value and let the framework await it, or await a Vert.x future in place with `.await()`. Both of those suspend the run's context so its queued work keeps flowing; `get()` and `join()` park the thread while it still holds the context, which stalls everything queued behind the task:

```java
@Task(order = 2)
public DeployTarget load(DeployTargetRepository repository, Project project) {
    return repository.findById(project.getId())
                     .toCompletionStage().toCompletableFuture().join();   // deadlocks the run
}

@Task(order = 2)
public Future<DeployTarget> load(DeployTargetRepository repository, Project project) {
    return repository.findById(project.getId());                          // the framework awaits it
}

@Task(order = 2)
public DeployTarget load(DeployTargetRepository repository, Project project) {
    return repository.findById(project.getId()).await();                  // or await it in place
}
```

How bad the stall is depends on where the future came from. A future bound to the run's context — anything a platform repository or service hands back — delivers its completion *through* that context, so `get()` waits on a completion queued behind itself and the run hangs permanently. A raw library future completes on its own thread, so the task does eventually proceed, but everything queued on the run's context — record writes, event delivery — waits until it does.

## Running and watching

`JobService` executes definitions:

```java
JobRunHandle handle = jobService.run(job, JobOwner.ofApplication(orgId, appId, projectId));
```

`JobOwner` records which tier the run executes on behalf of — `system()`, `ofOrganization(...)`, or `ofApplication(...)` — and, for an organization or application owner, the project the run served, so runs can be filtered by owner down to one project.

The handle pairs the persistent run's id with the run's event stream. **Execution is lazy**: nothing runs until the first subscriber attaches to `handle.getEvents()`, the job executes exactly once no matter how many subscribers attach, and every subscriber replays the full event history from the beginning. `handle.completion()` returns a future for the terminal outcome (subscribing, and so starting the run, if nothing else has), and `handle.cancel()` aborts the run, recording it as `CANCELLED`. Cancellation interrupts the run's thread, so a task blocked in an interruptible call is cancelled too, whatever exception the interrupted call throws.

The stream emits the sealed `JobRunEvent` family, each carrying the task's `taskPath` — its `/`-separated position in the run's task tree:

- **TasksDiscoveredEvent** — the task tree, at the start of the run and again as dynamic tasks appear; its `dynamic` flag says which, so watchers can mark the producing task the moment it reveals a subtree
- **TaskStartedEvent** — a task began executing, carrying the view it declares for its start
- **TaskProgressEvent** — a running task reported progress, a percentage and a message, or replaced its view, including the result view a task reports just before it completes
- **TaskCompletedEvent** — a task finished, carrying what it stored: the live value for in-process subscribers, and the JSON `wireValue` for wired stores
- **TaskFailedEvent** — a task terminated with a failure

The stream completes when the run does, and errors with the run's failure.

A task never starts a run. `run` and `resume` throw an `IllegalStateException` when a task calls them, from its body or from a callback that one of its futures runs on the run's context while the task is in flight, which fails the task. A task with more work to do returns it as a `Task` or a `JobDefinition` ([Dynamic tasks](#dynamic-tasks)), and it executes as a step of the task's own run, so one run shows the whole of its work.

A run's live stream exists only in the process executing it. The run records the executing
node's id as `JobRun.nodeId`, so remote watchers route their watch request to that node - in a
cluster, any node can serve the persisted runs and records, while the live stream comes from
the one node named on the run.

## Presenting a task

A task declares how a console shows it. Its icon is the name of any [Lucide](https://lucide.dev/icons) icon, in Lucide's kebab-case form such as `folder-git-2`, set with `icon(...)` on the task, or `@Task(icon = ...)` on a task method:

```java
.task(Tasks.fromCallable("Sync project source", syncSource)
           .icon("folder-git-2"))
```

The icon is a fact of the definition, recorded on the task's `TaskRecord` from discovery, so a watcher shows it before the task runs. The console loads each icon's code the first time a task shows it; a name that is not a Lucide icon shows the console's default icon.

A task's detail pane shows a `TaskView`: the key of the component that renders it, and the data that component renders. A view is built through a `TaskViewKind`, which binds the key to the data's type, so a view of one kind cannot be built with another kind's data. Each domain module keeps the kinds its consoles render in one constants class:

```java
public static final TaskViewKind<WorkloadLog> WORKLOAD_LOG = new TaskViewKind<>("workloadLog");
```

A task declares the views it shows, and the latest one it produced is its current view:

```java
.task(Tasks.fromCallable("Sync project source", syncSource)
           .icon("folder-git-2")
           .startView(DeployTarget.class, target -> WORKLOAD_LOG.of(new WorkloadLog(target.syncWorkloadId()))))
.task(Tasks.fromCallable("Resolve artifacts", resolveArtifacts)
           .store(Store.state(ARTIFACTS))
           .resultView(PROJECT_ARTIFACTS::of))
```

- **startView(Source.class, source -> …)** — shown from the moment the task starts, for following what the task does while it runs. Just before the task executes, the value of the source type is looked up in the job scope the way `@Autowired` looks it up, so the data a live view needs must be in the scope when the task starts. A value the scope does not hold fails the task. The class names the source because Java erases a lambda's parameter type.
- **resultView(Result result -> …)**, or **resultView(Source.class, (Result result, Source source) -> …)** — shown once the task completes with a value, built from it: the value it returns, or the value a returned `Future`, `CompletionStage` or `Publisher` completes with. The producer names the result's type — as a method reference does, or as a lambda's declared parameter type — since the task's own type parameter is the future's; a result of another type fails the task. The view is reported as the task's last view, as `TaskReporter.view` reports one, and the task then completes with its result unchanged.
- **TaskReporter.view(view)** — replaces the view while the task runs, from inside the task body; see [Reporting progress](#reporting-progress).

A view reaches watchers on the task's own events — `TaskStartedEvent.view` and `TaskProgressEvent.view` — and the task's `TaskRecord` keeps the latest one in `view`, written whenever it changes, so a finished run, or one whose node left mid-task, shows what the task last showed. A failed task keeps the view it showed when it failed. A view's data is serialized as JSON when the view is produced, and reaches every watcher of the run, so it must never carry secrets. A producer that throws, or data that does not serialize, fails the task.

## Reporting progress

Each task is given a `TaskReporter` of its own in the scope it executes in, so a running task injects it like any other dependency and reports as it works — its progress, and, when what it shows changes, a new view:

```java
@Task(order = 1)
public void pullImage(TaskReporter reporter) {
    reporter.progress(30, "downloading layers");
    reporter.progress(80, "extracting");
}
```

Each report reaches watchers as a `TaskProgressEvent` attributed to the reporting task; a report that only replaces the view carries no percentage. A reporter accepts reports while its task is in flight — until the task's result has been awaited — from the task body and from callbacks dispatched on the run's Vert.x context, so a report made from a callback of the task's own `Future` belongs to the task, and one made after the task completed, or from a thread the task spawned itself, is dropped. A tasks class, one instance serving all its task methods, takes the reporter as a method parameter, as above; a `TaskReporter` field or constructor parameter on it fails `JobDefinition.fromTasks`. Progress is stream-only — it is not persisted with the run's records; a view is. Run-level progress needs no reports at all: watchers compute it from the discovered task tree and the completion events.

## Resuming a run

A `FAILED` or `CANCELLED` run can be resumed with a definition whose `name` and `version` match the recorded run:

```java
JobRunHandle resumed = jobService.resume(originalRunId, buildJob());
```

The resumed run is a new run — with its own id and records, linked to the original through `resumedFrom` and owned by whoever owned the original. Tasks the original run completed are handled by their `StoreType` as described above: skipped, re-run or reloaded, or replayed. A replayed `STATE` task builds its declared views from the scope and the replayed value; a skipped task, or a replayed one that declares no view, keeps the view the original run's record left it showing. A task that produced dynamic tasks re-executes so the dynamic structure is regenerated; the regenerated tasks then consult the original run's records at their own paths.

## Exclusive jobs

A job whose runs must never overlap declares itself exclusive:

```java
JobDefinition job = JobDefinition.create("Roll up usage")
                                 .name("usage-rollup").version("1")
                                 .exclusive()
                                 .task(...);
```

One run of an exclusive job executes at a time across the cluster for an owner. The job's `name` and the run's `JobOwner` — organization, application and project together — identify what is exclusive, so the same job still runs side by side for two organizations, or for two projects of one. A `run` or `resume` started while another run of that name executes for that owner, on any node, is refused: its event stream fails with an `ExclusiveJobRunningException`, an `IllegalStateException`, and nothing of it is recorded, so the refused run never appears among the job's runs. The job can run again as soon as the executing run ends, whether it completed, failed, was cancelled, or its node left the cluster.

`exclusive()` applies to the definition handed to `run` or `resume`; on a definition nested in another it has no effect.

## Run records

Every run persists a `JobRun` — name, version, owner, status, timestamps, error, `resumedFrom`, and the `nodeId` of the executing node — and one `TaskRecord` per task: its `taskPath`, description, icon, status, timestamps, `storeType` and `storedName` (recorded from discovery when the definition names the store, so a watcher can tell the tasks apart before they complete), the serialized `STATE` value in `stateValue`, the wired value in `wireValue`, the latest view in `view`, and the failure message when it failed. The records are the run's durable history: what a dashboard renders after the event stream is gone, and what a resume replays from.

The ledger is written ahead of execution. Each transition is acknowledged by the store before the run moves past it: the `JobRun` and the `PENDING` records of the task tree before the first task starts, a task's `RUNNING` record before its body executes, its `COMPLETED` or `FAILED` record before the next task starts, and the terminal records before the event stream terminates — so a subscriber that sees the stream end can read the final ledger immediately, unless the store refused the run's terminal status three times (below). A node that goes down mid-run therefore leaves a `RUNNING` run whose records name exactly the task that was in flight, rather than losing the run. Every node watches the cluster membership, and a run still `RUNNING` on a node that is no longer a member is ended, since no node will report its end: it is recorded `FAILED` with the condition `SERVER_NODE_LEFT` on its `state.conditions` and the condition's message as its error. The runs are searched for when the membership changes and once more five seconds later, which finds a run recorded as its node left, and a search or a write that fails is made again, a second later and then at twice the previous wait up to five minutes, until it succeeds. The deployment that made the run, named in `state.parent`, is told, and its worker runs the deployment again. A node that is stopping ends its own runs the same way, before it leaves: each run still executing is recorded `FAILED` with `SERVER_NODE_LEFT` and, once that is written, cancelled, so its event stream fails with a `CancellationException`. A run whose end the stopping node could not write keeps executing, and the other nodes end it when the node has left. A run's terminal status is written in place, leaving that state as it is, and entered in the `kinotic_watch_event` ledger with the error the run failed with, under the job's name. Only a `RUNNING` run takes a terminal status, so a run has one end: a node that was cut off from the cluster and finishes a run after it was ended leaves the run `FAILED`.

A run with no record does not execute. When the `JobRun` cannot be written at the start, the run's event stream fails with an `IllegalStateException` carrying the store's failure, and no task starts. The node then reads the run's record and, when the store took it in spite of the failure, ends it `FAILED` with the store's failure as its error, so it does not stay `RUNNING`; a read or a write that fails is made again the way a terminal status is. When the terminal status cannot be written, the node writes it again, a second after the first failure and then at twice the previous wait up to five minutes, until the store takes it or the node stops; the event stream waits for the first three attempts and then terminates, so for that time a finished run can still read `RUNNING`.

## Watching a run remotely

`JobService.watchRun(jobRunId)` attaches to a run executing in this process, replaying it from the start; it returns an empty stream for a run that has finished or never started, and subscribing never starts one. `JobMonitoringService` publishes that stream, and the records behind it, to remote callers in the management-api zone. Each node publishes its own instance, scoped by its node id: the finders are `@ScopeOptional`, so any instance answers an unscoped call, while `watch` must be invoked with the scope recorded on `JobRun.nodeId` — the node whose process holds the live stream:

```java
@Publish
public interface JobMonitoringService {

    @Scope
    String nodeId();

    @ScopeOptional
    Future<Page<JobRun>> findJobRuns(JobRunFilter filter, Pageable pageable);

    @ScopeOptional
    Future<JobRun> findJobRun(String jobRunId);

    @ScopeOptional
    Future<Page<TaskRecord>> findTasks(String jobRunId, Pageable pageable);

    Flux<JobRunEvent> watch(String jobRunId);

}
```

Every call is authorized against the run's recorded owner: an organization or application participant sees only the runs its organization owns, a system participant sees every run. `findJobRuns` narrows the runs on the server by the `JobRunFilter`'s organization, application, project, status and `startedSince`, a field left null matching every run, and its page carries the exact total the filter matches. An organization or application participant's runs are always narrowed to its own organization or application, and a filter naming another one fails. Events cross the wire as JSON carrying a `type` discriminator, and a `TaskCompletedEvent` arrives carrying only its `wireValue` — the live `storedValue` never leaves the executing process:

```json
{
  "type": "taskCompleted",
  "taskPath": "0/3",
  "storeType": "STATE",
  "storedName": "runtimeWorkloadId",
  "wireValue": "wl-8f21"
}
```

A run is kept for 30 days after it ends, as long as the `kinotic_watch_event` ledger keeps the entries of its changes; the `job-run-retention-sweep` [system job](#system-jobs) then deletes it with its task records. The latest run of each job, by the job's name and the organization it ran for, is kept however long ago it ended, so a deployment's latest run can always be read.

A run that is no longer live is rendered from `findJobRun` and `findTasks` alone, so a watcher that reaches a finished run sees the same history the stream would have delivered. The records `findTasks` returns carry a task's value only as its `wireValue`; their `stateValue` and `stateValueType` are cleared, so durable state a task did not wire stays on the server.

## System jobs

A system job is a grind job of the system's own: system users can start it on demand, a job that declares a period also runs on that schedule, and every run, started either way, is listed with its results. Each is a named and versioned `JobDefinition` declared as a Spring bean, and that one definition serves every run of the job; its name identifies the job and is recorded on every run, so it must be unique among the system jobs:

```java
@Component
@RequiredArgsConstructor
public class WorkloadRetentionJob {

    static final int MAX_PER_SWEEP = 5000;

    private final WorkloadRemovalService workloadRemovalService;

    @Bean
    public JobDefinition workloadRetentionSweep() {
        return JobDefinition.create("Deletes the records and logs of workload runs that ended more than 30 days ago")
                            .name("workload-retention-sweep").version("2")
                            .every(Duration.ofHours(1))
                            .task(Tasks.fromCallable("Delete expired workloads", this::sweep));
    }

    private Future<Void> sweep() {
        Date cutoff = new Date(System.currentTimeMillis() - Duration.ofDays(30).toMillis());
        return workloadRemovalService.deleteEndedBefore(cutoff, MAX_PER_SWEEP);
    }
}
```

`JobService` holds the node's system jobs, every `JobDefinition` bean of its Spring context: `findSystemJobs()` returns the definition of each, ordered by name, and `runSystemJob(name)` prepares a run of one on behalf of the system (`JobOwner.system()`), or throws an `IllegalArgumentException` for a name no job has. Two system jobs with one name fail the server's start.

### Schedules

`every(period)` makes a run of the job due once every period, counted from the start of its latest run, and makes the job [exclusive](#exclusive-jobs). The cluster's job manager starts the due runs. It is one cluster singleton, hosted by one of the nodes that hold the system jobs, which the system server requests with `JobService.deployJobManager`. It keeps the time each scheduled job is next due in memory, with one timer set to the earliest of them, and stores nothing: each node that comes to host it works the due times out again from the recorded runs.

- A job is due a period after its latest run on record started, whoever started that run, and at once when it has no run on record. A run an operator starts therefore moves the schedule: the next run is a period after it. A run that fails counts as well, and the next is a period later.
- When a job is due the manager reads its latest run once more and, if a period has passed, has a run started on one of the nodes that hold the system jobs, taking the nodes in turn. The node answers once the run is on record. A node that does not answer is followed by the next one, once the recorded runs show that no run was started.
- A job that comes due while its latest run is still executing is refused its run, as any run of an exclusive job is, and is due again a period later. The manager logs a warning naming that run.
- A job whose latest run cannot be read, whose run no node started, or whose run was refused while its latest run on record is not executing, is due again a minute later. The other jobs keep their schedules.
- After the manager's node fails, or the whole cluster restarts, a job that came due meanwhile runs once, however many periods passed.

Periods are constants in code. During a rolling upgrade the manager schedules the jobs of the node it sits on; once that node restarts, its next host schedules its own.

`SystemJobService`, published in the system zone, lists them and starts them:

```java
@Publish
public interface SystemJobService {

    Future<List<SystemJobDescriptor>> findSystemJobs();

    Future<JobRun> startSystemJob(String name);

}
```

`findSystemJobs` describes each job by its definition's `name`, `version` and `description`, ordered by name. `startSystemJob` runs the named job on behalf of the system (`JobOwner.system()`) on the node that received the call, and completes with the `JobRun` once the run and its task ledger are recorded; it fails for a name no job has. From then on the run is an ordinary job run: listed, read and watched through `JobMonitoringService`.

The system console's **Jobs** page starts them: **Run system job** opens a drawer listing the jobs, and running one opens the new run's page. The page lists every run, the system jobs' runs among them, each marked as the system's. A run's page shows the run as the deployment pages do — its top-level tasks as a pipeline and its whole task tree, including every task a task generated as the run went.

### Workload logs

A step that runs a system workload shows the workload's console log on its row, the way a deployment's steps do: open while the step runs, following new lines once **Follow** is pressed, and readable afterwards from the run's history. The step declares the log as its start view, built from the scope value that holds the workload's id, which must therefore be in the job scope when the step starts (see [Presenting a task](#presenting-a-task)):

```java
.task(Tasks.fromCallable("Run the check's VM", runWorkload)
           .startView(CheckTarget.class, target -> TaskViews.WORKLOAD_LOG.of(new WorkloadLog(target.workloadId()))))
```

The log is read in the organization that owns the run: for a system job, the system's own log tenant, `kinotic-system`.

Kinotic ships these system jobs:

<table>
<thead>
  <tr>
    <th>
      Name
    </th>
    
    <th>
      What it does
    </th>
  </tr>
</thead>

<tbody>
  <tr>
    <td>
      <code>
        osv-import
      </code>
    </td>
    
    <td>
      Imports the vulnerability advisories <a href="https://osv.dev" rel="nofollow">
        OSV
      </a>
      
       changed since the last import, one step per ecosystem, and updates the alerts of the advisories that changed; each step shows how many advisories it stored and removed and how many of their alerts it raised, updated and cleared; a step that fails leaves the others to run. Its last step runs the steps of <code>
        sbom-scan
      </code>
      
       as part of the same run when a scan is due: once a day, and after an import that stored advisories without updating their alerts. Runs hourly
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        sbom-scan
      </code>
    </td>
    
    <td>
      Scans every project's SBOM, showing how many SBOMs it scanned and alerts it cleared, then reads again the advisories OSV no longer lists, one step per ecosystem; a step that fails leaves the others to run. Has no schedule of its own: it runs inside <code>
        osv-import
      </code>
      
       once a day, and on demand, one such run at a time
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        workload-retention-sweep
      </code>
    </td>
    
    <td>
      Runs the <a href="https://kinotic.ai/platform/configuration#workload-retention">
        workload retention
      </a>
      
       sweep. Runs hourly
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        license-renewal
      </code>
    </td>
    
    <td>
      Renews the cluster's <a href="https://kinotic.ai/platform/enterprise-license">
        license key
      </a>
      
       with the license server once the key nears its expiry. Runs daily
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        job-run-retention-sweep
      </code>
    </td>
    
    <td>
      Deletes the job runs that ended more than 30 days ago, each with its task records. A run still executing is kept, and so is the latest run of each job. Runs daily
    </td>
  </tr>
</tbody>
</table>

`kinotic.systemApi.disableOsvImport` removes `osv-import` and `sbom-scan`.


## Sitemap

See the full [sitemap](https://kinotic.ai/sitemap.md) for all pages.
