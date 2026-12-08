---
title: "User Specific Experience"
description: "Give an application's users the Kinotic assistant, which works in the application for them through its services."
canonical_url: "https://kinotic.ai/apps/user-specific-experience"
---
# User Specific Experience

> Give an application's users the Kinotic assistant, which works in the application for them through its services.

The User Specific Experience (U.S.E.) puts the Kinotic assistant inside an application. A signed-in user opens a
chat drawer, says what they are trying to do, and the assistant does it with the application's own services, as
that user. It is a [Kinotic Enterprise](https://kinotic.ai/platform/enterprise-license) Feature, `USER_SPECIFIC_EXPERIENCE`.

## Turning it on

1. A system user adds an [LLM configuration](https://kinotic.ai/platform/configuration#llm-configurations) named
`user-specific-experience` on the system console. The assistant of every application answers through it, so
the model is paid for by whoever runs the cluster.
2. An organization user switches **Offer the User Specific Experience** on in the application's Settings page.
Turning it on is refused while no installed license key turns `USER_SPECIFIC_EXPERIENCE` on.
3. The application's UI adds the `kinotic-use` element where its button belongs.

While the setting is off, or the license does not turn the feature on, every call to `UseService`
fails, and the user's conversations are kept. [Deleting the application](https://kinotic.ai/apps/application-structure/applications-and-projects#deleting-an-application)
deletes every user's views, conversations and preferences with it.

## Adding the button

The element ships in `@kinotic-ai/app-api`. Importing `@kinotic-ai/app-api/use` registers it, and it uses
the connection the page has already made with `Kinotic.connect`, so it acts as the signed-in user.

```typescript
import '@kinotic-ai/app-api/use'
```

```html
<kinotic-use></kinotic-use>
```

The element renders an **Ask Kinotic** button where the tag is placed. The button opens a drawer that slides out
over the page, without moving the page's content. The drawer opens on the right; `side="left"` opens it on the
left. Its expand button widens the drawer to the whole window, where the conversation and its views
take the full width between a margin on each side. The element keeps its markup and styles in a shadow root, so the page's
styles do not reach it.

The assistant's replies are shown with their Markdown formatted: headings, lists, tables, code, bold, italic
and links. The functions the assistant calls in a turn are kept in one collapsed line, which names the step being
taken while the assistant works, counts the steps once it answers, and expands to list them. A reply has a copy
button, and a conversation opened again shows the views its replies built.

The header's new chat button starts a conversation, and the new chat state lists the user's most recent chats.
The drawer's menu lists the user's chats, views and preferences, where a chat is opened or deleted, a view is
opened, pinned or deleted and a preference is removed. The drawer is
set in Figtree, Inter and Fira Code when the page loads those fonts, and in the system's fonts otherwise.

## What the assistant can do

The assistant calls the functions the application's users may call as MCP tools: every function of a service
published with `@McpTool` that the service directory lists as online for the application's users. Each call is sent as the signed-in
user, so a service sees the same participant, tenant and roles as when the application's own UI calls it.

<table>
<thead>
  <tr>
    <th>
      Function
    </th>
    
    <th>
      What happens
    </th>
  </tr>
</thead>

<tbody>
  <tr>
    <td>
      Hinted read-only (<code>
        find...
      </code>
      
      , <code>
        get...
      </code>
      
      , or <code>
        readOnlyHint
      </code>
      
      )
    </td>
    
    <td>
      The assistant calls it at once
    </td>
  </tr>
  
  <tr>
    <td>
      Any other, including one with no hint
    </td>
    
    <td>
      The chat shows an approval card with the function and its arguments, and the function is called only once the user approves. A card nobody answers within ten minutes counts as declined
    </td>
  </tr>
</tbody>
</table>

A service that is advertised but has no `@McpTool` function is not called by the assistant in the chat, but a view
it writes may call it, as the next section describes. A service that is neither stays unknown to the assistant.

### Services a view can call

Two tools every application has tell the assistant which of the application's services a view's code may call.
They read the service directory and call no service.

<table>
<thead>
  <tr>
    <th>
      Tool
    </th>
    
    <th>
      What it does
    </th>
  </tr>
</thead>

<tbody>
  <tr>
    <td>
      <code>
        findServices
      </code>
    </td>
    
    <td>
      Lists the application's services published with <code>
        @Publish(advertise = true)
      </code>
      
       or with <code>
        @McpTool
      </code>
      
      : id, name, description and whether the service is online
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        readService
      </code>
    </td>
    
    <td>
      Returns one service's functions, each with its parameters and return type
    </td>
  </tr>
</tbody>
</table>

The view calls such a service with `context.kinotic.serviceProxy(serviceId)` as the signed-in user, so the service
decides what that user may do, as it does for the application's own UI.

### Entities

The assistant also works on the records of the application's published entities, through tools every application
has. Each call goes to the entities repository as the signed-in user, so the entity's policies decide what that
user reads and writes. These tools belong to the assistant alone and are not MCP tools.

<table>
<thead>
  <tr>
    <th>
      Tool
    </th>
    
    <th>
      What it does
    </th>
    
    <th>
      Approval
    </th>
  </tr>
</thead>

<tbody>
  <tr>
    <td>
      <code>
        findEntities
      </code>
    </td>
    
    <td>
      Lists the application's published entities: id, name and description
    </td>
    
    <td>
      No
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        readEntityDefinition
      </code>
    </td>
    
    <td>
      Returns one entity's fields with their types, and its named queries
    </td>
    
    <td>
      No
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        searchEntities
      </code>
    </td>
    
    <td>
      Returns a page of an entity's records matching a Lucene query string
    </td>
    
    <td>
      No
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        findEntityById
      </code>
    </td>
    
    <td>
      Returns one record by id
    </td>
    
    <td>
      No
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        countEntities
      </code>
    </td>
    
    <td>
      Counts an entity's records matching a query
    </td>
    
    <td>
      No
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        saveEntity
      </code>
    </td>
    
    <td>
      Creates or replaces one record
    </td>
    
    <td>
      Yes
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        deleteEntity
      </code>
    </td>
    
    <td>
      Deletes one record by id
    </td>
    
    <td>
      Yes
    </td>
  </tr>
</tbody>
</table>

### Views

The assistant builds views for the user: pieces of UI written for one request, shown inside the chat, and kept
when the user pins them. A view belongs to the user it was written for, and no other user lists it.

<table>
<thead>
  <tr>
    <th>
      Tool
    </th>
    
    <th>
      What it does
    </th>
    
    <th>
      Approval
    </th>
  </tr>
</thead>

<tbody>
  <tr>
    <td>
      <code>
        findViews
      </code>
    </td>
    
    <td>
      Lists the views the assistant wrote for the user
    </td>
    
    <td>
      No
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        readView
      </code>
    </td>
    
    <td>
      Returns one view with its source
    </td>
    
    <td>
      No
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        saveView
      </code>
    </td>
    
    <td>
      Writes a new view, or a new version of one, and waits up to three minutes for its build
    </td>
    
    <td>
      No
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        restoreView
      </code>
    </td>
    
    <td>
      Puts a view back to an earlier version, which is built as the view's next version
    </td>
    
    <td>
      No
    </td>
  </tr>
</tbody>
</table>

A view is one TypeScript ES module that imports nothing and exports `mount`:

```typescript
export function mount(element: HTMLElement, context: { kinotic: any }): void | (() => void)
```

`element` is where the view renders, and `context.kinotic` is the page's connected `Kinotic`, so the view calls
the application's services and entities as the signed-in user, and the services decide what it reads and writes.
A function `mount` returns is called when the view is taken down.

Each saved version is built by a workload and stored in the application's own site, at
`/_kinotic/views/<userId>/<viewId>/<version>/view.js`, where the `kinotic-use` element imports it into the
page. So views need the application to have a primary UI published to Kinotic sites, and the page that shows
them to be served from that site. A build that fails is reported to the assistant with the build's log, and the
assistant corrects the source and saves again. A source that imports anything is refused before it is bundled.
While a view's latest version is building or did not build, the view keeps showing the last version that built. A bundle is readable by anyone who has its URL.

The 20 most recent versions of a view that built are kept with their source. The undo button on a view in the
chat, and the assistant when asked to undo a change, restore the latest version before the current one that
built by saving it again as the view's next version, so going back is itself a version the user can undo.

### Preferences

A user tells the assistant what to remember, such as how they like dates shown, and the assistant follows it in
every later turn. A preference is stored only when the user states it, in the words they stated it, and belongs
to that user in that application. The drawer's menu lists the user's preferences, where each can be removed. A
user has at most 50, of at most 500 characters each.

<table>
<thead>
  <tr>
    <th>
      Tool
    </th>
    
    <th>
      What it does
    </th>
    
    <th>
      Approval
    </th>
  </tr>
</thead>

<tbody>
  <tr>
    <td>
      <code>
        savePreference
      </code>
    </td>
    
    <td>
      Remembers a preference the user stated
    </td>
    
    <td>
      No
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        deletePreference
      </code>
    </td>
    
    <td>
      Forgets one of the user's preferences
    </td>
    
    <td>
      No
    </td>
  </tr>
</tbody>
</table>

Each server node builds an application's tool list once and keeps it until one of the application's services
registers a change on that node, and for at most five minutes otherwise.

## UseService

`UseService` is published in the `app-api` zone, and `@kinotic-ai/app-api` exports its client. Every
function acts for the calling application user alone.

<table>
<thead>
  <tr>
    <th>
      Function
    </th>
    
    <th>
      Result
    </th>
  </tr>
</thead>

<tbody>
  <tr>
    <td>
      <code>
        createConversation()
      </code>
    </td>
    
    <td>
      A new, empty conversation of the user
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        findConversations(pageable)
      </code>
    </td>
    
    <td>
      The user's conversations, the most recently updated first
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        findConversation(conversationId)
      </code>
    </td>
    
    <td>
      One conversation with its messages
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        deleteConversation(conversationId)
      </code>
    </td>
    
    <td>
      Deletes it; refused while one of its turns is running
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        chat(conversationId, message)
      </code>
    </td>
    
    <td>
      Streams the assistant's turn as <code>
        UseEvent
      </code>
      
      s
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        followRunningTurn(conversationId)
      </code>
    </td>
    
    <td>
      Streams the running turn from its first event, or completes at once when none is running
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        decideApproval(conversationId, approvalId, approved)
      </code>
    </td>
    
    <td>
      Approves or declines the action a turn waits on
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        findViews(pageable)
      </code>
    </td>
    
    <td>
      The user's views as <code>
        UseViewInfo
      </code>
      
      , the most recently changed first
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        findView(viewId)
      </code>
    </td>
    
    <td>
      One of the user's views as <code>
        UseViewInfo
      </code>
      
      , or null when the user has no view with the id
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        pinView(viewId, pinned)
      </code>
    </td>
    
    <td>
      Records whether the user keeps the view
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        deleteView(viewId)
      </code>
    </td>
    
    <td>
      Removes one of the user's views
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        restoreViewVersion(viewId, version)
      </code>
    </td>
    
    <td>
      Saves an earlier version again as the view's next version and waits for its build
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        findPreferences()
      </code>
    </td>
    
    <td>
      What the user asked the assistant to remember, the oldest first
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        savePreference(text)
      </code>
    </td>
    
    <td>
      Remembers a preference of the user
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        deletePreference(preferenceId)
      </code>
    </td>
    
    <td>
      Forgets one of the user's preferences
    </td>
  </tr>
</tbody>
</table>

A conversation belongs to the user who started it: another user of the same application cannot read, continue
or delete it. A turn runs to its end when the browser goes away, and its reply is recorded in the conversation,
with the ids of the views it built or changed in the message's `viewIds`.
A running turn and the approvals it waits on are held by the server node that started it, so
`followRunningTurn` and `decideApproval` reach the turn only through that node. A tool call that waits, on
the user's approval or on a view's build, holds no thread while it waits, so the number of turns waiting at once is
bounded by memory alone. A model that calls tools 25 times in a row without answering ends its turn with an error.

<table>
<thead>
  <tr>
    <th>
      <code>
        UseEvent.type
      </code>
    </th>
    
    <th>
      Meaning
    </th>
  </tr>
</thead>

<tbody>
  <tr>
    <td>
      <code>
        TEXT
      </code>
    </td>
    
    <td>
      A chunk of the reply, in <code>
        text
      </code>
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        PROGRESS
      </code>
    </td>
    
    <td>
      The function the assistant is calling, in <code>
        text
      </code>
      
      ; a call on an entity names the entity, as "Search Service Request records"
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        APPROVAL_REQUIRED
      </code>
    </td>
    
    <td>
      An action waits for <code>
        decideApproval
      </code>
      
      ; <code>
        approval
      </code>
      
       carries its <code>
        id
      </code>
      
      , <code>
        title
      </code>
      
      , <code>
        arguments
      </code>
      
       and whether it is <code>
        destructive
      </code>
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        VIEW
      </code>
    </td>
    
    <td>
      The assistant built a view; <code>
        view
      </code>
      
       carries its <code>
        UseViewInfo
      </code>
      
      , whose <code>
        url
      </code>
      
       is the bundle to import
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        ERROR
      </code>
    </td>
    
    <td>
      The turn failed; <code>
        text
      </code>
      
       says why
    </td>
  </tr>
</tbody>
</table>

## Tracing

Every turn and every function the assistant calls is traced with OpenTelemetry, named and attributed by the GenAI
semantic conventions, so the [observability stack](https://kinotic.ai/platform/observability) answers who asked the assistant for
what, and what it did.

<table>
<thead>
  <tr>
    <th>
      Span
    </th>
    
    <th>
      Attributes
    </th>
  </tr>
</thead>

<tbody>
  <tr>
    <td>
      <code>
        invoke_agent Kinotic
      </code>
      
      , one per turn
    </td>
    
    <td>
      <code>
        gen_ai.operation.name
      </code>
      
      , <code>
        gen_ai.agent.name
      </code>
      
      , <code>
        gen_ai.conversation.id
      </code>
      
      , <code>
        kinotic.organization.id
      </code>
      
      , <code>
        kinotic.application.id
      </code>
      
      , <code>
        kinotic.tenant.id
      </code>
      
      , <code>
        kinotic.participant.id
      </code>
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        execute_tool <tool name>
      </code>
      
      , a child of its turn's span
    </td>
    
    <td>
      <code>
        gen_ai.operation.name
      </code>
      
      , <code>
        gen_ai.tool.name
      </code>
      
      , <code>
        kinotic.tool.title
      </code>
      
      , and <code>
        kinotic.tool.approval
      </code>
      
      : <code>
        not_required
      </code>
      
      , <code>
        approved
      </code>
      
       or <code>
        declined
      </code>
    </td>
  </tr>
</tbody>
</table>

A span carries no message text and no function arguments.


## Sitemap

See the full [sitemap](https://kinotic.ai/sitemap.md) for all pages.
