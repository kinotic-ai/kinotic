---
title: "Applications and Projects"
description: "Learn how to configure Kinotic applications and the projects that compose them."
canonical_url: "https://kinotic.ai/apps/application-structure/applications-and-projects"
---
# Applications and Projects

> Learn how to configure Kinotic applications and the projects that compose them.

An application is the deployable unit in Kinotic. Projects are the building blocks that make up an application. This page explains how to configure both.

## Applications

Every application has:

- **Name** -- A human-readable name (e.g., `Inventory App`).
- **Id** -- Derived from the name at creation: the slugified name, made of lowercase letters, digits, and single interior dashes (e.g., `inventory-app`). The id forms the final label of the application's [zone](https://kinotic.ai/platform/reference/cri-format), and joined to the organization id with `--` it forms the application's API host label, `<organizationId>--<applicationId>`. Each of its UIs' sites is `<applicationId>--<uiName>` under the organization's own subdomain of the sites domain, `<applicationId>--<uiName>.<organizationId>.kinotic.io`; that first label is held to 37 characters, which leaves a tenant's name room in front of it on a tenant's site (`<tenantId>--<applicationId>--<uiName>`, within DNS's 63), and the API host label to DNS's 63, so a name that leaves no room for a UI name, or whose API host label would exceed the limit under the organization's id, is rejected.
- **Description** -- A human-readable summary of what the application does.
- **Primary UI** -- The name of the UI whose site the application's browser flows return to, chosen on the application's Settings page, and set to the first UI a deployment publishes while none is chosen: OAuth consent opens its `/oauth/consent` page, and a sign-in an identity provider fails returns to its `/login` page with an `error` parameter. Until one is chosen, the application's OAuth authorization endpoint answers `400`. It must name a UI one of the application's projects has published; it stays set if that UI's deployment is later removed.
- **User Specific Experience** -- Whether the application offers its users the [User Specific Experience](https://kinotic.ai/apps/user-specific-experience), switched on the application's Settings page. Turning it on takes a [Kinotic Enterprise License](https://kinotic.ai/platform/enterprise-license) that turns `USER_SPECIFIC_EXPERIENCE` on.

Applications are created and managed through the Kinotic CLI and the Kinotic OS dashboard.

### Deleting an application

Deleting an application deletes everything Kinotic keeps for it. The delete runs as a job, listed with the organization's other runs under **Jobs** in the dashboard, whose tasks run in order:

1. **Close the application.** It is marked as being deleted, and so is each of its projects. A request made from then on to create a project, tenant, user, API client or sign-in provider in it fails with "is being deleted", as do saving the application, saving a named query or an entity definition in it and every write a [closed project](#deleting-a-project) refuses; its services no longer register, and its login answers `404`, so no one signs in or signs up. A request already under way when the application is closed can still complete, and what it creates after the job has passed that kind of record is left behind.
2. **Its projects.** Each project is deleted by the steps of [deleting a project](#deleting-a-project), as part of the same run.
3. **Its users, machines and delegates.** Every user of the application, with their sign-in methods and tokens, every API client created for it, and every delegate authorized in it. The connections they hold are ended.
4. **What the User Specific Experience keeps for its users:** their views with the saved versions of each, their conversations and their preferences, whether or not the application still offers the experience.
5. **Its invitations and sign-ups** that were not yet accepted, and its invitation email template.
6. **Its sign-in providers**, and those of its tenants: the OIDC configurations with their client secrets, and **Email and password**.
7. **Its tenants.**
8. **Named queries and entity definitions left with it**, with the data stored under each published one: those whose project no longer exists.
9. **Its service directory entries:** the services registered for it.
10. **Its workload records and logs:** the record of every workload that ran for it and has ended, such as a view's build, with the log lines the workload wrote.
11. **Its earlier job runs** that have ended, with their task records: its deployments, view builds and the deletes of its projects.
12. **The application** itself.

The run of the delete is the organization's record of it and stays under **Jobs**. A job run or workload still executing for the application when the job reaches it is left behind. The delete completes when the job does. A job that fails leaves the application closed, with whatever the job had not yet deleted, and its run under **Jobs** shows the task that failed; deleting the application again continues from there, and is the only thing a closed application takes. The dashboard marks a closed application **Deleting** in the applications list and on its overview. One delete job runs at a time for an application. An application created again under the same name starts with none of the above.

### Beta limits

While Kinotic Cloud is in beta, an organization can have at most two applications, and each
application can deploy at most one microservice across all of its projects. Creating a third
application fails, and so does a deployment whose commit would give its application a second
microservice; both failures say that the organization is on the free beta cloud and that
paid plans will let it scale beyond these limits once Kinotic Cloud launches. The portal shows either as a free beta
limit reached rather than as an error: the New application drawer explains the refusal in
place, and the failed deployment's banner on the project's pages and its application's
overview names the limit. A server enforces these limits only when
`kinotic.managementApi.betaLimits.maxApplicationsPerOrganization` and
`kinotic.managementApi.betaLimits.maxMicroservicesPerApplication` are set; a server that
leaves them unset has no such limits.

## Projects

A project is a directory with its own `package.json` and a `.config/kinotic.config.ts` configuration file. The CLI uses that config to understand how the project fits into the broader application.

### Deleting a project

Deleting a project deletes everything Kinotic keeps for it. Like deleting an application, it runs as a job listed under **Jobs**, whose tasks run in order:

1. **Close the project.** It is marked as being deleted. A request made from then on to save the project, to create, change or publish one of its entity definitions, to save its named queries, to run its migrations or to retry the initialization of its repository fails with "is being deleted", so a `kinotic sync` of the project is refused. A request already under way when the project is closed can still complete.
2. **Its deployment.** The removal is asked for and carried out in the background: its microservices and their VMs, its published UIs, its machine identities, its dependency inventory and vulnerability alerts, the services its microservices registered, and the records and logs of the workloads the deployment ran. A workload whose node cannot be reached is left with its logs, and goes with the [workload retention](https://kinotic.ai/platform/configuration#workload-retention) once its run has ended.
3. **Its named queries.**
4. **Its entity definitions**, with the data stored under each published one, and the history of the migrations applied to the project.
5. **Its service directory entries:** the services registered for it.
6. **Its earlier job runs** that have ended, with their task records: its deployments.
7. **Its repository**, when Kinotic hosts it, with the accounts it was read and written through.
8. **The project** itself.

A project's repository on GitHub is kept, since it is the organization's own; a repository Kinotic hosts for the project is deleted with it. The run of the delete stays under **Jobs** as the organization's record of it. The delete completes when the job does; a job that fails leaves the project closed, with whatever it had not yet deleted, and deleting the project again continues, which is the only thing a closed project takes. The dashboard marks a closed project **Deleting** in the project lists. One delete job runs at a time for a project. A project created again under the same name starts with no entity definitions, no data and no applied migrations, so its migrations run again.

A project is created only in an application that exists and is not being deleted.

### The `.config/kinotic.config.ts` File

Every project carries a `.config/kinotic.config.ts`, created when Kinotic OS provisions
the project repository. It is a TypeScript module exporting a `KinoticProjectConfig`, so
your editor type-checks it:

```ts
import type { KinoticProjectConfig } from '@kinotic-ai/app-api'

const config: KinoticProjectConfig = {
  organizationId: "my-org",
  applicationId: "my-app",
  projectId: "my-app-main",
  entitiesPaths: [
    {
      path: "packages/domain/model",
      repositoryPath: "packages/domain/repositories",
      mirrorFolderStructure: true
    }
  ],
  fileExtensionForImports: ".js",
  validate: false
}

export default config
```

The CLI reads the first `kinotic.config.*` file it finds in `.config`, so a `.js` or `.json` config
is loaded the same way.

#### Fields

<table>
<thead>
  <tr>
    <th>
      Field
    </th>
    
    <th>
      Description
    </th>
  </tr>
</thead>

<tbody>
  <tr>
    <td>
      <code>
        organizationId
      </code>
    </td>
    
    <td>
      <strong>
        Required.
      </strong>
      
       The id of the Kinotic organization this project belongs to.
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        applicationId
      </code>
    </td>
    
    <td>
      <strong>
        Required.
      </strong>
      
       The application id this project belongs to. Must match the application id registered with Kinotic OS: lowercase letters, digits, and interior dashes.
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        projectId
      </code>
    </td>
    
    <td>
      <strong>
        Required.
      </strong>
      
       The id of this project in Kinotic OS. Provisioned repositories carry the id of the project that created them; <code>
        kinotic sync
      </code>
      
       addresses this project and fails when it does not exist.
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        name
      </code>
    </td>
    
    <td>
      Optional project name. When omitted, the <code>
        name
      </code>
      
       from the project's <code>
        package.json
      </code>
      
       is used.
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        description
      </code>
    </td>
    
    <td>
      Optional project description. When omitted, the <code>
        description
      </code>
      
       from the project's <code>
        package.json
      </code>
      
       is used.
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        entitiesPaths
      </code>
    </td>
    
    <td>
      <strong>
        Required.
      </strong>
      
       An array whose entries are either a plain path string or an <code>
        EntitiesPathConfig
      </code>
      
       object with <code>
        path
      </code>
      
       (the directory containing entity definitions), <code>
        repositoryPath
      </code>
      
       (where the CLI writes generated repository classes), and <code>
        mirrorFolderStructure
      </code>
      
       (whether to replicate the entity directory structure in the output, default <code>
        true
      </code>
      
      ). The CLI scans these paths when you run <code>
        kinotic sync
      </code>
      
      .
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        servicesPaths
      </code>
    </td>
    
    <td>
      The directories the CLI scans for classes decorated with <code>
        @Publish
      </code>
      
      , the services the project serves. <code>
        kinotic generate
      </code>
      
       and <code>
        kinotic sync
      </code>
      
       write their definitions to <code>
        ServiceDefinitions.ts
      </code>
      
       under <code>
        generatedPath
      </code>
      
      , which the project imports so each service registers in the platform's service directory as it comes online.
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        generatedPath
      </code>
    </td>
    
    <td>
      The default output path for generated files, used for <code>
        entitiesPaths
      </code>
      
       entries that are plain strings and for the <code>
        ServiceDefinitions
      </code>
      
       module of <code>
        servicesPaths
      </code>
      
      . Ignored for <code>
        entitiesPaths
      </code>
      
       entries that use <code>
        EntitiesPathConfig
      </code>
      
      .
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        fileExtensionForImports
      </code>
    </td>
    
    <td>
      The extension the CLI writes on import paths in generated code. Defaults to <code>
        .js
      </code>
      
      .
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        validate
      </code>
    </td>
    
    <td>
      When true, generated repository classes validate data before sending it to the server.
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        allowedHosts
      </code>
    </td>
    
    <td>
      The destinations beyond the platform the project's microservices may reach: hostnames, which cover their subdomains, and public IPv4 addresses or CIDRs. Without it a microservice reaches only the platform. A deployment refuses an entry that is not on the public internet; see <a href="https://kinotic.ai/apps/deployment/push-to-deploy#network-access">
        Network access
      </a>
      
      .
    </td>
  </tr>
</tbody>
</table>

### Project Dependencies

Projects within the same application can depend on each other. For example, a microservice project might import entity types defined in a persistence project. These dependencies are managed through standard `package.json` -- you add the dependency just like any other Bun package.

```json
{
    "dependencies": {
        "@my-org/data": "workspace:*"
    }
}
```

When the application is deployed, the platform resolves these internal dependencies and ensures all projects are available to each other through the Service Directory.

## Deployable packages

When a push deploys a project (see [Push to Deploy](https://kinotic.ai/apps/deployment/push-to-deploy)), the
platform finds the packages it deploys by where they sit in the workspace:

- **Microservices** live directly under `packages/microservices`, one package each. A
microservice runs in a VM of its own from its `package.json` `main`, or `src/main.ts` when
it declares none.
- **UIs** live directly under `packages/ui`, one package each, and declare a `build` script
that writes `dist/index.html`. A package under `packages/ui` without a `build` script is a
library and is left alone.

A package's identity is the unscoped part of its `package.json` `name` (`@acme/admin` is
`admin`), which must be lowercase letters, digits, and interior dashes and unique among the
packages of its kind. The directory name never matters.

A UI's name also names its site, `<applicationId>--<uiName>.<organizationId>` under the sites
domain, so it must not contain `--`, and it belongs to one project of the application: a project publishing a
UI whose name another project of the application already published fails its deployment
until that UI's deployment is removed.

### The UI build contract

Every UI is built during the deployment with `bun run build`, and the build is handed its
application's API host, `<organizationId>--<applicationId>` under the platform's application
domain, as three variables:

<table>
<thead>
  <tr>
    <th>
      Variable
    </th>
    
    <th>
      Value
    </th>
    
    <th>
      What the UI does with it
    </th>
  </tr>
</thead>

<tbody>
  <tr>
    <td>
      <code>
        KINOTIC_HOST
      </code>
    </td>
    
    <td>
      e.g. <code>
        acme--orders.apps-api.kinotic.io
      </code>
    </td>
    
    <td>
      The host the UI connects to Kinotic on from a browser
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        KINOTIC_PORT
      </code>
    </td>
    
    <td>
      e.g. <code>
        443
      </code>
    </td>
    
    <td>
      Its port
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        KINOTIC_USE_SSL
      </code>
    </td>
    
    <td>
      <code>
        true
      </code>
      
       or <code>
        false
      </code>
    </td>
    
    <td>
      Whether to connect over TLS
    </td>
  </tr>
</tbody>
</table>

A build tool exposes a variable to the page only under its own prefix, so each of the three is
set under both of these, and the UI may use any framework its tool builds (React, Vue,
Svelte):

<table>
<thead>
  <tr>
    <th>
      Build tool
    </th>
    
    <th>
      Prefix
    </th>
    
    <th>
      Read in the page as
    </th>
  </tr>
</thead>

<tbody>
  <tr>
    <td>
      Vite
    </td>
    
    <td>
      <code>
        VITE_
      </code>
    </td>
    
    <td>
      <code>
        import.meta.env.VITE_KINOTIC_HOST
      </code>
    </td>
  </tr>
  
  <tr>
    <td>
      Rsbuild
    </td>
    
    <td>
      <code>
        PUBLIC_
      </code>
    </td>
    
    <td>
      <code>
        import.meta.env.PUBLIC_KINOTIC_HOST
      </code>
    </td>
  </tr>
</tbody>
</table>

`ApplicationLogin` of `@kinotic-ai/app-api` reads them under each prefix, so a UI that signs
its users in with it names no variable and needs no configuration of its build tool:

```ts
const login = new ApplicationLogin()
```

A UI with another build tool tells it to hand the variables to the page. `ApplicationLogin`
reads `process.env.PUBLIC_KINOTIC_HOST`, `process.env.PUBLIC_KINOTIC_PORT` and
`process.env.PUBLIC_KINOTIC_USE_SSL` by those expressions, so a tool that replaces them across
the bundle needs nothing else, as webpack does with
`new webpack.EnvironmentPlugin({ PUBLIC_KINOTIC_HOST: '', PUBLIC_KINOTIC_PORT: '', PUBLIC_KINOTIC_USE_SSL: '' })`.
Where a tool replaces them only in the UI's own files, the UI reads them there and gives the
address as `new ApplicationLogin({ server: { host, port, useSSL } })`.

A build that does not write `dist/index.html` fails the deployment naming the UI. Vite and
Rsbuild write there by default.

`dist` is published as it is, from the site's root: files under `assets/` carry a content
hash in their name and are cached for a year, everything else is never cached. Each site
also publishes the commit it serves as `version.json` next to its `index.html`, never
cached, as `{ "commitSha": "<commit>" }`. A publish replaces the previous commit's files;
a tab left open on the previous commit loads the new commit when it next reloads.

### Developing a UI locally

A UI served by its Vite dev server reaches a local app server through the dev server itself:
point the three variables at the dev server, and have it proxy the API to the app server under
your application's API host, so the page and its API share an origin and a session cookie:

```bash
# .env.development
VITE_KINOTIC_HOST=localhost
VITE_KINOTIC_PORT=5173
VITE_KINOTIC_USE_SSL=false
```

```ts
// vite.config.ts
const APP_API_HOST = 'acme--orders.apps-api.kinotic.localhost:58505'   // <organizationId>--<applicationId> under kinotic.domain.appApiBaseUrl

export default defineConfig({
    server: {
        port: 5173,
        proxy: {
            // REST under /api and the STOMP WebSocket at /api/v1
            '/api': { target: 'http://localhost:58505', headers: { host: APP_API_HOST }, ws: true },
        },
    },
})
```

The app server's `demonstration` profile admits a page on any `http://localhost` port as a UI of
every application; elsewhere an application's users sign in only from its published sites.

### A UI that bundles entity classes

The persistence decorators (`@Entity`, `@Id`, `@Query`, …) are standard TC39 decorators, which
Vite 8 copies into the bundle as it finds them and no browser parses. A UI that uses an entity or
repository class as a value adds the `kinoticDecorators()` plugin of `@kinotic-ai/persistence/vite`,
which compiles them, with `typescript` among the UI's `devDependencies`:

```ts
// vite.config.ts
import { kinoticDecorators } from '@kinotic-ai/persistence/vite'
import { defineConfig } from 'vite'

export default defineConfig({
    // first, ahead of a framework plugin such as vue()
    plugins: [kinoticDecorators()],
})
```

It compiles every `.ts` module outside `node_modules` that imports from
`@kinotic-ai/persistence`, with its own compiler options rather than the project's `tsconfig.json`,
and leaves the rest of the UI to Vite. A syntax error in such a module fails the build.

## Typical Setup

Most applications start with a single project created through Kinotic OS, which provisions a GitHub repository scaffolded as a Bun workspace mono repo: `packages/domain` (entity model and generated repositories), `packages/ui`, and a `.config/kinotic.config.ts` wired to the owning organization and application. The scaffold has no microservice: an application that needs one, to publish services, adds a package under `packages/microservices` (the scaffold's README shows its shape). Clone the provisioned repository and start building.

As the application grows, you can add additional projects for microservices, batch jobs, or frontends -- each with its own `.config/kinotic.config.ts` pointing to the same application identifier.


## Sitemap

See the full [sitemap](https://kinotic.ai/sitemap.md) for all pages.
