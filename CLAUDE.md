# kinotic

## Building in Claude Code Cloud

The cloud environment has JDK 21 installed, but the project requires JDK 25. Download it first if not already present (Oracle CDN is in the egress allowlist). The URL serves the latest JDK 25 update, so the archive's versioned top-level directory is stripped and the JDK always lands in `/tmp/jdk25`:

```bash
curl -sL "https://download.oracle.com/java/25/latest/jdk-25_linux-x64_bin.tar.gz" -o /tmp/jdk25.tar.gz
mkdir -p /tmp/jdk25 && tar xzf /tmp/jdk25.tar.gz -C /tmp/jdk25 --strip-components=1
```

Then build with JDK 21 as the Gradle daemon (has the egress proxy CA certs) and JDK 25 for compilation:

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
./gradlew :kinotic-core:compileJava \
  -Porg.gradle.java.installations.paths=/tmp/jdk25
```

If the build fails resolving the jreleaser plugin (403 from the Gradle plugin portal), add `CLAUDE_CLOUD_COMPILE=true`. This swaps to convention plugins that omit jreleaser/publishing:

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
CLAUDE_CLOUD_COMPILE=true ./gradlew :kinotic-core:compileJava \
  -Porg.gradle.java.installations.paths=/tmp/jdk25
```

This flag has no effect on normal builds — omitting it uses the default Java 25 toolchain with full publishing support.

## Agree before changing

While the user is discussing a change, make none until the user agrees to it. A question, a concern
or a remark about a design ("why did we create X", "what is Y", "this name has the same problem")
is discussion, never a go-ahead: answer it, say what you would change, and ask. Agreement with one
part of a proposal is not agreement with the rest, and a go-ahead covers only the change it
answered. Reading code and running read-only commands to answer is fine; an edit, a commit, a push,
a pull request or a comment on GitHub waits for the user's yes.

## Branch and pull request workflow

A merged pull request is finished — never stack new commits onto its history, and never reuse
it to track follow-up work. A merge leaves the working branch as it is: don't reset, push or
recreate it then, since the maintainer may have deleted it. Only once there is new work to
commit on it, restart the branch from the latest `develop` (keeping the same branch name, with
a force-with-lease push if it still exists on the remote) and open a **new** pull request for
that work. If the branch carries unmerged commits, rebase them onto the new base instead of
discarding them.

## Enterprise Features live in `ee` packages

The root `LICENSE.md` licenses everything under the Elastic License 2.0 with the Kinotic Additional Limitations, except Kinotic RPC and `kinotic-common`, under the Apache License 2.0 (see below), and Enterprise Implementations, under the Kinotic Enterprise License (`LICENSE-ENTERPRISE`). An Enterprise Implementation is any file in a Java package with a segment named `ee`. To make a capability enterprise-only, put its classes in the `internal/api/ee/` tree of the module the capability belongs to, mirroring `internal/api/` (`internal/api/ee/services/`). Only where an interface already has a free implementation and an Enterprise one does that interface live in `api/ee/` (`SecretStorageBackend`, with `InMemoryBackend` and `AzureKeyVaultBackend`). An Enterprise class another module has to reach lives in `api/ee/` as well, mirroring `api/`: the repositories of what the User Specific Experience keeps are in `kinotic-domain`'s `api/ee/repositories`, where the application delete job loads them. The package name is the license designation, whichever module the package is in, so an `ee` package may hold a single file, and a class that moves between modules keeps its `ee` segment. Never put Enterprise code in a Kinotic RPC module or in `kinotic-common`.

## Kinotic RPC stands alone

Kinotic RPC — `kinotic-core`, `kinotic-api-gateway`, `kinotic-client`, `kinotic-idl`, and the `core` and `idl` packages in `kinotic-js/workspace/packages/` — is licensed under the Apache License 2.0 (`LICENSE-APACHE`) so it can be used without Kinotic OS. None of its modules may depend on a Kinotic OS module (domain, persistence, management-api, system-api, the servers); `org.kinotic.java-common-conventions` fails the build if one declares such a project dependency. Code that only Kinotic OS uses belongs in an OS module, never in core, and anything RPC needs from the OS's model goes through an interface in core that the OS implements (`ZoneRulesResolver`, implemented by domain's `ScopedParticipantZoneRulesResolver`). A setting both RPC and the OS read lives on core's `KinoticProperties` (`kinotic.cors`).

`kinotic-common` is Apache-licensed too and holds the server code Kinotic OS shares with a server built on Kinotic RPC alone (provider sign-in, in `org.kinotic.common.api.oidc`). It depends on no Kinotic OS module, which the same build check enforces, and not on `kinotic-core`. Shared code of that sort goes there as a package, never into core and never into a new module of its own.

## The event bus prefers the local node

A service request runs on the node it was sent from whenever that node hosts the service.
`DefaultEventBusService.createDeliveryOptions` pins a `srv://` send to the local consumer with
`setLocalOnly(true)`, and Vert.x round-robins across the cluster only when the node has no consumer
for the address. A client's request is sent from the pod that holds its connection, so load balancer
routing decides which pod handles it: sticky routing keeps a client's calls on the pod that holds its
in-memory state. Never assume the event bus spreads the requests of one connection across pods.

## Don't guess from names

Names suggest meaning but don't define it. Before using an annotation, framework hook, base class, or library helper you haven't used in this codebase before, read its source or docs and confirm what it actually does. Don't infer behaviour from a plausible-sounding name and ship it. If you can't verify the behaviour, ask — don't write a comment justifying the guess.

## Say system, never platform, for the system's own scope

The tier above every organization is the **system**: its users are system users, its jobs are
system jobs, the runs, workloads, secrets and log tenant it owns are the system's, and its console
is the system console. Name that scope *system* in every identifier, label, comment, Javadoc and
doc, never *platform* (`JobOwner.system()`, `SystemJobService`, `kinotic-system`). *Platform* is
only the product itself, Kinotic as a whole ("the Kinotic platform"). The old name still turns up
in surrounding code; rename it to *system* when the scope is meant, rather than copying it.

## Java Conventions

Always use Lombok where possible: `@Getter`, `@Setter`, `@Accessors(chain = true)`, `@NoArgsConstructor`, `@RequiredArgsConstructor`, `@Slf4j`, `@Data`, `@Builder`. Prefer `@RequiredArgsConstructor` over hand-written constructors for dependency injection. Use `@Slf4j` instead of manual `LoggerFactory.getLogger()` calls.

Prefer a single `return` per method. Guard clauses that short-circuit errors or degenerate cases at the top of a method are fine (throwing, or bailing before the real work), but branching LOGIC paths use if/else assigning a result variable that is returned once at the end (the `String ret; if (...) { ret = ...; } else { ret = ...; } return ret;` idiom used throughout the codebase) — never a `return` inside each branch.

Use `enum` for any field whose value is constrained to a known set — never `String` with magic-string constants. Spring and Vert.x both auto-coerce JSON strings to enum values when deserializing into typed POJOs (Jackson's `@JsonCreator` / case-insensitive matching is built-in), so the wire contract stays string-friendly while the in-process type catches typos at compile time. Examples: `DelegateType`, `OidcProviderType`.

An enum that says what sort of thing something is gets named `<Thing>Type` (`DelegateType`, `OidcProviderType`), never `<Thing>Kind`, and the field holding it is `type`, never `kind`.

When bridging a `CompletableFuture` into Vert.x, always pass the context: `Future.fromCompletionStage(stage, vertx.getOrCreateContext())`, never the single-argument overload. The stage may complete on a foreign thread (Azure SDK, Caffeine loader, JDK executor), and without the context argument everything composed after it leaves the request's Vert.x context — breaking anything downstream that reads a context-local, such as `SecurityContext`'s participant. For delays, use `vertx.timer(...)` instead of a JDK scheduled executor for the same reason.

## MCP tools

`@McpTool` on a `@Publish`ed service interface exposes every function as an MCP tool, and everything about each tool is derived: the title from the service and method names, the description from the method's Javadoc, and the behavior hints from the words in the method name (`find`/`get` → read-only, `save`/`delete` → destructive and idempotent, `create`/`send` → neither, `...IfNotExist` → idempotent). A method-level `@McpTool` is what exposes a single function of a service that has no type-level one (`LogService.findWorkloadLog`), and a bare one still derives everything. Set a value on it only to override a derivation that comes out wrong, e.g. `ProjectService.findByRepoFullName` retitles itself "Find by GitHub Repo", `JobMonitoringService.findJobRun` sets `readOnlyHint` because its name reads "run" as a verb, and `retryRepoInitialization` sets `openWorldHint` which no name can imply. An annotation that sets any hint to `true` gives all four hints exactly as written, so one that overrides a hint also sets every other hint the function needs, including those its name implies, and one that overrides none sets no hint.

A caller knows only what the schema says of an argument, and that is derived too: its description is the `@param` Javadoc, and it is required unless the interface marks it `@Nullable` (jspecify). Document every parameter of a tool with a `@param` that states what the type cannot, and mark each one that may be left out `@Nullable`; `McpServiceSchemaTest` fails on an argument with no description.

## Package Structure (Crucial!!)

Both Java and TypeScript modules follow the same layout convention. The rule is: if something will be used by another module/node, it belongs in `api/`. If not, it belongs in `internal/`. The `internal/` structure mirrors `api/` for implementations.

- `api/` — Public interfaces, types, and DTOs used by other modules or nodes (shared/exported)
- `internal/` — Everything private to this module (not shared/exported)
  - `internal/api/` — Implementations of public `api/` interfaces (`@Publish`, `@Component`, etc.)
  - `internal/api/model/` — DTOs and value objects only used within this module

The `internal/api/` structure mirrors `api/` for implementations. Example: `api/services/ITodoService` -> `internal/api/services/DefaultTodoService`. 

A package holds only what its name says. A `services/` package holds services and nothing else. A type that only carries data (a record, a DTO, a parameter or result type of a service method) is a model and lives in a `model/` package, never beside the service that takes or returns it: `api/model/` when another module uses it, `internal/api/model/` when none does. An exception lives in `exceptions/` (`api/exceptions/`). The `ee` tree mirrors each of these (`api/ee/model/`, `api/ee/exceptions/`, `internal/api/ee/model/`). The package is always the one in the type's own module: a type is never moved to another module to find it a home when that would add a dependency.

A model is a Data Transfer Object (Fowler, *Patterns of Enterprise Application Architecture*): it carries data and nothing else. What decides is what the type holds, never its Java kind, so a record that holds a client, a callback or another service is not a model. A type that holds live collaborators or behavior is a pattern object of the services that use it and shares their package: a Parameter Object or Context Object (Fowler; *Core J2EE Patterns*) that hands a service its collaborators, a Method Object or Command (Beck; GoF) that runs one operation and holds its state while it runs, a Strategy or Adapter (GoF) that a service calls through.

Name a class for the design pattern it implements. This is a Java application, so its names come from the patterns Java developers already know: those of the Gang of Four, *Effective Java* and *Patterns of Enterprise Application Architecture*, as the JDK and Spring use them. The pattern comes first. Decide what role the class plays, and let the pattern that describes that role give the class both its shape and its name, so a reader who knows the pattern knows what to expect. When no pattern describes the role, do not invent a word for it: the code most likely belongs in a class that already exists. The bare name of the thing a class manages or carries is the name of a model, never of a service or of a pattern object.

When creating code to store data, call it a Repository, not a Store. If there is advanced logic needed outside of CRUD, create a Service that delegates to the Repository.

Configuration follows the same split: `api/config/` contains `@ConfigurationProperties` classes and settings POJOs meant to be configured by users, while `internal/config/` contains Spring `@Configuration` classes that wire beans internally. This applies to all modules.

Don't create a new package or folder to hold a single file. Single-file folders just spread related code across the tree without aiding discoverability. Place the file in the nearest existing package that fits. A new subpackage is justified once there are at least two or three related files that genuinely belong together.

***Give every top-level type its own file. Don't nest a class, enum, or record inside an interface — DTOs, result types, and enums that appear in an interface's method signatures belong in their own files in the same package, not inlined in the interface body. Nesting buries types, makes them awkward to import, and bloats the interface. The same applies to types nested inside a class purely for convenience.***

## Comments

**IMPORTANT: Write comments the way you would explain the code to another developer.**

Javadoc — block comments on classes, methods, fields, anything else — describes the contract from the caller's perspective: what something is for, what guarantees it makes, what the inputs and outputs mean. It should not document implementation details — how the class persists, which helper it delegates to, what bypass mechanism it uses internally — that's noise for someone using the API and rots when the implementation changes. Also they should not document what something does not do. Only what it does do. (Unless it is a security concern, Does not validate user) 

Inline comments inside method bodies are different: they're for implementation details that aren't obvious from reading the code, and only when they aren't. A subtle invariant, the reason for an unusual ordering, a workaround for a specific bug, a non-obvious choice between two valid approaches — those earn an inline comment. Self-evident code does not. If you find yourself writing a comment that restates what the next line does, delete it. Like Javadoc, an inline comment says what the code does, never what it does not do.

The split is about audience, not formatting. Javadoc is for **consumers** of the API; inline is for **maintainers** of the body. Before writing a comment, ask which one needs it. The rationale for a defensive check, a workaround, or a tricky ordering belongs inline next to the code that does it — never in the Javadoc, even if it explains why the method behaves the way it does. The caller doesn't care that an org-mismatch returns null because of an ES shard-hashing edge case; they care that it returns null when there's no doc for that org. The "because" stays in the body.

Keep comments concise — usually a single line. Spend more words only where the logic is genuinely not straightforward and the extra explanation earns its place: a subtle invariant, a non-obvious interaction, a reason that isn't visible in the code. A comment's length should track how hard the code is to follow, not how important the code is.

Comment the code as it is now, not its history. Don't narrate what the code used to do or the edit you're making — no "before", "previously", "used to", "changed from", or "now does X instead" phrasing. The diff and git history record what changed; the comment describes the present state.

Use standard programming vocabulary in comments — the terms from GoF, Fowler's Refactoring, and the JDK/framework docs: delegate, factory, guard clause, invariant, idempotent, race condition, callback, dispatch. Never literary metaphors or coined phrases ("prologue", "dance", "journey", "saga"). Reference the actual method and class names involved rather than describing them indirectly. State cause and effect directly.

Never remove or alter an existing authorship comment — `Created by <name> on <date>`, `@author`, or similar attribution. Preserve it verbatim (name, accents, emoji, date, punctuation) when editing or refactoring a file, including when you rewrite the surrounding Javadoc/JSDoc, and carry it with the type if you move that type to another file.

## Properties
Properties should never be created for something that will not need to be configured differently in different environments. i.e. Kinotic Cloud dev vs Kinotic Cloud prod. In the case of a route or something that will be the same for multiple environments, create a constant.

Never gate a bean on a Spring profile — `@Profile` is for test contexts only; profile-gated beans are hard to audit. Profiles are property bundles: an `application-<name>.yml` selects property values for a deployment shape. Which modules a server runs is decided by its server module: every library module auto-configures once it is on the runtime classpath, so the server's `build.gradle` dependencies select the modules, and `@SpringBootApplication(exclude = …)` excludes the auto-configuration of a module the server needs only for its types (`TestServerApplication` excludes `KinoticDomainAutoConfiguration`). Enabling or disabling a feature within a module is done with an explicit `kinotic.*` property read by `@ConditionalOnProperty` (`kinotic.managementApi.github.disableProvisioner` is the established idiom), so what a deployment runs can be read from its server module and YAML alone.

One fact, one property. Never add a property whose value always equals another property's: a per-server copy of a setting, or a feature's own copy of a URL or domain that another module already configures. Put the fact in one property on the properties class of the nearest module that every reader of it loads, decided by where it is needed, never by default in a catch-all: the management server's API URL is read by management-api and the management server, which loads management-api, so it is `kinotic.managementApi.apiBaseUrl`; the app API URL is also read by the app server, which loads only kinotic-domain, so it is `kinotic.domain.appApiBaseUrl`. Derive anything else from that one property in code. Before adding a property, grep the yml profiles, Helm values, Terraform and compose files for the value it would hold; if another property already holds it, read that one. Two properties that must always match are Shotgun Surgery across every deployment file, and a bug the first time one is changed without the other.

Properties are always scoped to the module and feature they configure: a setting lives as a field on the properties class of the thing it controls, nested under that module's tree (`kinotic.managementApi.github.disableProvisioner`, `kinotic.systemApi.deployment.managementServer.host`). The only root-level `kinotic.*` entries are genuinely system-wide settings. Never park a feature-level flag at the root — a flag whose home class exists belongs on it, both as a field and in the `@ConditionalOnProperty` path.

## Dependency Versions

Never hardcode a dependency version in a module `build.gradle`. Every version lives as a `*Version` property in `gradle.properties` (kept alphabetical) and is pinned once in the `dependencyManagement` block of `buildSrc/src/main/groovy/org.kinotic.java-common-conventions.gradle`. The module declares the artifact with no version, so the managed version applies.

One version per artifact across every module, one place to bump it. A literal version repeated across modules is Shotgun Surgery; the same artifact pinned at two versions in two files is a latent bug. Verify a move with `dependencyInsight` on the module's `compileClasspath` — `selected by rule` confirms the managed version is in effect.

## Never work around an unpublished npm package

When a change needs an npm package version that is not on the registry yet — a new
package, or a cross-boundary bump like the CLI depending on a new workspace package —
declare the real dependency and ask the maintainer to publish. Never dodge the publish
with an image-level install, a `file:`/`link:` reference, a vendored tarball, or a
downgrade to an older published version that lacks what the change needs. The publish is
part of the change, and asking for it is always cheaper than the workaround.

## Snapshot versions — nothing is in stone

While `kinoticVersion` in `gradle.properties` is a `-SNAPSHOT`, no released artifact depends on this code, so there is nothing to stay backwards-compatible with: rename fields, break APIs, and reshape wire contracts freely. Deprecation shims and compatibility fallbacks start when the first release exists — building them sooner is Speculative Generality.

Migrations are the exception: users are onboarding onto the beta, so their data must survive every deploy. A migration that has been applied is never edited, `V1__init.sql` included. A schema change or a change to seeded rows is a new versioned file (`V<n>__<description>.sql`, with environment suffixes when it only applies to some environments). A column is added with `ALTER TABLE ... ADD COLUMN`, and a sub-field of an `OBJECT` column by adding the column again with only the new sub-field, which Elasticsearch merges into the existing mapping. Elasticsearch cannot retype a mapped field, so a column that changes type is a new column beside the old one. The change that adds it carries the existing rows' values into the new column, and the old column then stays mapped and unused.

A migration runs while the previous release's servers still serve. A deploy replaces one container at a time, the migration first, so for a few minutes servers of both releases run against the new schema, and every migration must work with the previous release's code. Adding a table, a column or seeded rows does: a server ignores a stored field its model lacks. Deleting or rewriting data the previous release reads, or changing what a column means, does not. Split such a change across two releases: first the code that stops reading the data, then, in a later release, the migration that removes or rewrites it. The only other way is a deploy in a planned downtime window, and the change says so.

## Keep migrations in sync with persisted entities

Every entity stored through an Elasticsearch-backed Repository gets its index mapping from the
migration DDL in `kinotic-migration/src/main/resources/migrations/`, and mappings are strict — an
entity field missing from its CREATE TABLE fails the first save of that entity at runtime.
Whenever you change a persisted entity's fields, update its table in the same change, with a new
versioned migration (see above). For DDL syntax and column
types, see `website/content/01.apps/09.reference/02.migration-sql-grammar.md` or the
`kinotic-sql` module.

A `List<POJO>` field is an `OBJECT` column: Elasticsearch stores a list under an object mapping and
a query on one sub-field matches across it. `NESTED` is only for a query that must match two
sub-fields of the same element, and that query must exist in the change that introduces the
column; the grammar reference explains what each nested element costs.

## Deleting an application or a project deletes all of its data

Everything Kinotic keeps for an application or a project is deleted with it, always, whichever feature
wrote it, whichever module holds it and whichever license it needs: what the User Specific Experience
keeps for an application's users goes with the application just as its users and entity data do. Data
is never left behind because its feature is switched off or unlicensed, or because it is hard to reach
from the delete.

The jobs `OrganizationDeletionJobDefinitionFactory` creates (`organization-delete-<organizationId>`, `application-delete`, `project-delete`) are where it happens. A
change that stores something new for an application or a project (an index, a record, a blob, a secret)
adds its deletion in the same change: a task of the matching job, or a step of the worker that job hands
off to (`ProjectDeployOrchestrator` removes a project's deployment). It also adds that data to
`ApplicationDeleteTests`, with the assertion that it is gone. A repository the job has to reach lives
where `kinotic-management-api` can load it, in `kinotic-domain`'s `api/repositories`, or its
`api/ee/repositories` when the data is an Enterprise Feature's, never in the `internal` tree of a module
the job's server does not run.

Three things outlive a delete: the run of the delete job itself, which is the organization's record of
an application or project delete and the system's record of an organization delete; a project's GitHub repository, which is the organization's own; and the
system's customer insights about a deleted organization (`OrganizationActivity`, `OrganizationSignUp`,
`OrganizationActivitySnapshot`), which the organization delete keeps for Kinotic's own use under an id
that names nothing, after removing every field that identifies a person. Data kept for Kinotic holds no
personal data once its organization is deleted. A repository the system's Gitea
hosts for a project is deleted with it.

## Keep docs in sync with code

When a change alters something the docs describe — a wire contract, public API signature, REST route, auth mechanism, configuration option, or user-facing behavior — update the affected docs in the same change. `website/content/**` must always reflect the correct and current shape of the system; stale docs are a defect, not a follow-up. Before finishing, grep `website/content` for the symbols, routes, and field names you changed and reconcile every hit. If a change is genuinely too large to document in the same pass, say so explicitly rather than leaving the docs silently wrong.

## Docs follow features, never the other way round

`website/content/**` describes what the code does; it never decides what the code should do. A
request from the user drives a feature, and the docs are updated afterwards to match what was
built. Never treat a sentence in the docs as the specification of a behaviour the code lacks, and
never build, keep or refuse something because the docs say so. When a request contradicts the
docs, or the docs claim a behaviour the code does not have, say so and ask which way to go; do not
pick the docs' side on your own. The only authority a doc has is over the docs.

## Reconciler or Grind job

Kinotic OS has two frameworks for work nobody waits on, and both are needed. The reconciler
(`ReconcileMaster` and its workers) is a run loop that keeps the system's state stable. Grind runs
a procedure once and records the run. **The reconciler owns state, Grind owns attempts.**

- **Reconciler worker.** A `Reconcilable` record says what should be: a deployment, a VM node. Its
  worker makes one move per pass and is called again until the record matches its intent, so a
  failed pass is retried without anyone asking. Deletion is intent too, and the worker finalizes it.
  Its history is the change log (`kinotic_watch_event`).
- **Grind job.** One attempt at a procedure with steps and an outcome: an import, a scan, a
  retention sweep, a project deploy. The clock, a person or a new intent starts it, and a failed
  run stays failed, for someone to read, until one of them starts another. Its history is the run
  and its task records.

To choose, ask what makes the work due and what follows a failure. Due because a record differs
from its intent, and retried until it works: a worker. Due by the clock or because someone asked,
and a failure is an attempt a person inspects: a job.

Where the two meet, a worker that needs an attempt starts a job and returns, and a job may write
desired state and wait for the worker to answer it (the deploy job's "Ensure runtime workloads").
A job never loops to keep something true, and a pass never waits on a procedure.

Only background work that gains from a recorded run or from being restarted becomes a job. A
health check or any other node-local loop is not one, and neither is work the caller is better
served waiting on, which stays a request that answers when it is done.

Every job is self-contained. A job runs nested and parallel tasks, and a task with more work
returns it as a `Task` or a `JobDefinition`, which executes as a step of the same run. No job calls
`JobService` directly, or triggers a process that calls it (a workload, a completion callback, a
flag another service polls); `JobService` refuses a start made by a task. One run shows the whole
of its work.

## Avoid these code smells

These are the named smells from Martin Fowler and Kent Beck's catalog in *Refactoring: Improving the Design of Existing Code*, grouped by Mäntylä's taxonomy — decades of industry consensus on what makes code hard to change, not house style or one reviewer's taste. That is why they bind: each one is a pattern the field has repeatedly watched turn into maintenance cost. Check every diff against this list before presenting it. The bar for any new abstraction is YAGNI (Beck and Jeffries, Extreme Programming) and the Rule of Three (Don Roberts, in Refactoring): it must carry information or remove duplication **today** — not that it might someday.

**Split on mixed concerns, never on size.** Split a class when it mixes concerns that change for different reasons. A self-contained class that a reader can follow from top to bottom stays whole: its length (under about 600 lines is ordinary) and its number of collaborators are not reasons to split it, and one such file is better than several small classes a reader has to hop between. Refactor to a pattern as Joshua Kerievsky's *Refactoring to Patterns* describes: when a smell in today's code calls for it, only as far as removes the smell, and back out of a pattern that does not earn its place. Between two designs that both work, follow Joshua Bloch's *Effective Java*. When the case for a split is unclear, leave the class as it is.

**Dispensables — code that should not exist**

- **Speculative Generality.** No one-value enums, no parameters every call site passes the same constant to, no "seam for a future toggle," no interface with a single implementation created "just in case," no config nobody asked for. Build for the current requirement; introduce the discriminator or abstraction when the second concrete case exists to design against.
- **Dead Code.** No defensive branches every caller already makes impossible, no unused parameters or imports, no commented-out code, no "kept for later" methods without an owner's explicit say-so. A guard that is genuinely load-bearing against a corrupted state earns an inline comment saying so — otherwise delete it.
- **Lazy Element.** A class, method, or package that no longer pulls its weight after a refactor gets inlined or deleted, not left behind.
- **Duplicated Code.** Before writing new logic, find the existing seam and compose it (one logic path). Two near-identical blocks in sibling classes means the shared piece was never extracted — extract it to the nearest common layer, not to a new grab bag.
- **Comments as deodorant.** A comment explaining confusing code is a signal to fix the code. The Comments section above governs what comments are for.

**Bloaters — things that have grown past one responsibility**

- **Long Function.** A method that does several things at different levels of abstraction gets decomposed, each piece named for what it does.
- **Large Class / junk drawers.** The smell is a class that accumulates *unrelated* members and changes for many reasons; split it along the reasons it changes. Entities too: a class holding one kind of thing must not carry a name claiming generality it doesn't have. The name itself isn't the smell: a shared `Util`/`Constants`/`Helper` class is fine for cohesive, stateless, well-named static members — a single known home beats scattering them. Don't overcorrect either — a class or file created to hold a single static method is a Lazy Element; fold it into the nearest cohesive home instead of trading a grab bag for file sprawl.
- **Long Parameter List / flag arguments.** A boolean or mode parameter that forks a method's whole behavior is two methods. More than ~4 parameters is a sign some of them are a missing type.
- **Data Clumps.** Values that always travel together belong in one type, not loose parameter pairs repeated across signatures.
- **Primitive Obsession.** Covered by the enum rule in Java Conventions — applies equally to ids, keys, and wire codes used across boundaries.

**Couplers — classes that know too much about each other**

- **Middle Man / needless indirection.** No support class, wrapper, or dispatch layer with a single consumer — inline it until at least two real consumers exist; a test is never the second consumer. A flow's logic should be followable inside one class; if understanding it requires hopping between classes, the indirection is the smell. Same rule for constants: used in one class → declared in that class; shared catalogs only for genuine cross-class or cross-boundary contracts.
- **Feature Envy.** A method that mostly reads and combines another class's data belongs on that class. If a handler keeps reaching into an entity to make a decision the entity could make, move the decision.
- **Inappropriate Intimacy.** Don't reach through another class's internals (its repository, its private collaborators) — go through its interface. Crossing the `api`/`internal` boundary from another module is this smell by definition.
- **Message Chains.** `a.getB().getC().getD()` couples the caller to the whole path. Ask the nearest object for what you actually need.

**Change preventers — structure that makes edits expensive**

- **Shotgun Surgery.** When one logical change forces edits in many files (a wire code, a route, a field name), the knowledge is scattered — give it a single home first, then change it.
- **Divergent Change.** When one class keeps changing for unrelated reasons, it has multiple responsibilities — split along the reasons it changes.
- **Repeated Switches.** The same `switch`/`if-else` chain over the same discriminator in more than one place means polymorphism or a map is missing. One occurrence is fine; the second copy is the smell.

**Object-orientation abusers**

- **Alternative Classes with Different Interfaces.** Two classes doing the same job must share a shape: same method names, same parameter order.
- **Refused Bequest.** Don't extend a base class to use one method while ignoring or overriding-to-nothing the rest — compose instead.
- **Temporary Field.** A field only meaningful during one operation is a missing parameter or a missing small object, not state.
- **Data Class with leaked logic.** Entities/DTOs stay dumb (this codebase's convention), but the logic operating on them must then live in ONE service — not spread across every caller.

## Tests serve the code — they never shape it

The smells catalog binds with no testability exception: never extract, export, widen
visibility, or add a parameter/seam whose only consumer is a test. A test is never the
second consumer under the Rule of Three. Test through the interface a real caller uses
and assert on outputs the code already produces (the file written, the response returned,
the process killed); reach edge branches by controlling real inputs, not by opening
internals. Prefer one behavioral test with real infrastructure (processes, temp dirs,
containers) — gated to skip when the environment lacks it — over unit tests that each
cost a structural concession. Behavior unobservable through any public interface is a
production API gap: raise it, don't add a test-only door.

The same preference governs test level: an e2e/integration test against real
collaborators beats a unit test that must fake or mock significant functionality — the
faked collaborator is where the bugs live (wire dispatch, deserialization, persistence
hooks), and a slower test that exercises them is worth more than a fast one that assumes
them. The exception is logic with no external collaborators (parsing, guards, pure
transforms): there a unit test localizes failures earlier and more precisely than any
e2e test can, and needs no fakes to begin with.
