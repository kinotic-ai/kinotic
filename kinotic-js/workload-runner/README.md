# @kinotic-ai/workload-runner

Entrypoints for the workloads that deploy, publish and run a customer project on a node.
Baked into the `workload-runner` OCI image (see the `Dockerfile`), never published to npm.

## How a project runs on a node

Both workloads share one host directory — the project checkout — which the node creates
under its workload data directory:

```
sync workload (one-shot, per push)            runtime workload (long-lived)
──────────────────────────────────            ─────────────────────────────
bun src/sync.ts                               bun src/supervise.ts   (image default)
mounts <checkout> read-write                  mounts <checkout> read-only
fetch + checkout GIT_REF                      runs the project's microservice entry
bun install                                   polls .kinotic/reload for changes
find artifacts, hash bun.lock                 restarts the process when it changes
entity sync + publish
build the UIs
report artifacts to the server
write .kinotic/reload  ←──────────────────────┘
```

The sentinel is written **last**, only after the checkout, install, entity sync, UI builds
and artifact report all succeeded, so the supervisor never restarts the microservices into
a half-updated tree.
It is polled (`fs.watchFile`) rather than watched because the two workloads are separate
micro VMs sharing a host mount, and inotify events do not cross the VM boundary.

## Environment

`sync.ts` — one-shot, exits 0 on success:

| Variable | Meaning | Default |
|---|---|---|
| `GIT_CLONE_URL` | https URL of the repository | required |
| `GIT_REF` | commit sha or branch to deploy | required |
| `GIT_TOKEN` | token authorizing the fetch; omit for a public repository | — |
| `KINOTIC_WORKSPACE_DIR` | the shared checkout directory | `/workspace` |
| `KINOTIC_PROJECT_ID` | the project the checkout belongs to, named in the artifact report | required with credentials |
| `KINOTIC_WORKLOAD_ID` | this workload, named in the failure it reports | required for a failure report |
| `KINOTIC_UI_SERVER_URL` | the address a browser reaches the project's application on, handed to every UI build as `KINOTIC_HOST`, `KINOTIC_PORT` and `KINOTIC_USE_SSL` under each of the prefixes `VITE_` and `PUBLIC_` | — |
| `KINOTIC_SERVER_HOST/PORT/USE_SSL`, `KINOTIC_CLIENT_ID`, `KINOTIC_CLIENT_SECRET` | machine identity and management server the CLI and the artifact report connect with; both are skipped when no credentials are present | — |
| `KINOTIC_CLI_BIN` | overrides the kinotic CLI entry script (development/tests) | resolved from the image install |

Entity sync runs `kinotic sync --publish` over the checkout. The projects have no CI of
their own — this deploy run is their pipeline — so the CLI's generation step recompiles the
entity sources (a project that does not build never reaches the server) and pushes the fresh
definitions and migrations, authenticated by the machine identity in the environment.
`--publish` creates the backing index for each entity the deploy introduces, so a pushed
entity is usable for data operations without anyone publishing it by hand; entities already
published are left alone.

Artifact discovery (`src/artifacts.ts`) runs over the checkout before the entity sync: a
directory directly under `packages/microservices` holding a `package.json` is a microservice,
one directly under `packages/ui` whose `package.json` declares a `build` script is a UI, and
each is identified by the unscoped `name` in its `package.json`, which must be lowercase
letters, digits, and interior dashes. A missing or invalid name, or two packages of one kind
sharing a name, fails the run naming the package. The result is reported to the server
through `ProjectArtifactService.recordArtifacts`, authenticated as the sync machine, so
the deployment run can bind it once this workload exits. The report carries the synced
commit and the checkout's `dependencyHash` (`src/sbom.ts`): a SHA-256 of `bun.lock` and of the
version of the tree the SBOM reads from it, or null without a `bun.lock`, which the deployment
compares with the one the project's SBOM was read from.

Every UI artifact is then built in place with `bun run build`, handed its application's API
address as `KINOTIC_HOST`, `KINOTIC_PORT` and `KINOTIC_USE_SSL` under each of the prefixes
`VITE_` and `PUBLIC_`, so that Vite and Rsbuild each expose it to the
page with no configuration. A build that leaves no `dist/index.html`
fails the run naming the UI. `publish-ui.ts` later uploads `dist` as it is: files under `assets/` carry a content
hash in their name and are cached for a year, everything else is never cached, and every
blob is stamped with the commit so the deploy can delete what older publishes left.

The git token travels as an `http.extraheader` in the environment of the fetch alone
(`GIT_CONFIG_COUNT`, `GIT_CONFIG_KEY_0`, `GIT_CONFIG_VALUE_0`), never written to
`.git/config`, embedded in the remote URL or passed as an argument — the checkout is a shared
host directory and must not hold a credential, and a command that fails is logged with its
arguments. The install and the builds that follow the fetch run without `GIT_TOKEN`.

`publish-ui.ts` — one-shot, exits 0 on success. Runs after the sync on the same checkout,
mounted read-only, with no Kinotic credentials: it uploads every built UI into its site's
directory of the platform's sites account through a URL that carries a short-lived SAS for
that directory alone, the one destination its egress policy permits. Per UI the files under
`assets/` go up marked immutable, the rest uncached, then `version.json`, then `index.html`
last, so the index switch is the atomic publish; then the files other commits left in the
directory are deleted, except those under `_kinotic/`, the folder a site keeps for what Kinotic
stores beside the UI. A `dist` that ships files under `_kinotic/` fails the publish. The server never touches a site's files itself: it issues the URL and
runs this workload.

| Variable | Meaning | Default |
|---|---|---|
| `KINOTIC_UI_UPLOAD_URLS` | a JSON object of UI name to upload URL: the site's directory in the sites account, with a SAS for that directory as its query | required |
| `KINOTIC_UI_COMMIT` | the commit the UIs were built from | required |
| `KINOTIC_WORKSPACE_DIR` | the checkout | `/workspace` |

`remove-ui.ts` — one-shot, exits 0 on success. Deletes one site's directory, or one folder within
it such as a user's view, and everything under it, through the removal URL issued for it.

| Variable | Meaning | Default |
|---|---|---|
| `KINOTIC_UI_REMOVAL_URL` | the directory or folder in the sites account, with a SAS for that directory as its query | required |

`build-view.ts` — one-shot, exits 0 on success. Bundles the source of one version of a view the
assistant of the User Specific Experience wrote for a user, and stores the bundle as `view.js` in
that version's folder of the application's site, `_kinotic/views/<ownerId>/<viewId>/<version>/`,
through an upload URL for that folder alone. The source is one TypeScript ES module that exports
`mount` and imports nothing. A source that does
not build fails the run with one log line per message.

| Variable | Meaning | Default |
|---|---|---|
| `KINOTIC_VIEW_SOURCE` | the source of the view's version | required |
| `KINOTIC_VIEW_UPLOAD_URL` | the version's folder in the sites account, with a SAS for that folder as its query | required |

`generate-sbom.ts` — one-shot, exits 0 on success. Runs at the end of a deployment that has
no SBOM for the dependencies its sync reported, on the same checkout mounted read-only. It reads
the project's dependency tree from `bun.lock` (`src/sbom.ts`), so a project needs nothing of its
own:

- every package the lockfile installs, once, as a package URL (`pkg:npm/%40isaacs/cliui@8.0.2`);
  the project's own workspace packages are the project and are not listed;
- which of them the project's `package.json` files declare (direct), and which only
  development or optional dependencies reach;
- which package depends on which, resolved the way bun loads it: a package at lockfile key
  `a/b` loads its dependency `d` from the first of `a/b/d`, `a/d` and `d` the lockfile holds.

A `bun.lock` of another `lockfileVersion` than 1 fails the run. The run records the tree with
the checkout's `dependencyHash` through `ProjectArtifactService.recordSbom`, authenticated as the
project's sync machine; a tree too large for one message to the server fails the run before it
connects.

| Variable | Meaning | Default |
|---|---|---|
| `KINOTIC_PROJECT_ID` | the project the checkout belongs to | required |
| `KINOTIC_WORKLOAD_ID` | this workload, named in the failure it reports | required for a failure report |
| `KINOTIC_WORKSPACE_DIR` | the checkout | `/workspace` |
| `KINOTIC_SERVER_HOST/PORT/USE_SSL`, `KINOTIC_CLIENT_ID`, `KINOTIC_CLIENT_SECRET` | the management server and the sync machine identity the SBOM is recorded as | required |

When `sync.ts` or `generate-sbom.ts` fails, it reports why before it exits, through
`ProjectArtifactService.recordWorkloadFailure` as the sync machine: the error, and for a step
that ran a command the last 40 lines that command printed, without terminal styling, at most
4,000 characters. The values of `GIT_TOKEN`, `KINOTIC_CLIENT_SECRET` and `KINOTIC_TOKEN` are
replaced with `***`. The deployment's `failureMessage` carries the reason. Without credentials
or `KINOTIC_WORKLOAD_ID` nothing is reported, and a report that fails is logged; the run exits
with code 1 either way.

`supervise.ts` — long-lived:

| Variable | Meaning | Default |
|---|---|---|
| `KINOTIC_APP_DIR` | the read-only checkout mount | `/app` |
| `KINOTIC_APP_ENTRY` | entry file relative to the checkout | `packages/microservices/main/src/main.ts` |
| `KINOTIC_RELOAD_POLL_MS` | sentinel poll interval | `1000` |
| `KINOTIC_STATUS_FILE` | file the state of the process is reported in | set by the node; unset: nothing is reported |
| `KINOTIC_ORGANIZATION_ID`, `KINOTIC_APPLICATION_ID` | the application the microservice belongs to, passed through to it and read with `deployedApplication()` from `@kinotic-ai/app-api` | set by the deployment |

A microservice process that dies is respawned with the backoff Kubernetes gives a pod's container, for as
long as the VM runs: at once after the first crash, then after 10s doubled by each crash in a row, up to 5
minutes. A sentinel change restarts it immediately. A run that stays up 10 minutes starts the backoff and
the count of crashes over.

The supervisor reports what the process does and decides nothing from it. It writes each change to
`KINOTIC_STATUS_FILE`, as JSON, for the node to pass on to the system server, which reports a
microservice that keeps crashing as crash looping:

| Field | Meaning |
|---|---|
| `commitSha` | the commit the process was started from, read from the sentinel |
| `up` | whether the process has stayed up since it was started, for 3s, or for 30s after a crash |
| `lastEnd` | how the process last ended: its `type`, its `exitCode`, 128 plus the signal number for a signal, and as `message` the last error it printed, without the credentials the VM holds |
| `crashCount` | how many times in a row the process has ended without staying up for 10 minutes; a new commit starts it over |

`lastEnd.type` is what the supervisor makes of the exit and of the end of the output: `NOT_LOADED` when bun
could not load the entry file or a module, `OUT_OF_MEMORY` when the kernel killed the process for want of
memory or it said so itself, `KILLED` for any other signal, and `EXITED` for the rest.

The process runs with `src/instrumentation.ts` preloaded (`bun --preload`), which starts the
OpenTelemetry Node SDK when `OTEL_EXPORTER_OTLP_ENDPOINT` is set — the node sets it, with the
rest of the standard `OTEL_*` variables, for a workload that elected telemetry — so the spans
the Kinotic runtime records through `@opentelemetry/api` are exported to the node. The SDK
registers against the global API, which the project's own copy of `@opentelemetry/api` resolves
as long as it is the same major and its minor version is no newer than the one installed here
(patch versions play no part); a project whose copy is of a newer minor or another major records
nothing, which the preload reports on stderr naming both versions. Pending spans are
flushed when the process receives `SIGTERM`; a project that installs its own `SIGTERM` handler
owns the exit after that flush. Without the endpoint variable the process runs uninstrumented.

## Secrets

A node that keeps secrets out of the environment (`CLOUD_HYPERVISOR`) gives a workload its
secrets, such as `GIT_TOKEN` and `KINOTIC_CLIENT_SECRET`, in a file held in the node's memory. Every
entrypoint loads that file into its own environment as it starts and deletes it, before it runs
anything of the project's, so the project's install and build scripts find no file to read. A node
that names no file (`BOXLITE`) has passed the secrets as environment variables already.

| Variable | Meaning | Default |
|---|---|---|
| `KINOTIC_SECRETS_FILE` | a JSON object of variable name to value, loaded and then deleted | unset: the secrets are in the environment |

## Logs

Both entrypoints write everything — their own messages and the output of the processes they
run — to stdout and stderr. A node whose VM runtime captures no stdout (`BOXLITE`) mounts a
log directory into the guest and names it in the environment; the runner then also writes
into a size-rotated file there, which is what that node ships.

| Variable | Meaning | Default |
|---|---|---|
| `KINOTIC_LOG_DIR` | directory to write `workload.log` into | unset: stdout only |
| `KINOTIC_LOG_MAX_SIZE_MB` | size at which `workload.log` rotates | required with the directory |
| `KINOTIC_LOG_MAX_FILES` | rotated files (`workload.log.1` …) kept beside it | required with the directory |
