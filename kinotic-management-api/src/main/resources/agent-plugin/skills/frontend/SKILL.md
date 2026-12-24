---
name: frontend
description: >
  How a frontend or Node client talks to a Kinotic application: how the UI resolves which
  server URL to connect to, how to verify a UI on its published site, Kinotic.connect, the KINOTIC_HOST build variables
  the deployment sets and how a UI built with Vite, Rsbuild, webpack or another build tool gets them, browser sign-in through the gateway's login routes and the session
  cookie it establishes, how a script or another client outside a browser connects, OIDC login, sign-up pages and
  application users through ApplicationLogin of @kinotic-ai/app-api and Kinotic.session of
  @kinotic-ai/core, invoking published services and entity repositories from the UI, and
  what a React, Vue or other UI needs from each of those build tools to bundle the domain package and its
  entity decorators. Use when building a Kinotic app frontend or SPA in any framework, working out what host or URL the UI should point at, wiring
  up login or authentication, sending a user whose session ended back to sign-in,
  connecting any client to a Kinotic server, or when a UI bundle fails to load with a
  SyntaxError or a blank page.
---

# Frontends and Clients

**Before anything else**, once per session, check for a newer version of this plugin and offer the user the update, as `references/plugin-version.md` in the `create-app` skill says. When the project you are working in was last brought up to an older plugin version, offer the user the upgrades it is missing, as that file says. Whenever you change a Kinotic project's files, stamp the plugin version into its `.config/agent-plugin.json` as that file says. Before the first change to an existing project, bring its packages up to date when that was not done in the last week, as `references/package-updates.md` in the `create-app` skill says.

Every client — browser SPA, Node client, script — speaks the same STOMP-over-WebSocket
protocol to the Kinotic RPC gateway. There is no REST layer for application services;
the only REST endpoints are platform auth and OAuth (`/api/auth/*`), MCP (`/mcp`) and
`/health`. Frontends
live in `packages/ui` of the project scaffold and may use any framework that builds to
static assets: React, Vue, Svelte or none. Build it with the framework and the build tool the
user asks for; when they name no build tool, use Vite. Everything below holds for every
framework, and "What each build tool needs" has the setup for Vite, Rsbuild, webpack and any
other. Next.js is not supported yet: a published site hosts a single-page application, and a
Next.js export with more than one route shows its home page when another route is reloaded or
opened from a link. When the user asks for Next.js, tell them so and offer React built with
Vite or Rsbuild and a client-side router instead. Docs:
<https://kinotic.ai/apps/security/authentication>.

A UI under `packages/ui` **is** built and published by the deployment and served at its own
site — see "The UI build contract" below for what the build is handed and what it must
produce.

Authentication happens at the **WebSocket upgrade**, and every authentication carries a
scope. Application users always authenticate at APPLICATION scope — both
`organizationId` and `applicationId` are supplied (directly or via JWT claims). Scope
isolation means a user of one application can never reach another application, even
with the same identity provider.

An application-scope connection may **call** services in its own
`app.<org>.<app>` zone and use entity repositories (`app-api`), which is everything a
frontend needs. It cannot **host** a `@Publish` service — that requires organization
scope, and is what the deployment's runtime does (see the `services` and `deploying`
skills).

## How the UI knows where the server is

A published UI is served from its own site host, not from Kinotic, so it has to be told where
its application's API is. The deployment tells it: it hands the build the application's API
host on the server it deploys to, as three variables ("The UI build contract" below).
`ApplicationLogin` of `@kinotic-ai/app-api` reads them itself, sends the sign-in requests to
that host with `credentials: 'include'`, so the session cookie travels, and opens the
connection on it (Recipe 1). The UI names no variable and no host, and its code is the same
on every server and with every build tool below.

Never write a host into a UI, and never set `KINOTIC_SERVER_HOST` for one: core reads that
variable only in a Node or Bun process, so in a browser it does nothing, and the connection
goes to the page's own site instead of Kinotic.

The session cookie is `SameSite=Lax`, which is sent whenever the API and the site share a
site, as an application's API host and its sites do: both under `kinotic.io` on Kinotic Cloud
(the API host `<organizationId>--<applicationId>.apps-api.<zone>`, the sites
`<applicationId>--<uiName>.<organizationId>.<zone>`; `kinotic.ai` holds only the platform's
own hosts), and both under `kinotic.localhost` on a local Kinotic. A published UI therefore
uses the cookie flow (Recipe 1).

## The UI build contract

Every UI package under `packages/ui` that declares a `build` script is built during the
deployment with `bun run build` and published to its own site. The build is handed its
application's API host, `<organizationId>--<applicationId>` under the platform's application
API domain, as three variables:

| Variable | Value | Meaning |
|---|---|---|
| `KINOTIC_HOST` | e.g. `acme--orders.apps-api.kinotic.io` | The host the UI connects to Kinotic on from the browser |
| `KINOTIC_PORT` | e.g. `443` | Its port |
| `KINOTIC_USE_SSL` | `true` or `false` | Whether to connect over TLS |

A build tool exposes a variable to the page only under its own prefix, so the deployment sets
each of the three under both of these, and `new ApplicationLogin()` reads the ones its build
tool exposed:

| Build tool | The three variables |
|---|---|
| Vite | `VITE_KINOTIC_HOST`, `VITE_KINOTIC_PORT`, `VITE_KINOTIC_USE_SSL` |
| Rsbuild | `PUBLIC_KINOTIC_HOST`, `PUBLIC_KINOTIC_PORT`, `PUBLIC_KINOTIC_USE_SSL` |

Publishing needs **no build configuration for the address** with either of the two: no `base`,
no `define`, no `env`, and no declaration of the variables. Any other build tool is told to
hand the variables to the page, in its own configuration; "What each build tool needs" below
has it for webpack and the rule for the rest. A UI that imports the domain package also has
to be pointed at its source, with every build tool; the same section has each. The deployment
hands the build no base path and no commit, and the publish uploads `dist` under the site's
root as it is.

`ApplicationLogin` reads the variables when a call is made, defaults the port to the
scheme's, and rejects the call when the build was handed no host or a port that is not one.
So `bun run build` passes on a machine that has none of the variables. An Rsbuild or webpack
UI whose every call rejects with `The build was not handed the application's API host` on
its published site was deployed by a Kinotic that sets only the `VITE_` names: tell the user
their Kinotic needs updating, and never write the host into the UI to get past it.

A published site answers a path whose last segment has a file extension with that file, and
**every other path with `index.html`**: it hosts a single-page application, whose own router
shows the page for the path. A reload of `/login`, a link to `/todos/42` and the return from
a provider's sign-in all load `index.html`.

Files under `assets/` are cached for a year, so a file there must carry a content hash in
its name, as Vite's do. Browsers revalidate everything else, `index.html` included, on
every use, and the edge in front of the site keeps it for at most a minute. A file outside
`assets/` may therefore change between publishes, and a publish can take a minute to show.

Each site publishes `version.json` (`{ "commitSha": "<commit>" }`) next to `index.html`.
The platform reads it to decide when a site is ready. A publish deletes the previous
commit's files.

A build that leaves no `dist/index.html` **fails the deployment**, naming the UI — so a UI
whose build writes elsewhere never publishes. Vite and Rsbuild write to `dist` on their own;
webpack is told to, as its section below shows.

A package under `packages/ui` **without** a `build` script is treated as a library and is
never published — that is how shared component packages live there.

## Verifying a UI

A UI is tried on its published site, never on a dev server or a proxy in front of Kinotic: the
deployment builds it with the variables for the server it deploys to, so the site is the only
place it runs as its users see it. After changing a UI, commit and push (`deploying` skill),
then:

1. Call `Project Service Find Deployment` with `{"projectId": "<project id>"}` until
   `state.observed.phase` is `RUNNING` with `state.observed.commitSha` at the pushed commit,
   or `FAILED`, whose `failureMessage` says why.
2. Call `Ui Deployment Service Find All For Project` with `{"projectId": "<project id>"}`. Each
   UI deployment carries the site's `url`
   (`https://<applicationId>--<uiName>.<organizationId>.<sites domain>`), its `state`
   (`observed.phase` `PROVISIONING` until the site serves the commit, then `READY`), and an
   `observation` saying what the site answered while it does not yet serve the commit.
3. Fetch `<url>/version.json`; the site serves the push once its `commitSha` is the pushed
   commit.
4. Give the user the `url` to open, and say what to try there: signing up, signing in, the
   screens the change touched.

Kinotic OS MCP tool names are opaque hashes; pick the tool whose description starts with the
title. A local Kinotic serves its sites over plain `http`, and the session cookie is `Secure`
(a `__Host-` cookie), so signing in there relies on the browser treating `*.localhost` as a
secure context: Chrome and Firefox do, Safari does not store the cookie.

## What each build tool needs

Whatever builds the UI has five things to get right. The table says where each build tool
does it on its own and where the UI's configuration does it; the sections after it have the
configuration.

| | Vite | Rsbuild | webpack |
|---|---|---|---|
| The API address reaches the page | on its own | on its own | `EnvironmentPlugin` |
| `@<project slug>/domain` resolves to its source | `resolve.alias` | `tsconfig.json` `paths` | `resolve.alias` |
| Entity decorators are compiled | `kinoticDecorators()` plugin | on its own | `ts-loader` |
| The domain package's `./Todo.js` imports find `Todo.ts` | on its own | on its own | `resolve.extensionAlias` |
| The build writes `dist/index.html` | on its own | on its own | `output.path`, `HtmlWebpackPlugin` |

The second, third and fourth rows matter only to a UI that imports the domain package
(`@<project slug>/domain`, for its repositories or entity types). Such a UI needs two things
from its build tool, whichever it is:

- **The domain package's source.** The deployment runs `bun run build` in the UI's own
  directory and never builds the domain package, so the `dist/index.js` the package resolves
  to does not exist there and the build fails to resolve `@<project slug>/domain`. Pointing
  the import at the package's `index.ts` bundles the source.
- **Compiled decorators**, when the UI uses an entity class as a value. The persistence
  decorators (`@Entity`, `@Id`, `@TenantId`, `@Query`, …) are standard TC39 decorators. No
  browser parses that syntax, so a bundle that still holds them fails to load and the page
  stays blank. Rsbuild compiles them on its own; Vite 8 copies them into the bundle unchanged
  and needs a plugin.

The decorators reach the bundle only when the UI uses an entity class as a value: `new Todo()`,
`instanceof Todo`, or reading a static off the class. The template's domain package declares
`"sideEffects": false`, so a UI that imports a repository and uses `Todo` only as a type
(`import { TodoRepository, type Todo } from '@<project slug>/domain'`) has the entity module
dropped from its bundle. A project created before the template declared it lacks the field;
add it to `packages/domain/package.json`. When unsure which case a Vite UI is in, add the
plugin.

Verify a UI of any build tool with `bun run build` in its directory, then parse the bundle:
`node --check` on every `.js` file under `dist`. Searching the bundle for `@Entity` misses
minified output.

### Vite

The plugin is `kinoticDecorators()`, exported from `@kinotic-ai/persistence/vite`. Import it;
never write a copy of it into the UI. Add `"@kinotic-ai/persistence": "catalog:"` and
`typescript` to the UI's `devDependencies`. For a UI at `packages/ui/<name>`:

```typescript
// vite.config.ts
import { fileURLToPath } from 'node:url'
import { kinoticDecorators } from '@kinotic-ai/persistence/vite'
import { defineConfig } from 'vite'

export default defineConfig({
    // Compiles the TC39 decorators on entity and repository classes, which Vite leaves in the bundle
    plugins: [kinoticDecorators()],
    resolve: {
        // The deployment builds this UI without building the domain package, so bundle its source
        alias: {
            '@<project slug>/domain': fileURLToPath(new URL('../../domain/index.ts', import.meta.url))
        }
    }
})
```

The plugin compiles every `.ts` module outside `node_modules` that imports from
`@kinotic-ai/persistence` (the entities and repositories) and leaves the rest of the UI to
Vite; add the framework's plugin after it, `plugins: [kinoticDecorators(), react()]` or
`vue()`. Entity and repository classes stay in `.ts` files of the domain package, never in a
`.tsx` or `.vue` file, which the plugin leaves alone. A syntax error in a module the plugin
compiles fails the build, naming the file and line. A project whose `vite.config.ts` still
carries its own `kinoticDecorators` function predates the export; the 0.7.11 entry of
`references/upgrades.md` in the `create-app` skill replaces it.

### Rsbuild

Rsbuild compiles the decorators on its own and follows the `paths` of the UI's
`tsconfig.json`, so the domain package's source is the one thing to give it:

```json
// packages/ui/<name>/tsconfig.json
{
    "extends": "../../../tsconfig.base.json",
    "compilerOptions": {
        "paths": { "@<project slug>/domain": ["../../domain/index.ts"] }
    },
    "include": ["src"]
}
```

### webpack

webpack does none of the five on its own. For a UI at `packages/ui/<name>`, with `webpack`,
`webpack-cli`, `ts-loader`, `html-webpack-plugin` and `typescript` in its `devDependencies`
and `"build": "webpack --mode production"` as its script:

```js
// packages/ui/<name>/webpack.config.js
const path = require('node:path')
const HtmlWebpackPlugin = require('html-webpack-plugin')
const webpack = require('webpack')

module.exports = {
    entry: './src/index.tsx',
    // Files under assets/ are cached for a year, so each carries its content hash
    output: { path: path.resolve(__dirname, 'dist'), filename: 'assets/[name].[contenthash].js', publicPath: '/', clean: true },
    resolve: {
        extensions: ['.tsx', '.ts', '.js'],
        // The domain package's generated code imports ./Todo.js for Todo.ts
        extensionAlias: { '.js': ['.ts', '.tsx', '.js'] },
        // The deployment builds this UI without building the domain package, so bundle its source
        alias: { '@<project slug>/domain': path.resolve(__dirname, '../../domain/index.ts') }
    },
    module: {
        // TypeScript compiles the TC39 decorators on entity and repository classes
        rules: [{ test: /\.tsx?$/, loader: 'ts-loader', options: { transpileOnly: true }, exclude: /node_modules/ }]
    },
    plugins: [
        new HtmlWebpackPlugin({ template: './index.html' }),
        // Hands the page the address the deployment gave the build, where ApplicationLogin reads it
        new webpack.EnvironmentPlugin({ PUBLIC_KINOTIC_HOST: '', PUBLIC_KINOTIC_PORT: '', PUBLIC_KINOTIC_USE_SSL: '' })
    ]
}
```

The UI's `tsconfig.json` extends `../../../tsconfig.base.json` and sets `"noEmit": false` and
`"allowImportingTsExtensions": false` under `compilerOptions`, which `ts-loader` requires.
`publicPath: '/'` keeps the script's address absolute, so a reload of `/todos/42` still finds
it. With the `EnvironmentPlugin` line the login stays `new ApplicationLogin()`, as with every
other build tool.

### Any other build tool

Give the tool the same five things, in its own configuration:

1. **The address.** The build's environment holds the three variables under each prefix
   (`VITE_KINOTIC_HOST` and `PUBLIC_KINOTIC_HOST`, and so for the port and for TLS).
   `ApplicationLogin` reads `process.env.PUBLIC_KINOTIC_HOST` and the other two by those exact
   expressions, so a tool that replaces them with their values across the whole bundle, its
   dependencies included, needs nothing else and the login stays `new ApplicationLogin()`.
   Where the tool replaces them only in the UI's own files, read them there and hand them
   over:

   ```ts
   // src/kinotic/login.ts
   import { ApplicationLogin } from '@kinotic-ai/app-api'

   export const appLogin = new ApplicationLogin({
       server: {
           host: process.env.PUBLIC_KINOTIC_HOST!,
           // the deployment always sets the port; without one, HTTPS connects to 443
           port: Number(process.env.PUBLIC_KINOTIC_PORT) || undefined,
           useSSL: process.env.PUBLIC_KINOTIC_USE_SSL === 'true'
       }
   })
   ```

   Never write the host itself into the UI: it differs on every server the project deploys to.
2. **The domain package's source:** an alias from `@<project slug>/domain` to
   `packages/domain/index.ts`.
3. **Compiled decorators:** a TypeScript 5 or newer compile step without
   `experimentalDecorators`, or the tool's own support for standard (2023) decorators.
4. **`.js`-suffixed imports:** have the tool resolve `./Todo.js` to `Todo.ts`, which is how
   the domain package's generated code imports. Where it cannot, take the suffix off: set
   `fileExtensionForImports: ""` in `.config/kinotic.config.ts`, run `bun run generate`, and
   remove the suffix from the relative imports of the files the generator leaves to you
   (`packages/domain/repositories/<Entity>Repository.ts`). The rest of the project builds the
   same without it.
5. **The output:** `dist/index.html`, with script addresses that start at `/`, and hashed
   file names for anything under `dist/assets/`.

Then verify as above: `bun run build`, `node --check` on every `.js` file under `dist`, and
the published site.

## Recipe 1 — Browser SPA (session cookie)

A browser **cannot** set WebSocket upgrade headers. `BasicCredentialsResolver` puts the
credentials in upgrade headers, which only the Node and Bun sockets accept, so in a browser
the connection never authenticates (`Credential resolution failed`). In a browser
the session cookie is the credential, and the gateway's login route establishes it.

- The app server identifies the application from the hostname of the API host the UI connects
  to (`<organizationId>--<applicationId>.<apps API domain>`), so nothing in the UI names the
  organization or the application.
- Signing in is admitted only from a page that is one of the application's UIs: its published
  sites, and on a local Kinotic a page on any `http://localhost` port. From any other page the
  calls below reject. A page on a dev server at `localhost` is admitted but still cannot stay
  signed in against a local Kinotic: the two hosts are different sites, and the browser
  withholds the `SameSite=Lax` cookie between them. Try the UI on its published site, whose
  host shares the API's site.
- The user must exist in **that application's** user base (portal, Application →
  **Users**); an organization member is not one of its users.

The UI writes no request of its own for any of this. `ApplicationLogin` of
`@kinotic-ai/app-api` is the client of the app server's sign-in and sign-up routes, and
`Kinotic.session` of `@kinotic-ai/core` owns the session. Add both packages to the UI's
`dependencies` as `"catalog:"` (the
project's root `package.json` pins them), and make the one object every page uses:

```ts
// src/kinotic/login.ts
import { ApplicationLogin } from '@kinotic-ai/app-api'

/** The application's login at the API host the deployment built this UI against. */
export const appLogin = new ApplicationLogin()
```

A project whose login is still `new ApplicationLogin(serverFromEnv(import.meta.env))` was
written against an older `@kinotic-ai/app-api`; the 0.7.12 entry of
`references/upgrades.md` in the `create-app` skill moves it.

| The UI | Calls | What it does |
|---|---|---|
| Starts, or returns to an open tab | `await appLogin.resume()` | Opens the connection on the session cookie. Rejects when the user is not signed in, so the UI shows the login page |
| Submits the login form | `await appLogin.login(email, password)` | Signs in, then opens the connection. Rejects with the server's message; when it gives none, `Invalid credentials` for a refused login and `Could not sign in` otherwise |
| Signs out | `await Kinotic.session.logout()` | Ends the session on the server, then closes the connection. Always resolves |
| Shows who is signed in | `Kinotic.session.connectedInfo?.participant` | The participant of the open connection, `null` while there is none |

`resume()` and `login()` resolve with the connection's `ConnectedInfo`. Both make at most
three attempts to connect, so a gateway that cannot be reached fails the sign-in instead of
leaving the login button waiting. The same bound applies when an open connection drops:
after three failed reconnects it ends for good and `Kinotic.session.ended` reports
`CONNECTION_LOST` (below). Calls to `resume()` and `logout()`, and the connecting step
of `login()`, run one at a time in the order made, so a double click never opens two connections.

Never write `fetch` calls to `/api/auth/*`, a `serverOptions()` or `apiUrl()` helper, or a
`resume()` / `logout()` of the UI's own: those are the copies the packages replace. A
project that still has them in a `src/kinotic/session.ts` predates the packages; the
0.7.11 entry of `references/upgrades.md` in the `create-app` skill says how to replace
them, call by call.

### When the session ends

The gateway closes a connection opened with the session cookie as soon as its session ends:
the session expires, or the user signs out in another tab, or the user is disabled. A
session expires once it has gone unused for 30 minutes, unless the server sets another
timeout. Use means a request or a message sent to the gateway from any tab on the session, so
tabs of one UI stay signed in together and are signed out together. The page does not have to
send anything for this to happen, so the connection of a tab left idle closes while it sits
open, and every call made after that fails.

That is the default. What keeps the session alive is the app's choice, made where the login
is created:

```ts
// src/kinotic/login.ts
import { ApplicationLogin } from '@kinotic-ai/app-api'
import { SessionKeepAliveMode } from '@kinotic-ai/core'

export const appLogin = new ApplicationLogin({
    sessionKeepAlive: SessionKeepAliveMode.CONNECTION
})
```

| `sessionKeepAlive` | The session expires | Choose it when |
|---|---|---|
| `ACTIVITY` (default) | Once it has gone unused for the timeout, as above | A tab left idle should be signed out |
| `CONNECTION` | Never while a connection is open on it: the open connection keeps it alive with no requests and no messages | A page left open should stay signed in, such as a dashboard on a wall screen |
| `NONE` | Without regard to the connection, which keeps no session alive | Only requests should count as use |

Ask the user which they want when it matters to the app; otherwise leave the default.

`Kinotic.session.ended` reports that end. Subscribe once at startup and send the user back
to the sign-in page. It emits once per session that ended without the page asking, after
asking the gateway which end it was: `SIGNED_OUT` when the user was signed out, which
deserves a neutral notice ("You were signed out"), not an error, and `CONNECTION_LOST` when
the connection ended for good while the session lives, or the gateway gave no answer within
a few seconds. A connection the client is reconnecting on its own, and one the page closed
with `Kinotic.session.logout()`, emit nothing.

```ts
// src/main.ts, once, before the first resume()
import { Kinotic, SessionEndType } from '@kinotic-ai/core'

Kinotic.session.ended.subscribe(({ type, cause }) => {
    if (type === SessionEndType.SIGNED_OUT) {
        // the UI's own router: router.push('/login?signedOut=1') in Vue, router.navigate(…) in React Router
        router.push('/login?signedOut=1')
    } else {
        console.warn('The connection was lost', cause)
        router.push('/login')
    }
})
```

In a React UI built with Vite or Rsbuild, subscribe in the entry module (`src/main.tsx`)
too, and call `appLogin.resume()` there before the first render or from the router's loader,
not from a component's effect: React's strict mode runs each effect twice while developing,
which would subscribe twice and connect twice.

The login page shows the notice when `signedOut` is set; after signing in again,
`appLogin.login()` opens a fresh connection. Never subscribe to
`Kinotic.eventBus.connectionEnded` to detect this, or ask `/api/auth/me` from the UI: that is
what `ended` does.

## Recipe 2 — A script or another client outside a browser

A script, a test or an outside system connects from **Bun or Node** with credentials in the
WebSocket upgrade headers, which a browser cannot send; a browser signs in through Recipe 1.
It names the application's API host in `server`, since a client that names none connects to
the management server. It authenticates as one of:

- **A machine**, created in the portal under Application → **Machines**. Core takes its id
  and secret from the `KINOTIC_CLIENT_ID` and `KINOTIC_CLIENT_SECRET` variables of the
  process, which the user sets where the script runs, so the script passes no credentials.
  The secret is shown once, when the machine is created. Such a machine is application
  scope: it calls services and uses repositories, and cannot publish a service. Never use a
  project deployment's machine secret for this: rotating it cuts the running deployment off.
- **An application user**, with `BasicCredentialsResolver(email, password, organizationId, applicationId)`.
- **A bearer token**, with `BearerCredentialsResolver(async () => token)`, whose supplier runs
  before every connect and reconnect.

```typescript
import { BasicCredentialsResolver, Kinotic } from '@kinotic-ai/core'

await Kinotic.connect({
    server: { host: 'my-organization--my-application.apps-api.kinotic.io', useSSL: true },
    // leave credentials out to connect as the machine the two variables name
    credentials: new BasicCredentialsResolver('user@example.com', 'password', 'my-organization', 'my-application')
})
```

Under Node, call `ensureNodeWebSocket()` from `@kinotic-ai/core/node` first; under Bun,
don't. Docs: <https://kinotic.ai/apps/security/authentication>.

## Application users, sign-up and OIDC login

An application's users are its own user base, apart from the organization's members, and
an identity at a provider never grants access by itself. A user comes from one of:

- **An invitation.** An organization admin invites the email from the portal's
  Application → **Users** page. Where the application takes passwords, the invitee accepts the
  emailed link with one and from then on signs in through Recipe 1's `appLogin.login()`. A
  first sign-in through one of the application's providers with the invited email, verified
  by that provider, claims the user as well.
- **Sign-up with an email and a password.** While the application's **Email and
  password** provider has `createUserOnSignIn` on, and only while the application's
  `tenantManagement` is `SYSTEM`, a new person signs up on the UI's `/signup` page
  (below), which gives them a tenant of their own.
- **First sign-in through a provider.** An `ApplicationOidcConfiguration` with
  `createUserOnSignIn` on turns an identity it verifies that no user is bound to into a
  user, from the provider's verified email and name — only while the application's
  `tenantManagement` is `SYSTEM` (the default is `TENANT_ADMINISTRATORS`), which gives
  each such user a tenant of its own. A `TenantOidcConfiguration` with
  `createUserOnSignIn` does the same into its tenant, at that tenant's login.

An identity with
no user, no invited user under its email and nothing to create one ends at `no_user`; one
whose email the application already holds under another method ends at `user_exists` when the
provider signs people up, and at `no_user` when it does not; a Microsoft account whose email
the token does not vouch for ends at `email_not_verified`.

The login page offers every method at once — the password form (Recipe 1's
`appLogin.login()`) and a "Sign in with <name>" button per provider — and never asks the
server about an email first; there is no lookup route.

**Label each button for the page it is on**, so the two pages clearly differ: "Sign in with
<name>" on `/login`, and on `/signup` "Sign up with <name>", with "Sign up with email" for the
email and password form's button or link. On `/signup` the email form starts a sign-up
whose link finishes it (the `startSignUp` outcomes are under **The sign-up page** below); a
provider button signs up a new person, signs in one the provider already links to
a user, and ends at `user_exists` when the email belongs to a user under another method. Use
other wording when the user asks for it.

**The sign-in and sign-up pages load the providers when they open, and render what they
get.** The application's administrator adds, removes and disables providers in the portal,
and a tenant's site adds the tenant's own, so the list differs between servers, between
tenants and over time. Never write a provider's button, configuration id, name or the
password form's presence into a page, and never filter the list down to the providers the
app was built with: every method `appLogin.loginMethods()` answers is shown, so the app's
users always get every option configured for it. A brand icon or colour per `provider` key
is fine, with a plain "Sign in with <name>" (or, on `/signup`, "Sign up with <name>") button
for any key the UI has no icon for.

1. To see what the login offers while building, call the MCP tool whose description begins
   with `Application Service Get Login Methods`, with `{"applicationId": "<application id>"}` (Kinotic
   MCP tool names are opaque hashes; match on the description). It answers
   `[{configurationId, type, name, provider, signUp}]` in presentation order. A `PASSWORD`
   entry is the email and password form; an `OIDC` entry is a provider button. `signUp`
   true means new people may sign up through it. Use it to know what to try on the
   published site, never as the list the page shows. An empty list means nobody can sign
   in at the application's own login yet (a tenant's site adds the tenant's own providers,
   which the tool does not list): ask the user how people should sign in and set it up as the `create-app` skill's
   **Sign-in providers** section says, before building the pages.
2. At runtime the page reads the list with `await appLogin.loginMethods()`, which
   answers `LoginMethod[]`, `{ configurationId, type, name, provider, signUp }` in the order
   to show them:
   - `type` is `LoginMethodType.PASSWORD` for the email and password form, or
     `LoginMethodType.OIDC` for a provider button. `provider` is the kind's key (`google`,
     `azure-ad`, `okta`, …) for branding, `null` for `PASSWORD`.
   - A button calls `await appLogin.continueWith(method)`, and the browser leaves the page
     for the provider. It rejects with the server's message for a configuration the login
     does not offer, or from a page that is not one of the application's UIs.
   - The provider returns to the API host, which sets the session cookie and sends the browser to `/` on the site
     that started the sign-in. The UI's startup `appLogin.resume()` then finds the live
     session and opens the connection.
   - A failed sign-in lands on `<site>/login?error=<code>` (`no_user`, `user_disabled`,
     `user_exists`, `email_not_verified`, `handoff_invalid`, `state_mismatch`,
     `exchange_failed`, …; `no_user` and `email_not_verified` add `&provider=<key>` naming
     the provider that verified the identity), so the UI needs a `/login` route that shows
     the error and the methods again. One whose flow session is lost lands on the
     application's primary UI's `/login` instead when the provider uses the application's own
     credentials; for a provider managed by Kinotic the browser shows a plain
     `Sign-in failed: <code>`, and the user starts again from the site.

   ```ts
   import { LoginMethodType, type LoginMethod } from '@kinotic-ai/app-api'
   import { appLogin } from './kinotic/login'

   // /login, each time the page opens
   const methods: LoginMethod[] = await appLogin.loginMethods()
   const passwordMethod = methods.find(method => method.type === LoginMethodType.PASSWORD)   // show the form when present
   const providers = methods.filter(method => method.type === LoginMethodType.OIDC)          // one button each
   // a provider's button: await appLogin.continueWith(method)

   // /signup: only the methods new people may sign up through
   const signUpPassword = passwordMethod?.signUp ? passwordMethod : undefined                 // the sign-up form when present
   const signUpProviders = providers.filter(method => method.signUp)                         // one button each, continueWith(method)
   ```

   When `loginMethods()` rejects, the page shows the error and a retry, not a fallback list.
   A `/login` with no methods shows that sign-in is not available yet; a `/signup` with no
   sign-up methods links to `/login` instead of showing an empty form. The login page links
   to `/signup` only while some method has `signUp`.
3. A page served at one of a tenant's sites signs in to that tenant with the same calls:
   the list adds the tenant's own providers ahead of the application's, and the login admits
   only the tenant's users. A page that is not a tenant site (a UI on localhost, say) names
   the tenant when it makes the login, `new ApplicationLogin({ tenantId })`;
   the calls reject for a tenant the application lacks. The MCP tool lists the application's
   own login only.

### The sign-up page

While any method has `signUp`, the UI serves a `/signup` page, built from the same
`loginMethods()` list as `/login`: a "Sign up with <name>" button for each `OIDC` method
whose `signUp` is true, which signs the person up on their first sign-in through it with the
same `appLogin.continueWith(method)`, and the email and password form below while the
`PASSWORD` method's `signUp` is true, behind "Sign up with email". On a tenant's site only the tenant's own providers
sign people up, which the list's `signUp` already says.

### Sign-up with an email and a password

While the `PASSWORD` entry's `signUp` is true, the `/signup` page shows the email form, and
the UI serves the `/signup/verify` page the link opens; a tenant's site signs no one up with
a password.

- `/signup` calls `await appLogin.startSignUp(email)`. The answer depends on whether the
  server sends email, and the page must handle both, since the same app runs on every
  server:
  - `{ type: SignUpStartedType.EMAILED }` — the link was emailed. Tell the person to check
    their inbox. The server answers this for every email, including one that already has a
    user, so it reveals nothing.
  - `{ type: SignUpStartedType.LINK, verificationUrl }` — the server sends no email (a local
    server does not), so show the link on the page for the person to open. Never tell them
    to check their inbox here: nothing was sent.
  - It rejects with `An account already exists for this email. Sign in instead.` when the
    server sends no email and the email already has a user; offer sign-in.

  Returning the link is intended, not a hole for the app to close. A Kinotic server sends
  no email only when its operator turned email off (`kinotic.domain.email.enabled: false`),
  as the local Kinotic `kinotic local up` starts on the developer's own machine does so they
  can try their app without an email service; only the developer can reach it, so handing
  them the link exposes nothing. A server that sends email, Kinotic Cloud included, never
  puts the link in a response. The server decides which answer to give, so the page shows
  whatever it receives: never hide the link, check which server it runs on, or treat the
  link as a misconfiguration.
- `/signup/verify?token=…` asks for a password and an optional name (at most 200
  characters) and calls `await appLogin.completeSignUp(token, password, displayName)`, which
  creates the user, signs the page in and opens the connection. It rejects with the
  server's message for a token that is unknown, used or expired, and when the email already
  has a user, who signs in. It resolves with the connection's `ConnectedInfo`, or with
  `null` when the account was created but the connection could not be opened. Completing the
  sign-up creates the account and spends the link, so on `null` send the person to the login
  page to sign in with their new password, with a notice that the account exists, instead of
  leaving them on a page whose link no longer works.

```ts
import { SignUpStartedType } from '@kinotic-ai/app-api'
import { appLogin } from './kinotic/login'

// /signup
const started = await appLogin.startSignUp(email)
if (started.type === SignUpStartedType.LINK) {
    showLink(started.verificationUrl)        // nothing was emailed: the person opens this link
} else {
    showCheckYourInbox()
}

// /signup/verify?token=…
const token = new URLSearchParams(window.location.search).get('token')!
const connected = await appLogin.completeSignUp(token, password, displayName)
router.push(connected ? '/' : { path: '/login', query: { created: '1' } })
```

## Calling services from the frontend

Once connected, the frontend calls published services exactly like any client — the
hand-written proxy pattern from the services skill (note the `~` between zone and
qualified name):

```typescript
const proxy = Kinotic.serviceProxy('app.my-organization.my-application~com.example.OrderService')
const orders = await proxy.invoke('findOpenOrders', [customerId])
proxy.invokeStream('watchOrder', [orderId]).subscribe(update => render(update))
```

A proxy call reaches a service only while that service is running — which, for an
application's own services, means the project has been deployed. If calls fail to
resolve, check the deployment before debugging the address (`deploying` skill).

Generated entity repositories (entities-and-persistence skill) also work in the
browser after `Kinotic.use(PersistencePlugin)` — data access needs no bespoke backend
endpoints.

## Offering the Kinotic assistant

When a project gets its first UI, or you change a UI's app shell, the `user-specific-experience`
skill says how to ask the user whether they want the Kinotic assistant in the app, and how
to add it when they do.

## Further reading

- Authentication: <https://kinotic.ai/apps/security/authentication>
- Service proxies: <https://kinotic.ai/apps/services/service-proxies>
- Platform auth model: <https://kinotic.ai/platform/system-security>
