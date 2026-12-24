---
name: create-app
description: >
  Set up a new Kinotic application end to end: authenticate with Kinotic OS through the
  kinotic-os MCP server (signing up if needed), create the Application and Project with
  the Kinotic MCP tools, set up the sign-in providers the user picks for the app's login, wait for the project's Git repository to be provisioned from the
  template, clone it with a token Kinotic issues, and verify the scaffold. Use when
  the user wants to create, start, bootstrap, or set up a new Kinotic app or project,
  sign up for Kinotic OS, connect the coding agent to Kinotic OS, or add a sign-in provider
  (email and password, Google, Microsoft, …) to an application.
---

# Creating a Kinotic Application

**Before anything else**, once per session, check for a newer version of this plugin and offer the user the update, as `references/plugin-version.md` says. When the project you are working in was last brought up to an older plugin version, offer the user the upgrades it is missing, as that file says. Whenever you change a Kinotic project's files, stamp the plugin version into its `.config/agent-plugin.json` as that file says. Before the first change to an existing project, bring its packages up to date when that was not done in the last week, as `references/package-updates.md` says.

Follow these steps in order. Exact MCP tool contracts (argument and result JSON shapes,
error strings) are in `references/mcp-tools.md`. The expected repository layout is in
`references/project-scaffold.md`.

An application holds one or more projects; the workflow below creates its default `main`
project, scaffolded as a Bun-workspace mono repo. The project's Git repository is created by
Kinotic OS — never create the repository yourself. It is on GitHub once the organization has
linked GitHub, and otherwise on Kinotic's own Git server where the server runs one, as a local
Kinotic (`kinotic local up`) does. Never assume GitHub — Step 2 asks the server.

**MCP tool names are opaque hashes.** Every Kinotic OS tool's description begins with
its title and a colon (e.g. `Application Service Create Application If Not Exist: Creates
a new application …`) — pick the tool whose description starts with the title you need,
matching the service half too, since inherited functions like `Count` and `Find All`
carry the same text after the colon on every service. Never call a tool by a guessed or
remembered name, and never parse the hash. `references/mcp-tools.md` documents each tool
by title, and its **Every tool's arguments** table shows a valid call of each: send exactly
those keys, with the values of the task at hand.

**More than one Kinotic OS server can be connected**, such as the plugin's `kinotic-os` and a
local Kinotic's `kinotic-local`. They offer the same tool titles but are different servers
holding different organizations, applications and projects, so every tool call of a workflow
goes to the one server the work belongs to — never create an application on one and its
project, token or deployment check on another. Choose the server per task:
- **A new application** — ask the user which Kinotic to create it on, naming the connected
  servers, unless they already said.
- **An existing project** — use the server that holds it: the one whose
  `Project Service Get Repository Host` `webBaseUrl` is the host of the clone's
  `git remote get-url origin`, and whose `Project Service Find By Id` with
  `{"id": "<projectId>"}` returns the project named by `projectId` in
  `.config/kinotic.config.ts`. Ask the user when that still leaves
  more than one.

`webBaseUrl` describes the organization's *next* project and is null for Kinotic's own Git
server, so when it does not settle an existing project, the project `Find By Id` returns does:
its `repoFullName` is the one in the clone's origin URL.

## Step 0 — Sign up or sign in to Kinotic OS

Check whether the kinotic-os MCP tools are available — look for tools whose
descriptions start with `Application Service` / `Project Service` (e.g.
`Application Service Create Application If Not Exist`). If they are present, the user
is already connected — skip to Step 1.

If the host defers MCP tools, search its tool catalog for the full service/title words
before deciding tools are missing. If no Kinotic tools can be discovered, check whether
the server is configured, enabled and authenticated; an unavailable server or startup delay
can also leave tools absent. The plugin's own server is named `kinotic-os`; a manually added server carries the
name it was given (`kinotic-os-test` in the README's example) — the steps below say
`kinotic-os`; substitute that name. Ask whether they already have a Kinotic OS account, then walk them through the
matching path — the whole flow happens in their browser, so narrate what they will see:

1. Tell the user to start the server's sign-in from their coding agent:
   - **Claude Code** — run `/mcp`, select `kinotic-os`, and authenticate.
   - **Codex** — installing the plugin prompts for sign-in; to sign in again, run
     `codex mcp login kinotic-os` in a terminal.
   - **Grok Build** — run `/mcps`, select `kinotic-os`, and press `i` to authenticate.

   A browser opens on the Kinotic OS **portal** login page — the one with a "New to Kinotic?
   **Sign up**" link. The plugin targets Kinotic Cloud
   (`https://api.kinotic.ai/mcp`, portal `https://portal.kinotic.ai`); for a
   different Kinotic OS see "Other servers" below.
2. **Existing account** — sign in, then on the consent screen ("Authorize …", with a
   "Verified as <host>" line) click **Approve**. **Deny** is a real decision that
   returns a denial to the coding agent — the tools will not appear. If the page shows
   "Authorization request unavailable", the link is stale: start the sign-in again to
   mint a fresh one.
3. **No account yet** — click **Sign up** on the login page:
   - Sign up with one of the providers the page offers, or with an email address, which gets
     a verification link to follow. Users invited to an existing organization accept the
     emailed invitation link instead of creating a new organization.
   - Pick an organization name (and optional description) on the registration page and
     click **Create organization**. This creates the Kinotic organization that owns
     every application and project.
   - After a GitHub sign-up, or on a server that keeps repositories only on GitHub, the page
     then shows **"Your organization is ready"** with a **Continue to
     GitHub** button — this installs the Kinotic GitHub App, which authorizes
     repository access. The user chooses the GitHub account or org to install into;
     that is where project repositories will be created. GitHub may interrupt with a
     sudo email code or a 2FA prompt — normal, not a Kinotic error.
   - Signup ends on the portal's **Onboarding** page (the landing page until the
     organization has its first project). It does **not** return to the OAuth consent
     screen — the authorization request is not resumed. Tell the user to go back to
     their coding agent and start the sign-in again; now signed in, they land directly
     on the consent screen — click **Approve**.
4. Back in the coding agent, confirm the kinotic-os tools are now available before moving on.

If tools still do not appear right after a server restart, wait and retry: the service
directory publishes tools shortly after startup, not instantly.

The user can review or revoke this connection later under **Account → Connected apps**
in the portal.

**Other servers.** A staging, self-hosted, or local Kinotic OS is added as its own MCP
server — the tools work the same from either:
- **Claude Code** — `claude mcp add -s user --transport http kinotic-os-test <url>`
  (`-s user` so it follows the user into every project directory).
- **Codex** — `codex mcp add kinotic-os-test --url <url>`, then
  `codex mcp login kinotic-os-test`.
- **Grok Build** — add the server to `~/.grok/config.toml` with Kinotic's client ID for
  Grok Build, then authenticate it from `/mcps`:

  ```toml
  [mcp_servers.kinotic-os-test]
  url = "<url>"
  oauth_client_id = "https://kinotic.ai/oauth/grok-build-client.json"
  ```

**A local Kinotic** (`kinotic local up`) is added this way as `kinotic-local`, at
`http://localhost:58503/mcp`; the portal's Onboarding page shows the command. Its portal at
`http://localhost:9090` signs up with an email and a password, with no GitHub. The
plugin's own `kinotic-os` server stays beside it, authenticated or not as the user also uses
Kinotic Cloud; with both connected, choose the server as described above.

Two settings on that server gate this. The server must list the coding agent's
client-metadata URL in `kinotic.domain.oauth.allowedClientIds` (there is no dynamic client
registration) — `https://claude.ai/oauth/claude-code-client-metadata` for Claude Code,
`https://chatgpt.com/oauth/codex/client.json` for Codex,
`https://kinotic.ai/oauth/grok-build-client.json` for Grok Build; the management server's
stock configuration ships all of them, so only an operator who overrides the list must
re-add them. And a server whose OAuth surface is reached at a different host than
`kinotic.managementApi.apiBaseUrl` (e.g. localhost behind a tunnel) must set
`kinotic.managementServer.issuerBaseUrl`; a plain localhost server needs nothing. Missing
either looks like "the server never appeared" after OAuth.

## Step 1 — Create the Application

0. **On Kinotic Cloud, say up front that it is the free beta.** When the user builds on
   Kinotic Cloud (the `kinotic-os` MCP server), tell them before planning anything that
   Kinotic Cloud is free while it is in beta, with the limits under **Beta limits** below,
   and that when Kinotic Cloud launches, paid plans will let them scale well beyond them.
   Plan within them
   from the start: every service of an application goes in its one microservice. When the
   organization already has two applications (`Application Service Count`, no arguments), offer
   to build in one of them (`Application Service Find All` with
   `{"pageable": {"pageNumber": 0, "pageSize": 20}}` lists them) instead of creating another;
   deleting one is the user's decision alone.
1. Ask the user for an application name and one-line description if not already known.
   Any human-readable name works — the server slugifies it into the application id. It
   is rejected when blank, all punctuation, slugifying to the platform-reserved id
   `system-api`, or so long that the id exceeds 34 characters (it leads the hostnames of
   the application's sites); shorten the name then.
2. **Ask whether people sign in.** Ask in plain English, and never show the user the
   `tenantManagement` setting, JSON, or code:

   > Should people have to sign in to use your app?

   If they say **no**, tell them that apps anyone can use without signing in are not
   supported yet, and that it's coming soon 🙂. Ask whether they want to continue with an
   app people sign in to. Do not create the application unless they do.

   A new application's `tenantManagement` is always `SYSTEM`; do not ask how people share
   data. Every user gets a tenant of their own, and new people can sign up at the app's own
   login. Each entity then decides who sees its rows: `@Entity(MultiTenancyType.SHARED)`
   keeps each user's rows private to that user, and `@Entity(MultiTenancyType.NONE)` is data
   every user sees, which also covers an app whose users all share one set of data. When the
   user asks for customers or teams that each share their own data, tell them that a
   customer signing itself up as a group is not available yet, and build the app with
   `SYSTEM`; the `entities-and-persistence` skill has the full table.

3. Call the tool titled `Application Service Create Application If Not Exist` with
   `{"name": "<name>", "description": "<description>", "tenantManagement": "SYSTEM"}`. The call is
   idempotent — if the application already exists it is returned unchanged, **including
   its existing `tenantManagement`**: the argument only applies when the application is
   created. An application that already exists with `TENANT_ADMINISTRATORS` keeps it; tell
   the user, since sign-up is then off at its login. The setting is changed in the
   portal (**Application → Settings**, the **Tenants** row of the General tab); the change
   applies to users created from then on and never moves existing users, so settle it
   before the application has users.
4. From the result, record `id` (the server-minted slug of the name, e.g.
   `Inventory App` → `inventory-app`) and `organizationId`. Both are needed in Step 2.
   The result's `tenantManagement` confirms what the application was created with.
5. **Set up how people sign in**, as **Sign-in providers** below says. A new application's
   login offers nothing until it is set up, so nobody can sign in to the app before then.
6. **The call fails when the organization has no room for another application.** On
   Kinotic Cloud's beta an organization can have two applications; a third is refused with
   a message that says the user is on the beta cloud. Do not retry or rename. Follow
   **Beta limits** below: tell the user, and offer to build in one of the organization's
   existing applications (`Application Service Find All` with
   `{"pageable": {"pageNumber": 0, "pageSize": 20}}` lists them) or to delete one it no
   longer needs, which only the user decides.

### Sign-in providers

A new application's login offers no way to sign in: its providers are set up for each
application. Ask the user how people should sign in, set up what they choose, and check the
result before going on to Step 2. The same steps add a provider to an existing application
whenever the user asks for one.

1. **See what can be offered.** Call `Owned Oidc Configuration Service Find Managed Providers`
   (no arguments). It lists the provider kinds (`google`, `azure-ad` for Microsoft, …) the
   server signs in through Kinotic's own registration, which needs no setup from the user.
   Call `Application Service Get Login Methods` with `{"applicationId": "<id>"}` too: what it
   lists is already set up, so it is not added again, but its `signUp` may differ from what
   the user answers in step 2 (step 3 says how to change it). An application that already existed
   may have providers its administrator added in the portal.
2. **Ask the user**, in plain English, never showing configuration, JSON or code:

   > How should people sign in to your app? I can set up email and password, and
   > <the managed providers, by name: Google, Microsoft> with no setup on your side. Other
   > providers, or your own Google or Microsoft app registration so the sign-in screen shows
   > your app's name, need a client registered with that provider first.

   They may pick several. Then, while the application's `tenantManagement` is `SYSTEM` (every
   new application's), ask whether new people may sign up on their own:

   > Should anyone be able to create an account in your app, or only people you add?

   An existing application with `TENANT_ADMINISTRATORS` signs nobody up at its login: people
   are added to a tenant on the application's **Users** page in the portal, and the
   providers sign them in. Tell the user that instead of asking. Okta, and Microsoft with the user's
   own registration, are Kinotic Enterprise Features. On a local Kinotic the managed list is
   usually empty; suggest email and password there.
3. **Set up each one the user picked** that step 1 did not find, and bring the `signUp` of
   each one it found to the user's answer. `signUp` is the sign-up answer, and always `false`
   under `TENANT_ADMINISTRATORS`:
   - **Email and password** — `Application Service Save Password Login` with
     `{"applicationId": "<id>", "signUp": <sign-up>}`.
   - **A managed provider** — `Application Service Create Managed Login Provider If Not Exist`
     with `{"applicationId": "<id>", "provider": "google", "signUp": <sign-up>}`, `provider`
     being a kind step 1 listed. The login's button shows Kinotic's name for it (Google,
     Microsoft). For one step 1 found with the other `signUp`, this tool changes nothing:
     send the user to the portal's **Settings → Sign-in providers** tab to turn the
     provider's sign-up on or off. Save Password Login replaces the existing one, so it
     changes an email and password's `signUp` in place.
   - **A provider with the user's own registration** — never ask for a client secret in the
     conversation. Send the user to the portal, the application's **Settings → Sign-in
     providers** tab, which shows the callback URL to register at the provider and takes the
     client id and secret there. Carry on with the rest while they do.

   A server that lists neither tool predates them: use `Owned Password Configuration Service
   Save` and `Owned Oidc Configuration Service Save` instead, as `references/mcp-tools.md`
   shows. Call any of these only for what the user picked, and never to change a provider the
   user did not ask about.
4. **Check the result** with `Application Service Get Login Methods`
   (`{"applicationId": "<id>"}`). Tell the user what the
   login now offers and whether new people can sign up. A list with nothing in it means
   nobody can sign in at the application's own login yet; say so rather than going on as if the app had a login.

The UI never names these providers: its sign-in and sign-up pages load them when they open
(the `frontend` skill), so one added later in the portal shows up with no change to the UI.

### Beta limits

Kinotic Cloud is free while it is in beta, with limits: an organization can have at most two
applications, and each application can deploy at most one microservice across all of its
projects. These are intentional capacity limits of a free plan, not errors: describe them
that way.

When a tool call fails, or a deployment's `failureMessage` says why it failed, with a message
saying the user is on the Kinotic beta cloud, a beta limit was reached. Tell the user plainly, in your own words, that they are on Kinotic's beta
cloud, which includes a set number of applications and microservices, and that paid plans
will let them scale well beyond these limits when Kinotic Cloud launches. Then offer the way forward the
message names (build in an existing application, or put the new services in the
application's existing microservice). Never try to get around a limit, for example by
creating another organization or splitting a microservice across projects.

Deleting an application to make room is the user's decision alone. Before they make it,
tell them that it deletes everything in the application, its projects, data and users
included, and cannot be undone.

## Step 2 — Create the Project (provisions the Git repository)

First call the tool titled `Project Service Get Repository Host` (no arguments). Its
`type` says where the project you create next gets its repository: `GITHUB` once the
organization has linked GitHub, or `GITEA`, the system's own Git server, which needs no
linking. A server that runs no Gitea always answers `GITHUB`, and there GitHub has to be
linked first. For `GITHUB`, its `webBaseUrl` followed by `/<repoFullName>` is a repository's
web page, the link to give the user; for `GITEA` it is null, and there is no web page to link to.

Every application gets a **`main` project** by default — do not ask the user to name it.
Call the tool titled `Project Service Create Project If Not Exist`. The single argument
key is exactly `project`:

```json
{
  "project": {
    "id": "<application id from Step 1>-main",
    "applicationId": "<application id from Step 1>",
    "organizationId": "<organizationId from Step 1>",
    "name": "<the application name>",
    "description": "<project description>",
    "repoPrivate": true,
    "sourceOfTruth": "TYPESCRIPT"
  }
}
```

Setting `id` explicitly is what makes it the `main` project: left unset the server derives
`<applicationId>-<slugified name>`, giving the doubled `inventory-app-inventory-app`.
The repository is named after the id too, so this project's is `<application id>-main`. The
name is what people see: use the application's name.

`organizationId` must match the authenticated organization. The server validates it before
provisioning a repository, so a missing or mismatched value creates no repository; correct
it from the Application result and retry. Creation
provisions the repository from the Kinotic template — on GitHub through the organization's
GitHub App installation — and commits a rendered baseline; nothing is deployed until the
first push. The call is idempotent: re-running it returns the existing project unchanged.

Handle the outcomes:

- **Error containing "GitHub is not linked for this organization"** (only on a server that
  runs no Gitea) — the organization has no GitHub App installation. Fresh signups normally completed this during Step 0
  ("Continue to GitHub"), so this error usually means that install was skipped or
  abandoned. Direct the user to the Kinotic OS portal → sidebar **Organization →
  Organization settings** → **Integrations** → the **GitHub** card → **Link GitHub**.
  They choose the GitHub account or org to install the Kinotic GitHub App into — that
  is where project repositories are created; on success the card reads "Linked as
  <account>". An organization holds one installation at a time (moving to a different
  account requires **Unlink** first). Then re-run the exact same tool call.
- **GitHub App installs can fail visibly** (`GITHUB` only). The install returns to a callback page; on
  failure it shows "Couldn't finish linking GitHub" plus a reason. Common ones:
  *state is missing, expired, or already used* (the install state is single-use and
  expires in 10 minutes — start the link again from Organization settings; never
  refresh or re-open the callback URL); *the GitHub account that authorized this
  install does not have access to the requested installation* (they authorized GitHub
  as a different user than the owner/admin of the target account — retry signed in as
  the right GitHub user); *already linked to installation N* (Unlink first).
- **Error that a repository named `<name>` already exists** — the project's id is taken on
  the host by a repository of the account's own, or by one that an earlier failed creation or
  a deleted project left behind. Establish its ownership and use before suggesting any rename
  or deletion. If it is in use, leave it intact and choose a different project **id** with the
  user, such as `<application id>-app`; another name with the same id collides again. Never
  delete the conflicting repository yourself.
- **Result with `repoConnectionStatus: "CONNECTED"`** — proceed to Step 3.
- **Result with `repoConnectionStatus: "INITIALIZATION_FAILED"`** — the repository was
  created but the baseline commit failed. Call the tool titled
  `Project Service Retry Repo Initialization` with `{"projectId": "<project id>"}`.
  Never call it in any other status — it fails unless the project is awaiting a retry.
  If the retry also fails, report the error to the user and stop; do not delete or
  recreate anything. Deleting a project deletes all of its entity data and cascades to its
  deployment, its microservices' VMs and machine identities and its UIs' sites, so it is
  never a recovery step.

Record `repoFullName` (`owner/repo`) from the result — its owner is not
one of the ids you sent, so never derive it. If you are ever unsure
whether a project already exists for a repository, call the tool titled
`Project Service Find by GitHub Repo` with `{"repoFullName": "owner/repo"}`, which finds
a repository on either host despite its title.

## Step 3 — Clone with a Kinotic token

Clone and push with a token Kinotic issues, on GitHub and the local Git server alike — never
with `gh` or the user's own GitHub credentials, which cannot reach a local Kinotic's
repositories.

1. Call the tool titled `Project Repo Credential Service Issue Write Token` with
   `{"projectId": "<project id>"}`. The result carries `token`, `expiresAt` (an hour
   out), `cloneUrl` and `defaultBranch`. The token may write this one repository: commits,
   branches and tags.
2. Clone with the token as the password of the user `x-access-token`, through a credential
   helper scoped to the one command:

   ```bash
   git -c credential.helper= \
     -c 'credential.helper=!f() { echo username=x-access-token; echo "password=<token>"; }; f' \
     clone <cloneUrl>
   ```

   The empty `credential.helper=` comes first so no stored helper (the macOS keychain, a
   credential manager) saves the token. Never put the token in the remote URL, a file or
   git config, and never echo it back to the user.
3. Push as the `deploying` skill's **Pushing** section shows, with a fresh token for every
   push.

## Step 4 — Verify the scaffold

Compare the cloned repository against `references/project-scaffold.md`. In short: a Bun
workspace with `packages/domain`, an empty `packages/microservices`, `packages/ui`, and a
`.config/kinotic.config.ts` whose `organizationId` and `applicationId` match Step 1 and whose `projectId` matches Step 2.

Run `bun install`, then `bun run type-check`. The template's package versions are the ones
the Kinotic server ships with, so leave them as they are. Report any mismatch between the clone and the
expected shape to the user instead of silently changing files — the repository contents
are the source of truth.

## Step 5 — First entity, first push

1. Define a first entity under the path listed in `.config/kinotic.config.ts`
   `entitiesPaths` (see the entities-and-persistence skill), choosing its multi-tenancy by
   who should see its rows: `SHARED` for data private to each user, `NONE` for data every
   user sees.
2. Run `bun run generate` from the project root to generate the typed repository
   classes. The script wraps the Kinotic CLI vendored as a project dependency and runs
   locally — no server connection or login. If the script is missing from
   `package.json`, tell the user instead of improvising.
3. Export the entity and its repository from `packages/domain/index.ts` — nothing else
   in the workspace can import them until you do — then run `bun run type-check`.
4. Commit and push (Step 3's push) everything generate produced: entity sources, the generated
   repository classes, and `.config/c3` (a committed generation artifact — keep it in
   git so schema changes show up in diffs; never gitignore it). Never run
   `kinotic login` or `kinotic sync` yourself.
5. **The push is the deployment.** A push to the default branch builds the project,
   synchronizes and publishes the entity definitions, and starts (or reloads) a VM for
   each microservice under `packages/microservices`. The scaffold has none, so a first push
   of entities alone deploys no microservice; add one only when the application needs
   services of its own (see **Adding a microservice** in `references/project-scaffold.md`).
   Verify it landed with the tool titled `Project Service Find Deployment`
   (`{"projectId": "<project id>"}`) — poll until `state.observed.phase` is `RUNNING` with
   `state.observed.commitSha` at the pushed commit, and report a `FAILED` phase's
   `failureMessage` to the user. Follow the deploying skill's superseded-push handling.
   When the project has a microservice, inspect `Microservice Deployment Service Find All
   For Project` (`{"projectId": "<project id>"}`) for it and report failures. A deployed VM alone does not verify service health;
   call an application operation through its public interface when one exists.
   Full workflow and failure handling: the `deploying`
   skill. Publication is what creates the entity's storage, and it makes the definition
   additive-only from then on — see `entities-and-persistence` before reshaping it.

From here, hand off to the other kinotic skills: entity modeling and persistence →
`entities-and-persistence`; business logic and APIs → `services`; UI and client
connections → `frontend`; the Kinotic assistant inside the app → `user-specific-experience`;
running, releasing, and diagnosing → `deploying`.
