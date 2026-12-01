# @kinotic-ai/app-api

What a Kinotic application's project is built against: the client of the app server's sign-in and
sign-up routes, the zone the application's services live in, and the project's configuration type.
It depends on `@kinotic-ai/core` alone.

**[Get started at kinotic.ai/getting-started](https://kinotic.ai/getting-started)**

## Installation

```bash
bun add @kinotic-ai/app-api@beta @kinotic-ai/core@beta
```

## Signing a UI's users in

A browser cannot set WebSocket upgrade headers, so a UI signs its user in over REST at its
application's API host, which sets the session cookie, and then opens the connection on that cookie.
`ApplicationLogin` makes those calls, at the API host a deployment hands the UI's build:

```ts
import { ApplicationLogin, LoginMethodType, SignUpStartedType } from '@kinotic-ai/app-api'
import { Kinotic, SessionEndType } from '@kinotic-ai/core'

const login = new ApplicationLogin()

// the login page: the password form, and a "Continue with <name>" button for each OIDC method
const methods = await login.loginMethods()
await login.login(email, password)
await login.continueWith(methods.find(method => method.type === LoginMethodType.OIDC)!)

// a returning tab, and the page a provider returned to
await login.resume()

// the sign-up page, and the /signup/verify page its link opens
const started = await login.startSignUp(email)
if (started.type === SignUpStartedType.LINK) {
    // the server sends no email: show started.verificationUrl for the person to open
}
const connected = await login.completeSignUp(token, password, displayName)
// null: the user exists but the connection could not be opened, so send them to the login page

// the session: sign out, and learn that it ended
await Kinotic.session.logout()
Kinotic.session.ended.subscribe(end => {
    // SessionEndType.SIGNED_OUT or SessionEndType.CONNECTION_LOST: send the user to the login page
})
```

The build is handed the host as `KINOTIC_HOST`, `KINOTIC_PORT` and `KINOTIC_USE_SSL`, under the prefix
its build tool exposes to a page, and `ApplicationLogin` reads them under each:

| Build tool | Variables |
|---|---|
| Vite | `VITE_KINOTIC_HOST`, `VITE_KINOTIC_PORT`, `VITE_KINOTIC_USE_SSL` |
| Next.js | `NEXT_PUBLIC_KINOTIC_HOST`, `NEXT_PUBLIC_KINOTIC_PORT`, `NEXT_PUBLIC_KINOTIC_USE_SSL` |
| Rsbuild | `PUBLIC_KINOTIC_HOST`, `PUBLIC_KINOTIC_PORT`, `PUBLIC_KINOTIC_USE_SSL` |

Without a port it uses the default port of the scheme. The variables are read when a call is made,
and the call rejects when the build was handed no host. The UI works with any framework those tools
build: React, Vue, Svelte. A UI built with another tool has it replace
`process.env.PUBLIC_KINOTIC_HOST`, `process.env.PUBLIC_KINOTIC_PORT` and
`process.env.PUBLIC_KINOTIC_USE_SSL` across the bundle (webpack's `EnvironmentPlugin`), or gives the
server itself, as the `server` option.

The options hold what differs from the default:

```ts
import { SessionKeepAliveMode } from '@kinotic-ai/core'

new ApplicationLogin({
    // the API host, for a build tool whose variables ApplicationLogin does not read
    server: { host: 'acme--orders.apps-api.kinotic.io', port: 443, useSSL: true },
    // sign in to a tenant from a page that is not one of the tenant's sites
    tenantId: 'north',
    // what keeps the session alive: ACTIVITY (the default) expires it once unused for the server's
    // session timeout; CONNECTION keeps it alive for as long as a connection is open; NONE keeps
    // none alive
    sessionKeepAlive: SessionKeepAliveMode.CONNECTION
})
```

## Publishing services in the application's zone

```ts
import { appZone } from '@kinotic-ai/app-api'
import { Kinotic } from '@kinotic-ai/core'
import config from './.config/kinotic.config'

// before any @Publish class is instantiated
Kinotic.zonePrefix = appZone(config.organizationId, config.applicationId)
```

## The project's configuration

`.config/kinotic.config.ts` exports a `KinoticProjectConfig`, which the Kinotic CLI reads:

```ts
import type { KinoticProjectConfig } from '@kinotic-ai/app-api'

const config: KinoticProjectConfig = {
    organizationId: 'acme',
    applicationId: 'orders',
    projectId: 'orders-main',
    entitiesPaths: ['packages/domain/model'],
    generatedPath: 'packages/domain/repositories',
    fileExtensionForImports: '.js'
}

export default config
```

## License

Elastic License 2.0 with the Kinotic Additional Limitations.
