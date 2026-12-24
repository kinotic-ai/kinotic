# Kinotic OS MCP tool contracts

The kinotic-os server is a stateless streamable-HTTP MCP endpoint at `POST <server url>`
secured by OAuth 2.1. Behavior common to every tool:

- **Tool names are opaque hashes — never hardcode or invent one.** A tool's `name` is
  the base-36 XXH3-128 of `<zone>~<package>.<ServiceName>/<functionName>` (≤ 25 chars of
  `[0-9a-z]`), e.g.
  `management-api~org.kinotic.management.api.services.ProjectService/findById` hashes
  to something like `5nwldv2gqljeygvmd1ywjl2z7`. **Pick a tool by its description**:
  every description begins with the tool's title and a colon
  (`Application Service Count: Returns the number of entities available.`), and the
  titles used below are those prefixes. Match the whole prefix, service half included —
  a function inherited from the CRUD base (`Count`, `Find All`, `Save`, …) has the same
  text after the colon on every service, so only the prefix says whose applications,
  projects or tenants it reads. If the tools are deferred, search for the title's words
  (`Application Service Count`). A stale or invented name fails as a JSON-RPC protocol
  error (`-32602`, `Unknown tool: <name>`) — not as a tool result.
- **Results are raw JSON in a single text content block.** The tool result contains one
  `text` item whose text is the JSON serialization of the service's return value — parse
  it. An empty list result is the literal text `[]`, and a `null` result is the literal
  text `null`.
- **Read a tool's arguments before you call it.** Read the description of every argument in
  the tool's input schema, and of the fields inside it, and send everything they ask for: a
  description can ask for a value that `required` does not list. **Every tool's arguments**
  below shows a valid call of each tool. A `pageable` is
  `{"pageNumber": 0, "pageSize": 20}` for the first page; a `pageSize` on its own is refused
  (`Pageable must have either a cursor or pageNumber`), and so is a `pageNumber` together
  with a `cursor`. When a call is refused, read the arguments again and correct the call
  before reporting that something cannot be done.
- **Unknown argument keys fail the call** with `isError: true`
  (`Received argument '<key>' which matches no parameter of <function>`). Send exactly
  the argument names documented below.
- **Service errors arrive as `isError: true`** with the exception message as text
  content. Match on the message substrings documented below.
- **Every tool carries an `annotations` block** with all four hints written explicitly
  (`readOnlyHint`, `destructiveHint`, `idempotentHint`, `openWorldHint`). Treat
  `destructiveHint: true` (`… Save`, `… Delete By Id`, their `Sync` twins,
  `Application Service Start Delete`, `Project Service Move Repository To Git Hub`) as
  never-call-speculatively. `openWorldHint` is `false` on everything except
  `Project Service Retry Repo Initialization` and `… Move Repository To Git Hub`, which reach
  the repository host.
- Authenticated users act as their Kinotic **organization**, so the tools below operate
  on that organization's applications and projects.

## The full tool surface

These services carry a type-level `@McpTool`, so **every** function on them is a tool:

| Title prefix | Service |
|---|---|
| `Application Service` | The organization's applications |
| `Project Service` | Projects, their Git repositories, deployments, deployment history and SBOM (`… Find Package Versions`, `… Find Deployment`, `… Find Deployment History`, `… Find All Deployment History`, `… Find Dependencies`) |
| `Project Repo Credential Service` | Tokens for writing a project's repository |
| `Tenant Service` | The tenants of the organization's applications |
| `Owned Oidc Configuration Service` | The organization's own OIDC sign-in providers (`… Find All`, `… Find Managed Providers`, `… Find By Id`, `… Find Callback Url`, `… Save`, `… Delete Client Secret`, `… Copy`, `… Delete By Id`) |
| `Alert Service` | What needs attention in the organization's applications and projects: vulnerable dependencies and failing microservices, their unacknowledged count and acknowledgement |
| `Organization Feature Flag Service` | Switches that turn a feature on or off for the organization, one of its applications or one tenant |
| `Owned Password Configuration Service` | The organization's email-and-password sign-in configurations (`… Find All`, `… Save`, `… Delete By Id`) |

Four more services expose a subset of their functions:

| Title | Purpose |
|---|---|
| `Microservice Deployment Service Find All For Project` / `… Find History` / `… Restart` | A project's microservice deployments, their history, and a restart in a fresh VM |
| `Ui Deployment Service Find All For Project` / `… Find All For Application` / `… Find History` | A project's or an application's UI deployments and their history |
| `Job Monitoring Service Find Job Runs` / `… Find Job Run` / `… Find Tasks` | The organization's job runs, such as a project's deployment runs, and the steps of a run |
| `Log Service Find Workload Log` | One workload's log for its run, as plain lines |

Removing a microservice or UI deployment is not a tool: it stays with the console. The
`deploying` skill documents what these return.

`Application Service` and `Project Service` also expose the functions they inherit from the CRUD hierarchy:

| Inherited from | Tools |
|---|---|
| `CrudService` | `… Save`, `… Save Sync`, `… Find By Id`, `… Count`, `… Delete By Id`, `… Delete By Id Sync`, `… Find All`, `… Search`, `… Sync Index` |
| `IdentifiableCrudService` | `… Create`, `… Create Sync` |
| `ApplicationScopedCrudService` (Project Service) | `… Count For Application`, `… Find All For Application` |

`Tenant Service` inherits nothing: a tenant id is unique within its application, not the
organization, so every one of its tools names the application.

`Application Service Count` answers how many applications the organization has, and
`Application Service Find All` lists them a page at a time. `Project Service Find All For
Application` lists an application's projects. Stick to the
documented tools for the onboarding workflow, and never call a destructive tool unless
the user explicitly asks for that exact operation:

- `Application Service Delete By Id` deletes **everything Kinotic keeps for the
  application**, and nothing guards it: every project, as the next item describes, and
  the application's users, machines, sign-in providers and tenants.
- `Project Service Delete By Id` deletes **everything Kinotic keeps for the project**, its
  **entity definitions with all the data stored under them** included. Its deployment's
  worker removes every one of its microservice deployments (stopping each VM and deleting
  its machine identity) and UI deployments (taking each site down and deleting its files),
  then stops the deployment's own workloads, removes the sync machine identity and deletes
  the deployment and SBOM records. The job only asks for this removal, which finishes in the
  background and may outlast the call.

Neither delete can be undone. A project's repository on GitHub is kept; one on the system's
Gitea is deleted with the project. Each runs as a job listed
under **Jobs** in the portal, and the call answers when the job has finished. While it
runs, and after one that failed, a call that would add to the application or project or
change it fails with `is being deleted`. Never retry such a call or work around it: tell
the user, and that deleting again continues a delete that failed. `Application Service Start
Delete` starts the same job and answers at once with its run (`JobRun`), or `null` when there is no
such application; follow the run with `Job Monitoring Service Find Job Run`.

## Every tool's arguments

Send exactly these keys, inside one JSON object, and no others. Every argument is required
unless it is marked *optional*; leave an optional one out, never send it as `null`, for what is
described beside it. Where a value is `{"pageNumber": 0, "pageSize": 20}` it is the first page:
raise `pageNumber` for the next, and never send a `pageSize` alone. The sections after this one describe the tools the
skills use in full.

| Tool | Arguments |
|---|---|
| `Application Service Create Application If Not Exist` | `{"name": "Inventory App", "description": "Tracks warehouse inventory", "tenantManagement": "SYSTEM"}`; `tenantManagement` is described below |
| `Application Service Get Login Methods` | `{"applicationId": "inventory-app"}` |
| `Application Service Save Password Login` | `{"applicationId": "inventory-app", "signUp": true}` |
| `Application Service Create Managed Login Provider If Not Exist` | `{"applicationId": "inventory-app", "provider": "google", "signUp": true}` |
| `Application Service Start Delete` | `{"id": "inventory-app"}` |
| `Project Service Get Repository Host` / `… Find Repository Hosts` | `{}` |
| `Project Service Create Project If Not Exist` | `{"project": {…}}`, the project as shown below |
| `Project Service Find All For Application` | `{"applicationId": "inventory-app", "pageable": {"pageNumber": 0, "pageSize": 20}}` |
| `Project Service Count For Application` | `{"applicationId": "inventory-app"}` |
| `Project Service Find by GitHub Repo` | `{"repoFullName": "acme-gh-org/inventory-app-main"}` |
| `Project Service Find Deployment` / `… Find Dependencies` / `… Find Package Versions` / `… Retry Repo Initialization` / `… Move Repository To Git Hub` | `{"projectId": "inventory-app-main"}` |
| `Project Service Find Deployment History` | `{"projectId": "inventory-app-main", "pageable": {"pageNumber": 0, "pageSize": 20}}` |
| `Project Service Find All Deployment History` | `{"kinds": ["STATUS_CHANGED"], "pageable": {"pageNumber": 0, "pageSize": 20}}`; `kinds` names at least one of `CONDITION_SET`, `CONDITION_CLEARED`, `STATUS_CHANGED`, `DESIRED_UPDATED`, `DESIRED_RENEWED`, `OBSERVED_REPORTED`, `DELETION_REQUESTED` |
| `Application Service` and `Project Service` `… Find By Id` / `… Delete By Id` / `… Delete By Id Sync` | `{"id": "inventory-app"}` |
| `Application Service` and `Project Service` `… Find All` | `{"pageable": {"pageNumber": 0, "pageSize": 20}}` |
| `Application Service` and `Project Service` `… Search` | `{"searchText": "inventory", "pageable": {"pageNumber": 0, "pageSize": 20}}` |
| `Application Service` and `Project Service` `… Save` / `… Save Sync` / `… Create` / `… Create Sync` | `{"entity": {…}}`, the whole application or project; a save replaces what is stored, so a field left out is lost |
| `Application Service` and `Project Service` `… Count` / `… Sync Index` | `{}` |
| `Tenant Service Create Tenant If Not Exist` | `{"applicationId": "inventory-app", "name": "Globex", "description": "The Globex warehouse"}` |
| `Tenant Service Find By Id` / `… Delete By Id` | `{"applicationId": "inventory-app", "tenantId": "globex"}` |
| `Tenant Service Count For Application` | `{"applicationId": "inventory-app"}` |
| `Tenant Service Find All For Application` | `{"applicationId": "inventory-app", "pageable": {"pageNumber": 0, "pageSize": 20}}` |
| `Tenant Service Find For Application By Prefix` | `{"applicationId": "inventory-app", "prefix": "glo", "pageable": {"pageNumber": 0, "pageSize": 20}}` |
| `Microservice Deployment Service Find All For Project` | `{"projectId": "inventory-app-main"}` |
| `Microservice Deployment Service Restart` | `{"deploymentId": "<id of the microservice deployment>"}` |
| `Microservice Deployment Service Find History` / `Ui Deployment Service Find History` | `{"deploymentId": "<id of the deployment>", "pageable": {"pageNumber": 0, "pageSize": 20}}` |
| `Ui Deployment Service Find All For Project` | `{"projectId": "inventory-app-main"}` |
| `Ui Deployment Service Find All For Application` | `{"applicationId": "inventory-app"}` |
| `Job Monitoring Service Find Job Runs` | `{"filter": {"projectId": "inventory-app-main"}, "pageable": {"pageNumber": 0, "pageSize": 20}}`; `filter` takes any of `applicationId`, `projectId`, `status` and `startedSince`, and `{}` matches every run |
| `Job Monitoring Service Find Job Run` | `{"jobRunId": "<id of the run>"}` |
| `Job Monitoring Service Find Tasks` | `{"jobRunId": "<id of the run>", "pageable": {"pageNumber": 0, "pageSize": 20}}` |
| `Log Service Find Workload Log` | `{"workloadId": "wl-…", "limit": 200}`; `limit` is 1 to 500; `before` *optional*, the previous page's `before`, left out for the run's last lines |
| `Project Repo Credential Service Issue Write Token` | `{"projectId": "inventory-app-main"}` |
| `Alert Service Find Vulnerabilities Most Severe First` | `{"projectId": "inventory-app-main"}` |
| `Alert Service Find All` | `{"types": [], "pageable": {"pageNumber": 0, "pageSize": 20}}` |
| `Alert Service Find All For Application` | `{"applicationId": "inventory-app", "types": [], "pageable": {"pageNumber": 0, "pageSize": 20}}` |
| `Alert Service Find All For Project` | `{"projectId": "inventory-app-main", "types": [], "pageable": {"pageNumber": 0, "pageSize": 20}}` |
| `Alert Service Count Unacknowledged` | `{"types": []}` |
| `Alert Service Count Unacknowledged For Application` | `{"applicationId": "inventory-app", "types": []}` |
| `Alert Service Count Unacknowledged For Project` | `{"projectId": "inventory-app-main", "types": []}` |
| `Alert Service Acknowledge` | `{"alertId": "<id of the alert>"}` |
| `Owned Oidc Configuration Service Find Managed Providers` | `{}` |
| `Owned Oidc Configuration Service Find All` / `Owned Password Configuration Service Find All` | `{"pageable": {"pageNumber": 0, "pageSize": 20}}` |
| `Owned Oidc Configuration Service Find By Id` / `… Find Callback Url` / `… Delete Client Secret` / `… Delete By Id` | `{"id": "<id of the configuration>"}` |
| `Owned Oidc Configuration Service Save` | `{"configuration": {…}}`, the configuration as shown below; `clientSecret` *optional* |
| `Owned Oidc Configuration Service Copy` | `{"sourceId": "<id of the configuration>", "applicationId": "inventory-app"}`; `applicationId` *optional*, left out for the organization's own login |
| `Owned Password Configuration Service Save` | `{"configuration": {…}}`, the configuration as shown below |
| `Owned Password Configuration Service Delete By Id` | `{"id": "<id of the configuration>"}` |
| `Organization Feature Flag Service Find All` | `{"pageable": {"pageNumber": 0, "pageSize": 20}}` |
| `Organization Feature Flag Service Is Enabled` | `{"name": "checkout.newFlow", "applicationId": "inventory-app", "tenantId": "globex"}`; `applicationId` and `tenantId` *optional*, left out for the organization's or the application's own scope |
| `Organization Feature Flag Service Find All Enabled` | `{"applicationId": "inventory-app", "tenantId": "globex"}`; both *optional*, as above |
| `Organization Feature Flag Service Save` | `{"flag": {"name": "checkout.newFlow", "enabled": true, "applicationId": "inventory-app"}}` |
| `Organization Feature Flag Service Delete By Id` | `{"id": "<id of the flag>"}` |

## ApplicationService

Qualified name: `management-api~org.kinotic.management.api.services.ApplicationService`

### `Application Service Create Application If Not Exist`

Creates an application, or returns the existing one whose id matches the slugified name.
Idempotent.

Arguments:

```json
{ "name": "Inventory App", "description": "Tracks warehouse inventory", "tenantManagement": "SYSTEM" }
```

Any human-readable `name` works — the server slugifies it into the id (lowercase
letters, digits, interior dashes). It fails when the name is blank, slugifies to
nothing (all punctuation), slugifies to the platform-reserved id `system-api`, or is too
long: the id must leave room for a UI name in the sites' hostname labels, so an id over 34
characters is refused with a message ending `shorten the application name`.

It also fails when the application would be new and the organization already has as many
applications as the server allows. Kinotic Cloud's beta allows two; the message reads
`Your organization already has 2 applications, the most it can have. …` and goes on to say
`You're on the free Kinotic beta cloud. Paid plans at launch will let you scale beyond these
limits.` Match on `Kinotic beta cloud`: any tool or deployment failure carrying
it is a beta limit, which the create-app skill's **Beta limits** section says how to explain.
Calling it again with an existing application's name still returns that application.

`tenantManagement` decides who creates the application's tenants:

| Value | Meaning |
|---|---|
| `SYSTEM` | Every user gets a tenant of their own when the user is created, and the rows the user writes to a `SHARED` entity are isolated in it. The application's sign-up, when turned on, admits new people at its own login |
| `TENANT_ADMINISTRATORS` | The organization creates each tenant, and every user of the application belongs to the tenant it was added to or signed up into through the tenant's own sign-in provider |

The create-app workflow creates every new application with `SYSTEM`; see the entities-and-persistence skill for
the entity side that must agree.

It applies **only when the application is created**. An idempotent call that returns an
existing application returns it with the `tenantManagement` it already had; the argument
is ignored. Changing it afterwards is a portal action (Application → Settings →
**Tenants**), and `SYSTEM` only assigns tenants to users created from then on, so it is
settled before the application has users. `Application Service Save` can also write it,
but it replaces the whole document and is `destructiveHint: true`; prefer the portal.

Result (Application):

```json
{
  "id": "inventory-app",
  "organizationId": "acme",
  "name": "Inventory App",
  "description": "Tracks warehouse inventory",
  "tenantManagement": "SYSTEM",
  "primaryUiId": null,
  "primaryUiUrl": null,
  "updated": "2026-07-29T00:00:00.000Z"
}
```

The create-app workflow always passes `SYSTEM`. A
result with the other value means the application already existed with it; tell the user
before continuing.

`id` is the server-minted slug of `name`. `organizationId` is derived from the
authenticated user — pass both into project creation. `primaryUiId` and `primaryUiUrl` name
the first UI the application published, once it has one.

### `Application Service Get Login Methods`

Read-only. Returns the sign-in methods the application's login offers, in the order to
present them (used by the create-app skill's **Sign-in providers** to check what is set up,
and by the frontend skill when wiring the login and sign-up pages): a
`PASSWORD` entry for the email and password form while the application has the **Email and
password** provider, and an `OIDC` entry per provider button. `signUp` is true for a method
new people may sign up through. Fails when the id does not name an application in the
caller's organization.

Arguments:

```json
{ "applicationId": "inventory-app" }
```

Result (a list of ApplicationLoginProvider):

```json
[
  { "configurationId": "my-org:inventory-app", "type": "PASSWORD", "name": "Email and password", "provider": null, "signUp": true },
  { "configurationId": "…", "type": "OIDC", "name": "Google", "provider": "google", "signUp": false }
]
```

### `Application Service Save Password Login`

`destructiveHint: true`, since it replaces the login's existing email and password sign-in.
Makes the application's login take an email and a password:

```json
{ "applicationId": "inventory-app", "signUp": true }
```

`signUp` lets new people sign up with an email and a password, verified by an emailed link.
It fails unless the application's `tenantManagement` is `SYSTEM`, with a message starting
`Sign-up with an email and a password needs the system to manage the application's tenants`.
The result is the saved `PasswordConfiguration` (`enabled`, `createUserOnSignIn`).

### `Application Service Create Managed Login Provider If Not Exist`

Idempotent. Adds a provider that signs in through Kinotic's own registration, so it needs no
setup:

```json
{ "applicationId": "inventory-app", "provider": "google", "signUp": true }
```

`provider` is one of the kinds `Owned Oidc Configuration Service Find Managed Providers`
lists. The new provider is enabled and named as Kinotic's registration is (Google,
Microsoft). An application that already has a provider of that kind gets it back unchanged,
whichever registration it uses and whether enabled or not. `signUp` signs new people up on
their first sign-in, only while the application's `tenantManagement` is `SYSTEM`. It fails
with `Kinotic manages no sign-in with <kind>; use the application's own credentials` for any
other kind. The result is the `ApplicationOidcConfiguration`.

## OwnedOidcConfigurationService and OwnedPasswordConfigurationService

Qualified names: `management-api~org.kinotic.management.api.services.security.OwnedOidcConfigurationService`
and `management-api~org.kinotic.management.api.services.security.OwnedPasswordConfigurationService`.
The organization's sign-in providers, for its own login, its applications' and its tenants'.
For an application's login, the create-app skill's **Sign-in providers** section uses the two
`Application Service` tools above, and these saves only on a server that predates them.

### `Owned Oidc Configuration Service Find Managed Providers`

Read-only, no arguments. The provider kinds an application's provider can sign in through
Kinotic's own registration with, which needs no client of the organization's own:

```json
["google", "azure-ad"]
```

The list is the server's: a local Kinotic usually has none.

### `Owned Oidc Configuration Service Save`

`destructiveHint: true`. Saves an OIDC provider, new when `configuration` has no `id`.
For an application's login, `type` is `APPLICATION`:

```json
{
  "configuration": {
    "type": "APPLICATION",
    "applicationId": "inventory-app",
    "name": "Google",
    "provider": "google",
    "clientRegistrationType": "MANAGED",
    "enabled": true,
    "createUserOnSignIn": true
  }
}
```

- `type` is always sent. The tool's input schema lists only the fields every provider has;
  `applicationId` and `clientRegistrationType`, which an application's provider adds, are sent
  all the same.
- `name` is what the login's button shows; `provider` the kind's key.
- `clientRegistrationType` `MANAGED` signs in through Kinotic's registration and needs no
  `clientId`, `providerAccount` or secret; the kind must be one `… Find Managed Providers`
  lists, else the save fails with `Kinotic manages no sign-in with <kind>; use the
  application's own credentials`. `OWN` needs the client id, the account at the provider
  for Microsoft and Okta, and the secret; that setup is the user's, in the portal (the
  application's **Settings → Sign-in providers** tab), so a secret never passes through the
  conversation.
- `createUserOnSignIn` signs new people up on their first sign-in, only while the
  application's `tenantManagement` is `SYSTEM`; under `TENANT_ADMINISTRATORS` it signs no
  one up at the application's login, so leave it `false` there.
- The result is the provider as saved, with its `id`. A provider keeps its `provider` kind:
  to offer another kind, save another configuration. Each save adds one when it has no
  `id`, so check `Application Service Get Login Methods` first rather than saving twice.

### `Owned Password Configuration Service Save`

`destructiveHint: true`. Saves the email and password sign-in of one login, replacing that
login's existing one. For an application's own login:

```json
{ "configuration": { "applicationId": "inventory-app", "enabled": true, "createUserOnSignIn": true } }
```

`enabled` decides whether the login takes a password, and `createUserOnSignIn` whether new
people may sign up with one. The latter fails unless the application's `tenantManagement`
is `SYSTEM`, with a message starting `Sign-up with an email and a password needs the system
to manage the application's tenants`.

## ProjectService

Qualified name: `management-api~org.kinotic.management.api.services.ProjectService`

### `Project Service Get Repository Host`

Read-only, no arguments. Where the **next** project the organization creates gets its
repository:

```json
{ "type": "GITHUB", "webBaseUrl": "https://github.com" }
```

`type` is `GITHUB` once the organization has linked GitHub. Until then it is `GITEA`, the
system's own Git server, which needs no linking, where the server runs one, as a local Kinotic
does, and `GITHUB` where it does not, so GitHub has to be linked before a project is created.
A GitHub repository's web page is `webBaseUrl` + `/` + its `repoFullName`; `webBaseUrl` is
null for `GITEA`, whose repositories have no web page to link to. An existing project's host
is its own `repoHost`.

### `Project Service Create Project If Not Exist`

Creates a project and provisions its repository from the Kinotic template on the repository
host — on GitHub through the organization's GitHub App installation. Nothing is deployed
until the first push. Returns the existing project unchanged if one with the same id
exists. Idempotent.

The single argument key is exactly `project`:

```json
{
  "project": {
    "id": "inventory-app-main",
    "applicationId": "inventory-app",
    "organizationId": "acme",
    "name": "Inventory App",
    "description": "Tracks warehouse inventory",
    "repoPrivate": true,
    "sourceOfTruth": "TYPESCRIPT"
  }
}
```

- `applicationId` and `name` are required. A supplied `id` is used as given; left unset
  the server derives `<applicationId>-<slugified name>` (`inventory-app-inventory-app`).
  Pass `<applicationId>-main` so an application's default project is its `main` project.
- Default `name` to the application's name. It is what people see, and does not affect the
  repository, which is named after the project's **id**.
- `organizationId` must match the authenticated organization. Missing or mismatched
  values fail before repository provisioning with `Cannot create a project of
  organization '<x>' while authenticated as organization '<y>'` (a missing value is
  rendered as `null`). Take it from the Application result. Correct the value and retry;
  this validation failure creates no repository.
- The repository is named after the project's **id** (truncated to 100 chars), created under
  the account holding the GitHub App installation, or on Gitea under the organization's id —
  record `repoFullName` from the result rather than deriving it.
- `sourceOfTruth` accepts only `"TYPESCRIPT"` today (it is not validated server-side).
- `repoPrivate` controls the repository's visibility at creation.

Result (Project) — fields beyond the input:

```json
{
  "id": "inventory-app-main",
  "repoFullName": "acme-gh-org/inventory-app-main",
  "repoId": 123456789,
  "repoDefaultBranch": "main",
  "repoConnectionStatus": "CONNECTED",
  "updated": "2026-07-29T00:00:00.000Z"
}
```

`repoConnectionStatus` values:

| Status | Meaning | Action |
|---|---|---|
| `CONNECTED` | Repo provisioned and baseline committed | Proceed |
| `INITIALIZATION_FAILED` | Repo exists but the baseline commit failed | Call `Project Service Retry Repo Initialization` |
| `DISCONNECTED` | GitHub revoked the system's access to the repo | User must re-link in the portal |

Errors:

- `"GitHub is not linked for this organization. Link GitHub before creating a project."`
  (only on a
  server that runs no Gitea) — the organization has no GitHub App installation. The user links GitHub in the
  Kinotic OS portal (Organization settings → Integrations → GitHub → Link GitHub), then
  the same call is re-run.
- `"A repository named '<name>' already exists in the GitHub account '<owner>' …"` — the
  project's id is taken on GitHub by a repository that is not this project's (one of the
  account's own, or one left by an earlier failed creation or by a deleted project).
  Establish ownership and impact first. Leave the repository intact and choose a different
  project **id** with the user; another name with the same id collides again. Never delete a
  conflicting repository yourself.
- `"Project for id <id> already exists"` — the id is taken by a project that did not match
  the lookup; report it to the user.

### `Project Service Retry Repo Initialization`

Re-runs repository initialization for a project left in `INITIALIZATION_FAILED`.
Succeeds with the project marked `CONNECTED` once the baseline is committed; the write
is read-your-write consistent, so the returned project reflects the outcome.

Arguments:

```json
{ "projectId": "inventory-app-main" }
```

Errors:

- `"projectId must not be blank"`
- `"Project for id <projectId> does not exist"`
- `"Project <projectId> is not awaiting initialization retry (status <status>)"` — the
  project is not in `INITIALIZATION_FAILED`; never call this tool speculatively.
- `"Project repoId must be set to reinitialize"` (likewise `repoFullName` /
  `repoDefaultBranch`; a `GITEA` host checks only the last two) — provisioning never got
  far enough for a retry. Report the incomplete repository binding to the user for
  operator repair. Re-running creation returns the existing project unchanged; never
  delete the project or guess replacement repository fields to work around it.
- `"GitHub is not linked for this organization. …"` — the installation disappeared
  between create and retry; back to GitHub linking.

### `Project Service Find Deployment`

Read-only. Returns the project's deployment record — where its code is running, the
artifacts of the synced commit, and what the deployment should be beside what it is — or
`null` when the project has never been deployed. This is how a push is verified; see the
`deploying` skill for the whole workflow.

Arguments:

```json
{ "projectId": "inventory-app-main" }
```

Result (ProjectDeployment), `id` always equal to the project id:

```json
{
  "id": "inventory-app-main",
  "organizationId": "acme",
  "applicationId": "inventory-app",
  "nodeId": "node-1",
  "hostDir": "<node workload data dir>/projects/inventory-app-main",
  "syncWorkloadId": "wl-…",
  "uiPublishWorkloadId": "wl-…",
  "sbomWorkloadId": null,
  "syncMachineIdentityId": "…",
  "artifacts": {
    "commitSha": "9f2c1ab…",
    "microservices": [{ "name": "main", "dir": "packages/microservices/main", "entry": "src/main.ts" }],
    "uis": [{ "name": "admin", "dir": "packages/ui/admin" }],
    "dependencyHash": "…"
  },
  "sbomGenerated": true,
  "lastJobRunId": "…",
  "failureMessage": null,
  "state": {
    "desired": { "phase": "RUNNING", "commitSha": "9f2c1ab…" },
    "observed": { "phase": "RUNNING", "commitSha": "9f2c1ab…" },
    "generation": 3,
    "desiredAt": 1785000000000,
    "observedGeneration": 3,
    "reconciled": true,
    "conditions": [],
    "parent": null,
    "dirty": false,
    "dirtyAt": 0,
    "unrecorded": {},
    "deletionRequested": null
  },
  "created": "2026-07-29T00:00:00.000Z",
  "updated": "2026-07-29T00:00:00.000Z"
}
```

`state.desired` is the commit the last default-branch push asked for, always with the phase
`RUNNING`. `state.observed.phase` is `DEPLOYING` (a job runs; `observed.commitSha` is the
previous successful deployment), `RUNNING` (`observed.commitSha` is live) or `FAILED` (`failureMessage`
carries the reason; the retained `observed.commitSha` may differ from what individual
microservices or UIs already serve). A successful deployment is confirmed when `observed`
is `RUNNING` at the pushed commit; inspect individual records after a partial failure.
Errors with `"projectId must not be blank"`.

### `Project Service Find Deployment History`

Read-only. `{"projectId": "inventory-app-main", "pageable": {"pageNumber": 0, "pageSize": 20}}`
returns a page of ledger entries (`WatchEvent`)
of what happened to the project's deployment and to the deployment jobs, build VMs,
microservice deployments and UI deployments it made, newest first, with what caused each;
empty when the project has never been deployed.

### `Project Service Find Dependencies`

Read-only. `{"projectId": "inventory-app-main"}` returns the project's SBOM — every package version its
`bun.lock` installs and which depends on which — or `null` while the project has no SBOM of
the dependencies its last sync reported (`sbomGenerated` on the deployment record says
whether it does).

### `Project Service Find Package Versions`

Read-only. `{"projectId": "inventory-app-main"}` returns every npm package the project's
`package.json` files ask for, each with the `path` of the file, its `name`, the version
`requested` and the `newest` one. After them come the `@kinotic-ai/*` packages the project does
not ask for, with only `name` and `newest`. `references/package-updates.md` says what to do with
them.

### `Project Service Move Repository To Git Hub`

`destructiveHint: true`; call it only when the user asks to move the repository. Moves a project's
repository from the system's Gitea to the GitHub account the organization linked, with every branch
and tag, and deletes the one on Gitea. The project then deploys from GitHub, so point the clone at
it: call `Project Repo Credential Service Issue Write Token` again and set the remote to the `cloneUrl`
it answers (`git remote set-url origin <cloneUrl>`), never putting the token in the URL. Fails when
the repository is not on Gitea or GitHub is not linked.

```json
{ "projectId": "inventory-app-main" }
```

### `Project Service Find by GitHub Repo`

Read-only. Looks up projects in the caller's organization whose backing repository, on
either host, has the given `owner/repo` full name (function `findByRepoFullName`). Returns `[]` when none
match.

Arguments:

```json
{ "repoFullName": "acme-gh-org/inventory-app-main" }
```

## JobMonitoringService and LogService

A deployment is a job run; these tools read it the way the portal's Jobs page does. The
`deploying` skill's "When a deployment fails" puts them in order.

### `Job Monitoring Service Find Tasks`

Read-only. `{"jobRunId": "<lastJobRunId>", "pageable": {"pageNumber": 0, "pageSize": 20}}`
returns a page of the run's steps (`TaskRecord`), each with
`taskPath`, `description`, `status` (`PENDING`, `RUNNING`, `COMPLETED` or `FAILED`),
`error` when it failed, `started`, and `view`, what the step showed. A step that ran a VM
shows it as:

```json
{ "kind": "workloadLog", "data": { "workloadId": "wl-…" } }
```

A step still running when the run failed or was cancelled has the `status` `CANCELLED`.

The SBOM step's `kind` is `sbomGeneration`, with `workloadId` and `generated`. Fails when
the run does not exist or belongs to another organization.

`Job Monitoring Service Find Job Runs` with
`{"filter": {"projectId": "inventory-app-main"}, "pageable": {"pageNumber": 0, "pageSize": 20}}`
lists runs (`JobRun`: `id`, `name`, `status`, `error`, `started`, `finished`), and
`… Find Job Run` with `{"jobRunId": "<id of the run>"}` reads one.

### `Log Service Find Workload Log`

Read-only. Reads one workload's log for the run it made.

Arguments: `limit` is 1 to 500. Leave `before` out for the first page, and send the page's `before`
to read further back.

```json
{ "workloadId": "wl-…", "limit": 200 }
```

Result (WorkloadLogPage):

```json
{
  "lines": [
    { "timestamp": "2026-07-29T00:00:01.123Z", "stream": "STDERR", "text": "error TS2322: …" }
  ],
  "before": "1785283201123456789"
}
```

The lines come oldest first, and the first page holds the run's last lines. `stream` is
`STDOUT`, `STDERR` or null when the node does not record it. `text` has no terminal styling
and is cut to 2,000 characters. Pass `before` back to read the lines before the page; it is
null once the page reaches the start of the run. A workload's log is kept for 7 days after
its run ended. Fails with `Access denied` for a workload of another organization, or for one
that does not exist or is no longer kept.

## ProjectRepoCredentialService

Qualified name: `management-api~org.kinotic.management.api.services.github.ProjectRepoCredentialService`

### `Project Repo Credential Service Issue Write Token`

Issues a token that may write the project's repository — commits, branches and tags — on
either repository host. A push to the default branch deploys the project.

Arguments:

```json
{ "projectId": "inventory-app-main" }
```

Result (ProjectRepoToken):

```json
{
  "token": "…",
  "expiresAt": "2026-07-29T01:00:00.000Z",
  "cloneUrl": "https://github.com/acme-gh-org/inventory-app-main.git",
  "defaultBranch": "main"
}
```

The token is good for an hour. Git presents it over HTTP as the password of the user
`x-access-token`; the `create-app` skill's Step 3 shows the clone and the push. Request a
fresh token for each push. Errors with `"projectId is required"`, with a message starting
`Project <projectId> of organization <organizationId> has no` when the project is not one
of the caller's organization's or has no repository, and on GitHub with
`"GitHub install for organization <organizationId> no longer exists"` when the installation
was removed — back to GitHub linking.

## AlertService

Qualified name: `management-api~org.kinotic.management.api.services.AlertService`

What needs a member's attention in the organization's applications and projects. All calls are
scoped to the authenticated organization. Select tools by their description's full title prefix,
as for the other services; their arguments are in **Every tool's arguments** above.

| Title | Result |
|---|---|
| `Alert Service Find Vulnerabilities Most Severe First` | A project's vulnerability alerts, most severe first; `[]` when it has none |
| `Alert Service Find All` / `… Find All For Application` / `… Find All For Project` | A page of alerts of the organization, an application or a project |
| `Alert Service Count Unacknowledged` / `… For Application` / `… For Project` | How many alerts nobody has acknowledged |
| `Alert Service Acknowledge` | `null`; marks the alert as seen, idempotently |

`types` is always sent, and `[]` means every type: `VULNERABILITY` (an advisory affects a
package of the project's SBOM) or `MICROSERVICE_FAILING` (a microservice's deployment failed or
its VM keeps exiting).

An alert has `id`, `type`, `organizationId`, `applicationId`, `projectId`, `created` and
`acknowledged`. A `MICROSERVICE_FAILING` alert has the microservice deployment's id as its
`subjectId` and what went wrong as its `reason`. A `VULNERABILITY` alert has a `finding` with
`advisoryId`, `aliases` (including CVEs where known), `summary`, `type` (`VULNERABILITY` or
`MALICIOUS`), `severity`, and `packages`. Each affected package has `purl` (with its installed
version) and `fixedIn` (null when no fix is known). Severity is `CRITICAL`, `HIGH`, `MODERATE`,
`LOW` or `UNKNOWN`.

Acknowledging an alert does not remove it or fix what it reports. Vulnerability findings are
informational, not deployment gates. An empty list does not prove a successful scan: scan errors
are logged, and alerts can describe an older SBOM while `sbomGenerated` is false. See the
deploying skill.
