---
name: user-specific-experience
description: >
  Offering the User Specific Experience (U.S.E.) in a Kinotic application: asking the app
  builder whether they want the Kinotic assistant in their app, turning it on for the
  application with the Application Service MCP tools, and adding the kinotic-use element
  from @kinotic-ai/app-api/use, the "Kin" button and its chat drawer, to the UI
  where the builder wants it. Use when a Kinotic app gets its first UI or its app shell
  changes, or when the user asks for U.S.E., the Kinotic assistant, Kin, "Ask Kinotic", an AI
  assistant or chat inside their Kinotic app, or why the assistant's button is missing or
  its chat reports that the application does not offer it.
---

# The User Specific Experience

**Before anything else**, once per session, check for a newer version of this plugin and offer the user the update, as `references/plugin-version.md` in the `create-app` skill says. When the project you are working in was last brought up to an older plugin version, offer the user the upgrades it is missing, as that file says. Whenever you change a Kinotic project's files, stamp the plugin version into its `.config/agent-plugin.json` as that file says. Before the first change to an existing project, bring its packages up to date when that was not done in the last week, as `references/package-updates.md` in the `create-app` skill says.

The User Specific Experience (U.S.E.) puts the Kinotic assistant inside an application. A
signed-in application user clicks **Kin**, a chat drawer slides out over the page,
and the assistant works in the application for them, as them: it reads and changes the
application's entities, calls its services, asks before any change, and builds views for
that user. Docs: <https://kinotic.ai/apps/user-specific-experience>.

Adding it to an application is three things, in this order: **ask**, **turn it on**, **add
the element**. Do nothing else for it: the chat, the drawer, the approval cards and the
views all ship inside the element.

## 1. Ask the app builder

U.S.E. is the builder's choice, so ask before changing anything:

> Do you want to offer the Kinotic assistant in this app? Your users get a "Kin"
> button that opens a chat where the assistant works with the app's data and services for
> them. It is a Kinotic Enterprise feature.

Ask when:

- the project gets its first UI under `packages/ui`, or you are changing a UI's app shell
  (its layout, header or navigation), and the question has not been settled; or
- the user asks for it, in which case their request is the yes.

The question is settled when either holds, and then you do not ask again:

- a UI of the project imports `@kinotic-ai/app-api/use`; or
- `.config/agent-plugin.json` has `"userSpecificExperience": "declined"`.

When the user says no, record it, beside the `version` that file already holds, and carry
on with the task:

```json
{
    "version": "<the plugin version>",
    "userSpecificExperience": "declined"
}
```

A user who later asks for it has changed their mind: remove that field and continue below.

## 2. Turn it on for the application

The application has a setting, `useEnabled`, that an organization user switches. Set it
with the `kinotic-os` MCP tools (`references/mcp-tools.md` in the `create-app` skill says
how the tools are named and found):

1. `Application Service Find By Id` with `{"id": "<application id>"}`. When `useEnabled` is
   already `true`, this step is done.
2. `Application Service Save` with `{"entity": {…}}`, `entity` being **the whole application as
   step 1 returned it** with `useEnabled` set to `true`. Save replaces the document, so a field left out is lost.
   Change nothing else.

The save is refused when the Kinotic it runs on has no Enterprise license that includes
the User Specific Experience. Tell the user exactly that, and that the same switch is in
the portal under Application → Settings → **Offer the User Specific Experience** once a
license is installed. Then still do step 3 if they want the button in place: until the
setting is on, the chat tells the user that the application does not offer it.

The assistant answers through a system LLM configuration named
`user-specific-experience`, which whoever runs the Kinotic adds on the system console. When
it is missing or holds no API key, the chat answers every message with "Kin is not set up
yet: …"; have them add it. "Something went wrong" is any other failure, such as the model
provider refusing the call, and the server's log has the cause.

## 3. Add the element to the UI

The element and the server change together: with an older `@kinotic-ai/app-api` the chat can
stop showing the assistant's reply once the user approves an action. Before you add the element,
or when an existing one misbehaves, bring the project's packages up to date as
`references/package-updates.md` in the `create-app` skill says, however recently that was done.

Importing the entry point registers the element. Do it once, in the UI's entry file
(`main.ts`, `main.tsx` or the like):

```typescript
import '@kinotic-ai/app-api/use'
```

Then place the tag:

```html
<kinotic-use></kinotic-use>
```

The tag renders the **Kin** button where it is placed, and the button opens the
drawer over the page without moving the page's content. The element keeps its markup and
styles in a shadow root, so the page's styles do not reach it and it needs no CSS.

### Where it goes is the builder's choice

Ask the user where they want the button and which side the chat opens on, unless they
have said. Offer what fits the app's layout, for example:

- in the header or top bar, beside the user menu (the usual choice);
- at the foot of a sidebar;
- on one page only, when the assistant belongs to one part of the app.

| Preference | How |
|---|---|
| Chat opens on the right | The default |
| Chat opens on the left | `<kinotic-use side="left"></kinotic-use>` |

### Rules

- **Render it only for a signed-in user.** The element uses the connection the page made
  with `Kinotic.connect` or `ApplicationLogin` (`frontend` skill) and acts as that user.
  Put it in the part of the app shell that shows after sign-in, never on the login page.
- **One element per page.**
- **Framework notes.** It is a custom element, so it works in any framework. Vue needs to
  be told the tag is not a Vue component, in the Vue plugin options of the build config:
  `template: { compilerOptions: { isCustomElement: tag => tag === 'kinotic-use' } }`.
  Svelte takes the tag as it is, and so does React 19, whose TypeScript needs the tag
  declared once in a `.d.ts`:

  ```typescript
  declare module 'react' {
      namespace JSX {
          interface IntrinsicElements {
              'kinotic-use': { side?: 'left' | 'right' }
          }
      }
  }
  ```

- **Views need the UI on its Kinotic site.** A view the assistant builds is loaded from the
  application's own published site, so views appear on the deployed UI and not on a local
  dev server. Chat, entity and service work behave the same in both.

## What the assistant works with

Nothing has to be written for the assistant to be useful: it already reads and, with the
user's approval, changes the application's published entities, as the signed-in user, so
the entities' policies decide what each user sees.

It also calls the application's services that are published as MCP tools. A read-only
function (`find…`, `get…`) is called at once; any other waits for the user to approve it
in the chat. The assistant cannot call a service that is not published as tools, but it can
build a view that calls one published with `advertise` set. It knows nothing of a service that
is neither.

## Verify

1. `bun run type-check` and the UI's build pass.
2. After the push deploys (`deploying` skill), open the UI's site, sign in, and click
   **Kin**: the drawer opens.
3. Ask it a question about the app's data. An answer means the setting, the license and
   the LLM configuration are all in place. "This application does not offer the User
   Specific Experience" means step 2 has not happened; a message about a Kinotic
   Enterprise License means the license does not include it.
