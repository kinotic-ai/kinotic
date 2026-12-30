---
name: deploying
description: >
  How a Kinotic project runs: pushing to the default branch builds and deploys it, the
  deployment job's six steps, checking deployment status and the deployed commit with
  the Project Service Find Deployment MCP tool and the per-microservice and per-UI
  deployment tools, diagnosing a FAILED deployment, inspecting project vulnerability alerts,
  the machine identities the deployment
  provisions, and what can and cannot be run locally.
  Use when deploying, running, restarting, or releasing a Kinotic app, checking whether
  a service is live, or working out why a push did not take effect.
---

# Running and Deploying a Kinotic Project

**Before anything else**, once per session, check for a newer version of this plugin and offer the user the update, as `references/plugin-version.md` in the `create-app` skill says. When the project you are working in was last brought up to an older plugin version, offer the user the upgrades it is missing, as that file says. Whenever you change a Kinotic project's files, stamp the plugin version into its `.config/agent-plugin.json` as that file says. Before the first change to an existing project, bring its packages up to date when that was not done in the last week, as `references/package-updates.md` in the `create-app` skill says.

Pushing to the project repository's **default branch** is the deployment. There is no CI
to configure, no pipeline file, and nothing to run from a developer machine.
Docs: <https://kinotic.ai/apps/deployment/push-to-deploy>.

Only default-branch pushes deploy. Pushes to other branches, branch deletions, and tag
operations are ignored. Creating a project deploys nothing: a new project waits for its
first push.

## Pushing

Push with a token Kinotic issues, on GitHub and a local Kinotic's Git server alike — never
with `gh` or the user's own GitHub credentials, which cannot reach a local Kinotic's
repositories. Before every push, call the tool titled
`Project Repo Credential Service Issue Write Token` with `{"projectId": "<project id>"}`; a
token is good for an hour, so never reuse one from an earlier push or the clone. Present it
as the password of the user `x-access-token`, through a credential helper scoped to the one
command:

```bash
git -c credential.helper= \
  -c 'credential.helper=!f() { echo username=x-access-token; echo "password=<token>"; }; f' \
  push origin <defaultBranch>
```

The empty `credential.helper=` comes first so no stored helper (the macOS keychain, a
credential manager) saves the token. Never put the token in the remote URL, a file or git
config, and never echo it back to the user. Commits are authored by the user's own
`git config user.name` and `user.email`.

## What the platform actually runs

| Artifact | Status |
|---|---|
| Entities and their generated repositories | Synchronized and published on every push |
| Every directory under `packages/microservices` with a `package.json` | Gets its own long-lived runtime workload |
| Every directory under `packages/ui` whose `package.json` declares a `build` script | Built with `bun run build` and published to its own site |
| A `packages/ui` package with no `build` script | Treated as a library — never published |
| Batch/scheduled jobs | Not implemented |

**Artifacts are discovered by where they sit and what their `package.json` says**, so
adding one is adding a package — there is no registry to update:

- A microservice is a directory directly under `packages/microservices` holding a
  `package.json`. Its entry is that file's `main`, or `src/main.ts` when it declares none.
  Each gets its own workload, so a second microservice really does run. The scaffold ships
  none; the `services` skill says when and how to add one. On Kinotic Cloud's beta an
  application can deploy only one microservice across all of its projects: a commit that
  would give it a second fails its deployment with a `failureMessage` about the beta cloud,
  before any new VM is started or UI published. The sync has already run by then, so its
  entity changes and migrations are applied and a running microservice of this project
  restarts onto the commit; those of the application's other projects keep running as they
  were. Explain it as the `create-app` skill's **Beta limits** section says: a limit of the free
  beta plan, not a broken build.
- A UI is a directory directly under `packages/ui` whose `package.json` declares a `build`
  script. It must honor the UI build contract (`frontend` skill) or it publishes assets
  nothing can load.
- An artifact's identity is the **unscoped part of its `package.json` name** (`@acme/orders`
  is `orders`), which must be lowercase letters, digits, and interior dashes, and unique
  among artifacts of its kind. The directory name never matters. A missing or invalid name,
  or two artifacts of one kind sharing a name, fails the deployment naming the package.
- A UI's name must not contain `--`, and `<applicationId>--<uiName>` must fit in 37
  characters, since it leads the site's hostname. A UI name belongs to one project of the
  application: a second project publishing a UI of the same name fails its deployment until
  the first project's UI deployment is removed in the console.

## The deployment job

Each qualifying push runs one tracked job, `Deploy project <id> at commit <sha>`, with six
steps:

1. **Resolve deployment target** — the first deployment picks a node with capacity and
   creates the project's checkout directory on it; later deployments reuse the same node
   and directory.
2. **Sync project source** — a short-lived sandboxed build VM fetches the pushed commit into
   the checkout (incremental, so installs stay warm), runs `bun install`, finds the
   artifacts, then runs `kinotic sync`, which regenerates from the entity sources, pushes
   the entity definitions and named queries, publishes every entity it introduces (which
   creates the backing storage), and applies pending migrations from `./migrations`. Then
   it builds every UI with `bun run build` and the three build variables; a build that
   writes no `dist/index.html` fails the step naming the UI. **This step is the build
   gate**: it fails when generation fails, when the server rejects an entity definition, a
   named query or a migration, when a package is not named validly, when `allowedHosts` holds an entry that is not a
   public destination or more than 32 entries, or when a UI build
   fails. Only after it fully succeeds does it write the reload sentinel; the shared
   checkout and entity synchronization are not rolled back on failure. The VM is destroyed when its run ends,
   whatever the outcome; its log stays readable from the job run.
3. **Resolve artifacts** — binds the artifacts the build VM reported into the run; the
   step's row on the job run page lists each microservice with its entry module and each UI.
   Each microservice carries the project's `allowedHosts` from `.config/kinotic.config.ts`,
   the destinations on the internet its VM may reach (`services` skill, **Calling the
   internet from a microservice**).
4. **Ensure runtime workloads** — every microservice of the commit ends with a VM serving
   it, one per microservice, with a machine identity of its own: a new microservice gets a
   VM on its first appearance, and a running one is kept, its supervisor restarting the
   process onto the new commit. A VM whose entry module the commit moved, whose
   `allowedHosts` (`services` skill) the commit changed, or whose run has ended, is
   replaced by a fresh one; the old VM is stopped first. A microservice that does not
   come up is recorded with the reason, the others still deploy, and the step fails naming it.
5. **Publish UIs** — uploads every UI the build VM built to its site through a short-lived
   publish VM that holds one upload URL per site and no Kinotic credentials. A UI's first
   publish mints its site's hostname; later publishes switch the site to the new commit.
6. **Generate SBOM** — when the dependencies installed from `bun.lock` changed since the
   last SBOM, a short-lived SBOM VM reads the dependency tree and records it; otherwise no
   VM runs. A checkout without a `bun.lock` fails this step, and so the deployment, although
   the microservices and UIs already serve the new commit.

Consequences worth stating to a user:

- A failed sync does not write the reload sentinel or run the later deployment tasks.
  It is not a rollback: entity definitions and migrations may already have applied, and
  existing runtimes share the checkout the sync modified. A process that restarts can
  therefore load changed code even without a new sentinel.
- Deployments serialize per project, **latest-wins**: pushes arriving during a deployment
  collapse to the newest commit; intermediate commits are skipped, not queued.
- Redelivering the same push is harmless — syncing a commit twice converges.
- The runtime restarts your services as whole processes. There is no hot reload of a
  single class. A process that exits is started again: inside the VM at once the first time,
  then after ten seconds doubled by each end in a row up to five minutes, and when the VM's run itself ends, its node starts the VM again after a
  wait that doubles with each failure in a row, from ten seconds to five minutes (`restartAt`
  on the microservice's deployment says when, and `failureMessage` why it ended). A run that
  stays up ten minutes starts the count again. A microservice whose process ended is
  `RESTARTING`, and `CRASH_LOOPING` from the third time in a row; it is started again for as long
  as it takes, and a push or a restart starts it at once. `failureMessage` carries the last error it printed: read it, and the
  log when that is not enough, then push a fix.
- **A microservice that disappears from a commit is removed by that commit's deployment**: its
  VM is stopped and its machine identity, deployment and logs are deleted. A commit that brings
  it back deploys it as a new one. A UI that disappears is marked **orphaned** instead: its site
  keeps serving, a commit that brings it back adopts the site, and removing it for real is a
  console action.
- **The build gate does not type-check microservice code.** The sync step generates from the
  entity sources and builds the UIs; a microservice is executed by Bun without type-checking.
  A type error may still run. Inspect the microservice deployment for runtime failures;
  they are not a substitute for `bun run type-check` locally before pushing.

## Checking a deployment

Call the MCP tool titled `Project Service Find Deployment` with
`{"projectId": "<project id>"}` (Kinotic OS tool names are opaque hashes — pick the tool
whose description starts with that title). It returns `null` when the project has never
deployed. The record keeps what the deployment should be beside what it is, under `state`:

```json
{
  "id": "inventory-app-main",
  "nodeId": "node-1",
  "artifacts": { "commitSha": "9f2c1ab…", "microservices": [{ "name": "main", "dir": "packages/microservices/main", "entry": "src/main.ts", "allowedHosts": ["api.stripe.com"] }], "uis": [{ "name": "admin", "dir": "packages/ui/admin" }], "dependencyHash": "…" },
  "sbomGenerated": true,
  "syncWorkloadId": "wl-…",
  "syncMachineIdentityId": "…",
  "lastJobRunId": "…",
  "failureMessage": null,
  "state": {
    "desired": { "phase": "RUNNING", "commitSha": "9f2c1ab…" },
    "observed": { "phase": "RUNNING", "commitSha": "9f2c1ab…" },
    "generation": 3, "observedGeneration": 3, "reconciled": true,
    "conditions": []
  }
}
```

`state.desired` is what the last default-branch push asked for, always the phase `RUNNING`
with the pushed commit. `state.observed` is what the deployment is:

| `state.observed.phase` | Meaning | What to tell the user |
|---|---|---|
| `DEPLOYING` | A job is running for the latest qualifying push; `observed.commitSha` retains the previous successful deployment | Wait and re-check; the job page shows live steps |
| `RUNNING` | Every step passed; `observed.commitSha` is live | Compare `observed.commitSha` to the pushed commit |
| `FAILED` | The last deployment failed | Read `failureMessage` and the individual microservice/UI records; the project's retained `observed.commitSha` does not establish what is serving after a partial deployment. A `failureMessage` about the Kinotic beta cloud is a free beta limit, not a broken build: explain it as the `create-app` skill's **Beta limits** section says. `NO_ROOM` or `NODE_LOST` in `state.conditions` is not a broken build either: the node had no room, or it restarted or stopped answering during the build, and Kinotic deploys the commit again by itself once a node takes it, so wait and do not push again |

The deployment completed successfully when `state.observed.phase` is `RUNNING` and
`state.observed.commitSha` is the pushed commit. Poll rather than assume: after pushing,
`findDeployment` moves `DEPLOYING` → `RUNNING`/`FAILED`. A `state.desired.commitSha` that
still names the previous commit means the push was not received — check that it landed on
the default branch.

Do not poll forever for a superseded commit. Once the desired state or deployment history
confirms the target push was received, a later generation targeting another commit can
supersede it; latest-wins may skip it entirely. Report the superseding commit instead of
waiting for the skipped SHA. A different SHA on the first read alone proves neither order
nor supersession: check deployment history to distinguish an unreceived push from a newer
one. Bound the wait and report an inconclusive timeout if neither can be established.

Each microservice and each UI has a deployment record of its own, in the same `state` shape:

- `Microservice Deployment Service Find All For Project` (`{"projectId": "<id>"}`) lists the
  project's microservices with `workloadId`, `machineIdentityId`, `entryPoint`,
  `allowedHosts` (the hosts its running VM was started with), `failureMessage` and
  `restartAt`. `state.observed.phase` is `STARTING`, `DEPLOYED` (the microservice is up at
  `observed.commitSha`), `RESTARTING` (it ended or could not be started, and is started again),
  `CRASH_LOOPING` (its process keeps ending, and is still started again),
  `WAITING_FOR_ROOM` (it is started once its node has room; after three minutes the whole project is
  moved to another node that has room for it, if there is one, so wait and do not push again) or `FAILED` (nothing starts it again
  until a push or a restart); `failureMessage` says why it is not up.
  `state.conditions` carries
  `NODE_UNREACHABLE` while the platform cannot reach the node.
  `Microservice Deployment Service Restart` (`{"deploymentId": "<the record's id>"}`) runs a microservice in a
  fresh VM from the current deployment.
- `Ui Deployment Service Find All For Project` (`{"projectId": "<id>"}`) lists the project's UIs with the site's
  `url`, the phase `PROVISIONING` (the site does not yet serve the published commit;
  `observation` says what it answered), `READY` or `ORPHANED`.
- `Project Service Find Deployment History`
  (`{"projectId": "<id>", "pageable": {"pageNumber": 0, "pageSize": 20}}`) lists what
  happened to the deployment and the records it made, newest first, and
  `Microservice Deployment Service Find History` / `Ui Deployment Service Find History`
  (`{"deploymentId": "<the record's id>", "pageable": {"pageNumber": 0, "pageSize": 20}}`) the same for one record — how a deployment got to
  where it is.

## When a deployment fails

Work out the cause yourself before asking the user anything: every message, step and log
the portal's Deployment and Jobs pages show is reachable through MCP.

A sync fails when `.config/kinotic.config.ts` names an `organizationId`, `applicationId` or
`projectId` other than the project's. Before anything else on a failed sync, compare the
three with what `Project Service Find By Id` (`{"id": "<project id>"}`) returns for the project
being deployed, set any
that differ to the project's, and push again.

1. **Read the message.** `Project Service Find Deployment` (`{"projectId": "<id>"}`) gives `failureMessage`. It names
   the step and the VM that failed, for example `Sync workload wl-… ended STOPPED with exit
   code 1`, followed by the reason when the build VM reported one. A beta limit or an
   artifact the server refused is named in the message itself.
2. **Find the step that failed.** `Job Monitoring Service Find Tasks` with
   `{"jobRunId": "<lastJobRunId>", "pageable": {"pageNumber": 0, "pageSize": 20}}` lists the run's steps (`TaskRecord`s) with
   their `status` and `error`. A step that ran a VM (sync, UI publish, SBOM) names it in
   `view.data.workloadId`.
3. **Read that VM's log.** `Log Service Find Workload Log` with
   `{"workloadId": "<id>", "limit": 200}` returns plain lines, oldest first:
   each has `timestamp`, `stream` (`STDOUT`, `STDERR` or null) and `text`. The first page holds
   the end of the run, where the error usually is. To read further back, pass the page's
   `before` until it comes back null. The sync VM's `syncWorkloadId` on the deployment record
   is the same id as the sync step's.
4. **A microservice that fails at runtime.** `Microservice Deployment Service Find All For
   Project` (`{"projectId": "<id>"}`) gives each microservice's `failureMessage` and `workloadId`; read that workload's
   log. The VMs it ran before are the entries of `Microservice Deployment Service Find
   History` (arguments above) whose `type` is `WORKLOAD`, and each entry's `id` is that workload's id.
5. **An earlier run.** `Job Monitoring Service Find Job Runs` with
   `{"filter": {"projectId": "<id>"}, "pageable": {"pageNumber": 0, "pageSize": 20}}` lists the project's runs, each with its
   `status` and `error`, and `Job Monitoring Service Find Job Run` with
   `{"jobRunId": "<id>"}` reads one.

A build VM is destroyed when its run ends, but its log stays readable for 7 days. After that
the run keeps its message and steps, and `Log Service Find Workload Log` fails for its VM.

The most common cause is the build gate: generation failed, the server rejected an entity
change, or a UI build failed. Once the log shows the error, reproduce it locally:
`bun install && bun run generate` runs the same generation the sync step does, and
`bun run type-check` catches what the sync step does not. Then fix it and push again. When the
cause was outside the commit, such as a service that was down, `Project Service Redeploy`
(`{"projectId": "<id>"}`) deploys the last pushed commit again; never push an empty commit for
that. For a
`RUNNING` project whose service does not answer, check
`Microservice Deployment Service Find All For Project` first. A missing runtime failure still
leaves connection, authentication and service addressing to check.

Never try to "fix" a deployment by deleting and recreating the project — that deletes
the project's entity data, which cannot be recovered, along with its machine identities,
deployment records, microservice VMs and UI sites.

## SBOM and vulnerability alerts

The SBOM inventories the versions and dependency relationships in `bun.lock`; it is not
an inventory of a built UI bundle or a container image. The deployment generates it after
runtime deployment and UI publication, reusing it when the dependency fingerprint is
unchanged. Recording an SBOM checks it against the stored npm OSV advisories, including
malicious-package advisories. OSV imports update alerts hourly; a daily scan reconciles
all stored project SBOMs.

Call `Alert Service Find Vulnerabilities Most Severe First` with `{"projectId": "<id>"}` to
inspect findings. Each alert carries its advisory, severity, affected package versions,
known fixes and acknowledgement state. A dependency change keeps the earlier SBOM's alerts
until the replacement SBOM is recorded; `sbomGenerated: false` means they may describe
older dependencies.

These alerts are informational: findings do not reject deployment, and a scan error is
logged without failing SBOM recording. `RUNNING`, `sbomGenerated: true`, or an empty alert
list is not a security approval or proof that a scan completed successfully. Report the
findings when the task calls for a security review. QA/production promotion gates are not
implemented by this deployment path. `Alert Service Acknowledge` (`{"alertId": "<id>"}`) marks an alert as seen, not fixed, and is
used only when the user asks to acknowledge it. The tool contracts are in create-app's
`references/mcp-tools.md`.

## Machine identities

The deployment provisions the project one machine identity for the build VM (type
`PROJECT_SYNC`, shared by the SBOM VM) and one per microservice (type `APP_RUNTIME`), listed
on the Deployment page. All are **organization scope**, because publishing services into
the application's zone and synchronizing entity definitions are things the organization
does on its own behalf — an application-scope identity cannot do either. The UI publish VM
carries no identity at all.

Kinotic stores only a hash of a machine's secret, so a secret is disclosed exactly once:

- The **sync** identity gets a freshly issued secret on every deployment; the previous one
  stops working at that moment. The SBOM VM that runs after the build VM gets a newer one
  again.
- A **microservice** VM's secret is issued once with the VM and lives for that VM's life,
  since later deployments restart the process inside the running VM.

Do not rotate a project's runtime machine secret to borrow it for local work — the
running deployment is using it, and rotating cuts it off at its next reconnect. Deleting
a project machine is recoverable: the next deployment provisions a replacement.

## Running locally

What is possible locally follows directly from connection scope (see the `services`
skill for the full table):

- **Calling services and using entity repositories** — works. Create a machine identity
  on the portal's **Application → Machines** page (application scope), and run with
  `KINOTIC_CLIENT_ID` / `KINOTIC_CLIENT_SECRET` set, or connect as an application user
  with `BasicCredentialsResolver(email, password, organizationId, applicationId)`. This
  is how a one-off script talks to the deployed application.
- **Hosting a `@Publish` service** — needs organization scope, which the Machines page
  does not mint (it provisions application-scope machines). Push to run your services.

So the working loop is: edit → `bun run generate` (when entities changed) → export from
`packages/domain/index.ts` → `bun run type-check` → commit → push (see **Pushing**) →
`findDeployment` until `state.observed` is `RUNNING` at the pushed commit. Verify behavior by
calling the deployed service through a proxy from a local script, or on the published UI
(`frontend` skill, **Verifying a UI**), not by running it locally.

A local Kinotic (`kinotic local up`) runs the whole of Kinotic OS on the user's machine,
deployments included, and a project works against it as against Kinotic Cloud, through its
`kinotic-local` MCP server: push, then `findDeployment` until `RUNNING`. With more than one
Kinotic OS server connected, every call goes to the server that holds the project.
