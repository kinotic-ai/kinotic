# Project upgrades

What each plugin version changed in how a Kinotic project is built, and how to bring an
existing project up to it. `references/plugin-version.md` says when these entries are
considered and how the user is asked; this file is only the entries.

Each entry has the plugin version that introduced it, and:

- **Changes**: what the user is told the upgrade does to their project.
- **Needs**: the `@kinotic-ai/*` versions the upgraded project is pinned to, when it needs
  newer ones.
- **Detect**: how to tell that a project still needs the upgrade. An entry applies when any
  of its checks finds something.
- **Steps**: what to change, in order.
- **Verify**: what must hold before the project is stamped.

Add an entry in the same change as the skill change that makes existing projects differ
from new ones, under the plugin version that change is released as. Newest first.

## 0.7.18 — Sign-in and sign-up pages show every provider the application offers

**Changes.** The UI's sign-in and sign-up pages show the providers the application's login
offers each time they open, so a provider added in the portal appears in the app with no
change to the UI, and the sign-up page offers each provider that signs new people up
alongside the email and password form.

**Needs.** Nothing beyond the 0.7.12 entry.

**Detect.** Any of, in the files of `packages/ui` outside `node_modules`:

- A UI calls `appLogin.login(` or `appLogin.continueWith(` and never `loginMethods(`.
- A UI writes a provider into a page: a configuration id, a hand-built `LoginMethod`
  object passed to `continueWith(`, or a list of methods that is not `loginMethods()`'s
  answer, such as one filtered by `provider` key or by `name`.
- A UI calls `loginMethods(` only once, at startup or in a module-level variable, and the
  `/login` page shows that list rather than asking again when it opens.
- A UI has a `/signup` page that calls `startSignUp(` and shows no button for the `OIDC`
  methods whose `signUp` is true.
- A UI has no `/signup` page while `Application Service Get Login Methods` lists a method
  whose `signUp` is true.

**Steps.**

1. Each `/login` page loads `await appLogin.loginMethods()` when it opens and renders it as
   the `frontend` skill's **Application users, sign-up and OIDC login** section says: the
   password form while a `PASSWORD` method is present, one "Sign in with <name>" button per
   `OIDC` method, calling `continueWith(method)` with the method from the list. Remove every
   provider written into the page; a brand icon per `provider` key stays, with a plain button
   for any other key.
2. Each `/signup` page does the same with the methods whose `signUp` is true, as that
   skill's **The sign-up page** says.
3. Call `Application Service Get Login Methods` with `{"applicationId": "<id>"}`. When it is empty, tell
   the user nobody can sign in at the application's own login yet (a tenant's site may still
   offer the tenant's own providers) and offer to set up sign-in, as the **Sign-in
   providers** section of the `create-app` skill says.

**Verify.**

1. `bun run type-check` passes, and in each UI's directory `bun run build` passes.
2. No file under `packages/ui` outside `node_modules` names a configuration id
   `Application Service Get Login Methods` answers.

Once the upgrade is pushed and deployed (the `deploying` skill), check the application's own
published site, not a tenant's: `/login` shows every method `Application Service Get Login
Methods` lists, and `/signup` every one whose `signUp` is true. A tenant's site shows its own
`loginMethods()` answer instead.

## 0.7.12 — `ApplicationLogin` finds the server itself and takes its settings as options

**Changes.** A UI no longer hands `ApplicationLogin` its server: `new ApplicationLogin()`
reads the application's API host the deployment gave the build, with Vite and Rsbuild
alike, so a UI may be built with either. The tenant to sign in to, and what
keeps the session alive, go in one options object, so a UI can choose a keep-alive mode. The
project moves to the package versions that have this.

**Needs.** These versions or newer. Where the project's pin is older, set it to exactly the
version here; where it is already newer, leave it.

| Package | Version | Where it is pinned |
|---|---|---|
| `@kinotic-ai/app-api` | `5.0.0-beta.4` | root `package.json` `catalog` |
| `@kinotic-ai/kinotic-cli` | `5.2.0-beta.51` | root `devDependencies` |

Before changing anything, check that the registry has every version in the table, one
`bun pm view <package>@<version> version` each
(`bun pm view @kinotic-ai/app-api@5.0.0-beta.4 version`,
`bun pm view @kinotic-ai/kinotic-cli@5.2.0-beta.51 version`). If any is missing, the upgrade
cannot be applied yet: tell the user, and carry on as if they had declined it.

**Detect.** Any of:

- The root `package.json` `catalog` pins `@kinotic-ai/app-api` below `5.0.0-beta.4`.
- The root `package.json` `devDependencies` pins `@kinotic-ai/kinotic-cli` below
  `5.2.0-beta.51`. That CLI is the one built against `app-api` `5.0.0-beta.4`, so an older one
  puts a second version of `app-api` in the lockfile.
- A file imports `serverFromEnv` from `@kinotic-ai/app-api`.
- A file calls `new ApplicationLogin(` with an argument that is not an options object: a
  server, or a server and a tenant id.

A project that does not name `@kinotic-ai/app-api` at all needs the 0.7.11 entry first.

**Steps.**

1. **Pins, in the root `package.json`.** Set the versions under "Needs".
2. **Each `new ApplicationLogin(…)`.** A server that came from `serverFromEnv(import.meta.env)`
   goes, since the login now reads it itself. A server the UI built by other means stays, as
   an option, and so does a tenant id:

   | The UI's code | Replace with |
   |---|---|
   | `new ApplicationLogin(serverFromEnv(import.meta.env))` | `new ApplicationLogin()` |
   | `new ApplicationLogin(serverFromEnv(import.meta.env), tenantId)` | `new ApplicationLogin({ tenantId })` |
   | `new ApplicationLogin(server)`, with a server the UI built by other means | `new ApplicationLogin({ server })` |
   | `new ApplicationLogin(server, tenantId)`, with such a server | `new ApplicationLogin({ server, tenantId })` |

3. **Each import of `serverFromEnv`.** Remove it; the package no longer exports it. A use of
   `serverFromEnv(import.meta.env)` other than as the login's argument becomes the three
   variables read where it stood. A port left out is the default port of the scheme, as it
   was with `serverFromEnv`:

   ```ts
   {
       host: import.meta.env.VITE_KINOTIC_HOST,
       port: Number(import.meta.env.VITE_KINOTIC_PORT) || undefined,
       useSSL: import.meta.env.VITE_KINOTIC_USE_SSL === 'true'
   }
   ```

**Verify.**

1. `bun install` passes, and `bun.lock` holds one version of each package:
   `grep -oE '"@kinotic-ai/[a-z-]+@[0-9][^"]*"' bun.lock | sort -u` prints each package once.
2. `bun run type-check` passes.
3. In each UI's directory, `bun run build` passes.
4. No file of the project outside `node_modules` names `serverFromEnv`.

## 0.7.11 — Sign-in, the session and the Vite plugin come from the packages

**Changes.** The project stops carrying code that the Kinotic packages now export: a UI's
own sign-in and session code is replaced by `ApplicationLogin` of `@kinotic-ai/app-api` and
`Kinotic.session` of `@kinotic-ai/core`, a UI's own `kinoticDecorators()` Vite plugin by the
one in `@kinotic-ai/persistence/vite`, and the project is built against
`@kinotic-ai/app-api` instead of `@kinotic-ai/management-api`.

**Needs.** These versions or newer. Where the project's pin is older, set it to exactly the
version here; where it is already newer, leave it.

| Package | Version | Where it is pinned |
|---|---|---|
| `@kinotic-ai/app-api` | `5.0.0-beta.4` | root `package.json` `catalog` (new) |
| `@kinotic-ai/core` | `5.0.0-beta.31` | root `catalog` |
| `@kinotic-ai/persistence` | `5.0.0-beta.22` | root `catalog` |
| `@kinotic-ai/kinotic-cli` | `5.2.0-beta.51` | root `devDependencies` |

Before changing anything, check that the registry has every version in the table, one
`bun pm view <package>@<version> version` each
(`bun pm view @kinotic-ai/app-api@5.0.0-beta.4 version`,
`bun pm view @kinotic-ai/kinotic-cli@5.2.0-beta.51 version`). If any is missing, the upgrade
cannot be applied yet: tell the user, and carry on as if they had declined it.

**Detect.** Any of:

- The root `package.json` names `@kinotic-ai/management-api`, in `devDependencies` or
  `catalog`.
- A file imports `KinoticProjectConfig` or `appZone` from `@kinotic-ai/management-api`
  (`.config/kinotic.config.ts`, a microservice's `src/main.ts`, the starter microservice's
  under `.config/templates/microservice`).
- A UI under `packages/ui` has session code of its own: a file that calls `fetch` on a path
  under `/api/auth/`, or defines `serverOptions`, `apiUrl` or `watchSession` (usually
  `src/kinotic/session.ts`).
- A UI's `vite.config.ts` defines a `kinoticDecorators` function instead of importing it.

**Steps.**

1. **Pins, in the root `package.json`.** Set the versions under "Needs". Add
   `"@kinotic-ai/app-api": "catalog:"` to `devDependencies`. Remove
   `@kinotic-ai/management-api` from `devDependencies` and from `catalog`, unless a file of
   the project imports something else from it (search for `@kinotic-ai/management-api`
   once steps 2 and 3 are done; participant guards such as `requireParticipant` are the
   usual reason). If it stays, set it to `5.0.0-beta.85` in `catalog`, so the project
   resolves one version of every `@kinotic-ai` package.
2. **`.config/kinotic.config.ts`.** Import the type from the new package:
   `import type { KinoticProjectConfig } from '@kinotic-ai/app-api'`.
3. **Each microservice under `packages/microservices`, and the starter microservice at
   `.config/templates/microservice`** when the project has one, since the next microservice
   is copied from it. In `src/main.ts`, import `appZone` from `@kinotic-ai/app-api`. In its `package.json`, replace the
   `@kinotic-ai/management-api` dependency with `"@kinotic-ai/app-api": "catalog:"`, unless
   the microservice imports something else from `management-api`, in which case add
   `app-api` beside it.
4. **Each UI under `packages/ui` that has session code of its own.** Add
   `"@kinotic-ai/app-api": "catalog:"` and `"@kinotic-ai/core": "catalog:"` to its
   `dependencies`. Create `src/kinotic/login.ts` as Recipe 1 of the `frontend` skill shows,
   then replace every use of the old functions and delete the file that defined them:

   | The UI's own code | Replace with |
   |---|---|
   | `serverOptions()`, `apiUrl(path)` | Nothing: `appLogin` holds the server. Delete them |
   | `login(email, password)` | `appLogin.login(email, password)` |
   | `resume()`, which resolved `true` or `false` | `appLogin.resume()`, which rejects when the user is not signed in: `await appLogin.resume().then(() => true, () => false)` where a boolean is wanted |
   | `logout()` | `Kinotic.session.logout()` |
   | `watchSession(onSignedOut, onLost)` | `Kinotic.session.ended.subscribe(({ type, cause }) => …)`, calling what `onSignedOut` did for `SessionEndType.SIGNED_OUT` and what `onLost` did otherwise |
   | `loginMethods()`, `continueWith(method)` | `appLogin.loginMethods()`, `appLogin.continueWith(method)` |
   | The `LoginMethod` interface, `type: 'PASSWORD' \| 'OIDC'` | `LoginMethod` and `LoginMethodType` of `@kinotic-ai/app-api`; compare with `LoginMethodType.PASSWORD` and `LoginMethodType.OIDC` |
   | `startSignUp(email)`, read by `kind: 'emailed' \| 'link'` | `appLogin.startSignUp(email)`, read by `type`: `SignUpStartedType.EMAILED` or `SignUpStartedType.LINK` |
   | `completeSignUp(token, password, displayName)`, which sent the browser to `/login?created=1` itself when the connection failed | `appLogin.completeSignUp(…)`, which resolves `null` in that case: route to `/login?created=1` on `null`, and onward otherwise |
   | A `tenantId` passed to these calls | `new ApplicationLogin({ tenantId })`, once |

   Keep the UI's pages, routes and messages as they are; only the calls change. Remove the
   `VITE_KINOTIC_*` declarations from `src/vite-env.d.ts` only if no other file of the UI
   reads those variables.
5. **Each UI whose `vite.config.ts` defines `kinoticDecorators`.** Delete the function and
   the imports only it used (`typescript`, the `Plugin` type), and add
   `import { kinoticDecorators } from '@kinotic-ai/persistence/vite'`. Add
   `"@kinotic-ai/persistence": "catalog:"` to the UI's `devDependencies`, and keep
   `typescript` there. Leave the `resolve.alias` of the domain package as it is.

**Verify.** The first four before the project is stamped; the fifth once the upgrade is
deployed.

1. `bun install` passes, and `bun.lock` holds one version of each package, at or above the
   versions under "Needs":
   `grep -oE '"@kinotic-ai/[a-z-]+@[0-9][^"]*"' bun.lock | sort -u` prints each package
   once. The CLI depends on `@kinotic-ai/management-api`, so it stays in the lockfile; a
   second version of it there means a pin of the project's own was left behind.
2. `bun run type-check` passes.
3. In each UI's directory, `bun run build` passes and every file in `dist/assets/*.js`
   passes `node --check`.
4. No file of the project outside `node_modules` still matches a check under "Detect",
   other than a `management-api` pin that step 1 kept.
5. Once the upgrade is pushed and deployed (the `deploying` skill), try each UI on its
   published site as "Verifying a UI" in the `frontend` skill says: sign in, reload the
   page and stay signed in, sign out. If that fails, fix it in a further commit; the stamp
   stays.
