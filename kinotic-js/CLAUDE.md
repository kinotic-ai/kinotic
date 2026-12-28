# kinotic-js

## Bumping the published packages

The `@kinotic-ai/*` packages are published from `workspace/` and consumed by projects that
pin them from the registry. A bump is done so that every consumer resolves exactly one
version of each `@kinotic-ai` package: `management-api` and `system-api` augment `core`'s
`Kinotic` singleton, so two versions of them in one dependency graph give the consumer
different `Kinotic.*` service types.

### The graph

Each published package depends on the ones before it:

```
idl → core → persistence → management-api → system-api → vm-manager
           ↘ app-api ──────↗              ↘ kinotic-cli (pins app-api, core, idl, management-api, persistence, spawn)
```

`app-api` is what an application's project is built against: it depends on `core` alone, so a
project that uses it needs no `management-api`. `management-api` depends on it for the chat
models and the conversation interface of the User Specific Experience, so a bump of `app-api`
bumps `management-api` and everything downstream of it.
Its versions start at `5.0.0-beta.3`: `5.0.0-beta.1` and `5.0.0-beta.2` on the registry are a
package of the same name with other contents, which peer-depends on `management-api`, and the
registry's `latest` tag still names `5.0.0-beta.1`.

Inside `workspace/`, `bun pm pack` writes each `workspace:` dependency as the version
`bun.lock` records (see `workspace/CLAUDE.md`), and a package is published only when its own
`version` is not on the registry yet. So bumping one package means bumping the `version` of
**every published package downstream of it**, in the same change. An unbumped dependent
stays on the registry with its old pins, and any consumer installing both gets two
versions. `persistence` depends on `idl` and `core` but not on `management-api`, so it is
easy to miss.

### The consumers that pin them

Update every pin to the new versions in the change that follows the publish (see below):

| Consumer | Where the pins live | Lockfile |
|---|---|---|
| `kinotic-cli` | `kinotic-cli/package.json`, exact versions (it is published too: bump its `version`) | `kinotic-cli/pnpm-lock.yaml` |
| Portal and system console | the `catalog:` in `../kinotic-frontend/pnpm-workspace.yaml` | `../kinotic-frontend/pnpm-lock.yaml` |
| e2e tests | `e2e-tests/package.json`, including the `kinotic-cli` devDependency | `e2e-tests/pnpm-lock.yaml` |
| Workload runner | `workload-runner/package.json`, including `kinotic-cli` | `workload-runner/bun.lock`, installed `--frozen-lockfile` by its Dockerfile |
| vm-manager's test fixture | `workspace/packages/vm-manager/test/fixtures/echo-project/package.json` (`app-api` and `core`) | none |

A consumer that pins `kinotic-cli` gets the CLI's exact pins as well, so a CLI left behind
brings its own `management-api` and `core` into that graph. `load-generator` is out of
date, pins old majors, and is left out of bumps.

Find every pin before and after the edit:

```bash
git grep -nE '@kinotic-ai/[a-z-]+.{0,6}[0-9]+\.[0-9]+\.[0-9]+' -- ':/*package.json' ':/*pnpm-workspace.yaml' ':(top,exclude)kinotic-js/load-generator'
```

A new first-party package a pnpm consumer starts depending on goes into that consumer's
`minimumReleaseAgeExclude` in its `pnpm-workspace.yaml`, or a version published within the
last day is refused.

### Publishing and lockfiles

Packages are published only by the **Publish npm packages** workflow
(`.github/workflows/npm-publish.yml`), run on `develop` with one of `kinotic-js` (every `workspace/`
package, packed by `bun run pack:release`), `frontend-common` or `kinotic-cli`; its `npm-release`
environment allows only `develop` and `integration/rebac`. It skips each version already on the registry and
summarizes what it packed: each tarball's SHA-256, and the files and dependencies added or removed since the
version its dist-tag names. Its publish job waits for approval in the environment, checks the
tarballs are the ones summarized and that none runs an install script, then publishes them through
npm trusted publishing, which needs no token, and refuses to publish without a provenance
attestation.

Every push to `integration/rebac` runs it too, for the stage stack: it publishes all the packages, the CLI
included, as `0.0.0-stage.N` under the `stage` tag, N being the number of commits in the history, and
then builds the images that hold them. `scripts/stamp-stage-version.sh` writes that version in the
workflow's checkouts, so the branch's own `package.json` versions stay as they are and
a push needs no bump. Never publish a `5.0.0-stage.N`: `stage` sorts after `beta`, so the `^5.0.0-beta.N`
ranges projects hold would take it. Bring `integration/rebac` up to date by merging into it, never by resetting or
rebasing it: a shorter history gives a version npm already holds, whose packages are then skipped.

So a bump lands in steps, each a pull request merged into `develop` before the next:

1. **The bump.** Bump the `version` of every changed package and of every published package
   downstream of it, and change nothing that pins them, since no lockfile can resolve the new
   versions yet. Once merged, run the workflow with `kinotic-js`, which publishes the
   workspace's packages in one go, in the order of the graph: `idl`, `core`, `app-api`,
   `persistence`, `management-api`, `system-api`, `vm-manager`.
2. **The consumers.** Update the pins in the table and refresh each lockfile, now that its
   packages are on the registry: CI and the workload runner's image install with frozen
   lockfiles, so a pin the lockfile does not resolve fails the build, and a push to `develop`
   that touches `workload-runner/` rebuilds its image. Bump `kinotic-cli`'s own `version` here
   too. Once merged, run the workflow with `kinotic-cli`, and with `frontend-common` when it
   changed. A consumer that pins `kinotic-cli` (the e2e tests, the workload runner) then takes the
   new CLI in a pull request of its own. Each pnpm consumer pins pnpm with `packageManager` in its
   `package.json`; `pnpm` run by hand switches to that version and the Gradle builds read it, so
   refresh with plain `pnpm install` in the consumer's directory and CI's frozen install reads what
   it wrote.
3. Check, from `kinotic-js/`, that each lockfile holds one version of every `@kinotic-ai` package:

   ```bash
   for f in kinotic-cli/pnpm-lock.yaml e2e-tests/pnpm-lock.yaml workload-runner/bun.lock ../kinotic-frontend/pnpm-lock.yaml; do
     echo "== $f"; grep -oE '@kinotic-ai/[a-z-]+@[0-9]+\.[0-9]+\.[0-9]+(-[a-z]+\.[0-9]+)?' "$f" | sort -u
   done
   ```

   A package listed twice is a duplicate, or an entry the refresh left behind: an importer
   can keep `version: 5.0.0-beta.5` under `specifier: ^5.0.0-beta.6`, which
   `pnpm install --frozen-lockfile` then refuses ("The importer resolution is broken").
   Run the frozen install of each lockfile before pushing, as CI and the workload runner's
   Dockerfile will (`bun install --production --frozen-lockfile` for the runner).

A lockfile refreshed with a different pnpm release than the one that wrote it can rewrite
the peer suffixes of unrelated entries (`(supports-color@8.1.1)`), turning a version bump
into a diff of the whole file. Keep a bump's lockfile diff to the `@kinotic-ai` entries.
