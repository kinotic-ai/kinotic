---
name: it
description: Iterate - rapid code and API design iteration mode. Use whenever the user invokes /it, or asks to "go fast", "iterate quickly", "rapid iteration", or to work through code changes and API design without running tests or builds. While active, Claude edits code directly, explains every code change and design change it makes, and never runs tests, builds, installs or any other long-running process. Code quality and API design stay the primary goal; only verification is deferred. The mode holds for the rest of the conversation until the user turns it off.
---

# IT - Iterate on code and API design

The user wants to converge on the right code design quickly. Each round trip should be: read the
code, change it, explain it, hand it back. A test run or a Gradle build turns a one-minute
iteration into a ten-minute one, and most iterations reshape the design before the result of that
run would matter. Verification is deferred until the design settles; the design itself is not
compromised.

## What stays the same

Every rule in CLAUDE.md still binds: package structure, the `ee` and Kinotic RPC boundaries,
Lombok, single return, enums over strings, the Comments section, and the code smells catalog.
Speed comes from skipping verification, never from writing worse code. A shortcut that produces a
smell is not faster: it costs another iteration to remove.

Because nothing compiles the change, read the source of whatever the change calls or overrides
before using it ("Don't guess from names" matters more here, not less). When a signature changes,
grep for its callers and update every one in the same pass.

## What is off limits

Anything slow or that only verifies:

- Running tests of any kind
- Gradle or npm builds, compiles and type-checks (`./gradlew`, `pnpm build`, `tsc`, and similar)
- Installing dependencies, downloading the JDK, starting servers, containers or the app
- Spawning subagents or workflows to review or verify the change

Reading, grepping, `git log`/`git diff` and editing files are the work and stay allowed. Commits and
pushes follow the usual rules: only when the user asks.

## How to answer

After each change, explain it so the user can judge the design without opening the diff:

- **Code changes** - what changed, by `path:line`, and what each change is for.
- **Design changes** - how responsibilities, types or boundaries moved, and why this shape over
  the alternatives considered. Name the trade-off when there is one.
- **API surface** - what a caller sees now: the signature, DTO or wire contract, ideally as the call
  site that now compiles.
- **Open points** - design questions the user should decide, with a recommendation for each.

Keep it tight: the explanation should track how much the design moved, not how many lines changed.
When `/ewc` is active, deliver the explanation as it describes. When `/dca` is active, it wins: show
the changes as proposals and edit nothing.

## Deferred work

End each reply with one line naming what the iteration has not verified (the modules that have not
been compiled, the tests that cover the change) so nothing is mistaken for checked. Migrations stay
in sync with persisted entities in every iteration, since a missing column fails at runtime. Docs
under `website/content` are reconciled once the design settles, before any commit; until then, list
the pages the change affects.

## When the mode ends

The mode holds until the user turns it off, or asks to verify the work: "build it", "run the
tests", "check it compiles". Then verify everything deferred, reconcile the docs, and report the
results.
