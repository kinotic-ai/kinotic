# Package updates: keep every package of a project current

The template gives a new project the package versions the Kinotic server ships with. From
then on the project's packages are kept current by whoever works on it: all of them, the
`@kinotic-ai/*` ones and every other. No skill names a version to install. When a skill
describes something the project's packages do not have, the packages are behind: update them
as below.

## When

Before the first change to an existing project, look for the last commit titled
`Update packages` on its default branch, here `main`, whatever branch is checked out:

```bash
git fetch origin main
git log -1 --format=%cs --grep='^Update packages' origin/main
```

When there is none, or it is more than a week old, update the packages before the work the
user asked for. A project just created from the template is current. Also update them, however
recent that commit is, when a type or function a skill uses is missing from a `@kinotic-ai/*`
package.

## What is behind

Call `Project Service Find Package Versions` with `{"projectId": "inventory-app-main"}`. It reads
every `package.json` on the default branch, the starter microservice's under
`.config/templates` included, and answers one entry per package asked for:

```json
[
    { "path": "package.json", "name": "typescript", "requested": "^5.8.2", "newest": "5.9.3" }
]
```

`newest` of a `@kinotic-ai/*` package is the version the server gives a new project, and of any
other package the latest on npm, or `null` when npm has no such package, which you leave
alone. An entry is behind when `newest` is a higher version than the one in `requested`.

The last entries are the `@kinotic-ai/*` packages the project does not ask for, with neither
`path` nor `requested`. They are not behind, and are there for one purpose: when a skill has you
add such a package, add it at that `newest`, with a `^` in front.

If the server has no such tool, ask the registry. The current `@kinotic-ai/*` versions are under
npm's `beta` tag; their `latest` tag is old, so `bun outdated` does not show them as behind and
`bun update --latest` would downgrade them:

```bash
bun outdated --filter '*'                       # every package but the @kinotic-ai ones
bun pm view @kinotic-ai/core@beta version       # one for each @kinotic-ai package
```

When neither answers, such as while npm cannot be reached, do not keep trying: go on with the
user's work, tell them the packages were not updated, and update them before the next change.

## Update

1. **`@kinotic-ai/*` packages**: move all of them to their newest version together. They are
   released to work with each other and with the server, a new major version included, and
   mixed versions put two copies of one in the build.
2. **Every other package**: move it to `newest` when that is compatible with the version in
   use, which is what a `^` range allows: the same major version, or for a `0.x` package the
   same minor one. When `newest` is not compatible, leave the version as it is, and tell the
   user a new one exists if they work on the code themselves. Move to it only when they agree,
   in a commit of its own, after reading its release notes. Until then, when you have a shell,
   `bun update <name>` brings the package to the latest version its range allows.
3. Change only the version, in the `package.json` the entry names, and keep the form it has: a
   range that starts with `^` or `~` still does, and an exact version stays exact. A
   `catalog:` entry stays as it is; its version is in the root `catalog`.
4. When you have a shell, run `bun install` and commit the `bun.lock` it changes.
5. New `@kinotic-ai/*` versions can need changes to the project's code. When an entry of
   `references/upgrades.md` applies to the project, carry out its steps in the same change, once
   the user has agreed to it as `references/plugin-version.md` says.
6. Check it: `bun run type-check`, and `bun run build` in each UI's directory. Without a shell,
   the deployment is the check.
7. Commit it by itself, titled `Update packages`, before any other work, so that a problem it
   causes is told apart from the user's change. Push it with the user's first change, or, without
   a shell, wait for its deployment before going on.

When nothing is behind, there is nothing to commit; carry on without mentioning it.

If the project no longer passes, fix the code the new version changed. When you cannot, put
the package that breaks it back to the version it had, keep the other updates, and tell the user
which package was held back and why.
