---
title: "Observability"
description: "Monitoring, tracing, and logging across your Kinotic applications."
canonical_url: "https://kinotic.ai/platform/observability"
---
# Observability

> Monitoring, tracing, and logging across your Kinotic applications.

## Overview

Kinotic provides deep observability across your applications, aggregated at multiple levels: System, Organization, and Application.

## Metrics

Real-time monitoring of CPU, memory, and data throughput for all running services. Metrics are collected automatically for every deployed application and available through the Kinotic dashboard.

## Traces and Spans

Drill from high-level overviews into detailed execution logs. Distributed tracing follows requests across service boundaries, so you can pinpoint performance bottlenecks and errors in complex service interactions. A workload running in a micro VM ships its traces and metrics through the node that runs it — see [Workload Traces and Metrics](#workload-traces-and-metrics) — and the portal shows them on an application's **Observability** page, and across the organization at **Observability** in the organization sidebar.

## LLM Observability

Trace user interactions with LLMs and track token utilization for cost analysis. LLM request and response data is indexed via Grafana Loki, giving you full-text search across all LLM interactions with filtering by user, application, model, and time range.

## Audit Logs

Track platform activity including:

- **Login history** — Who connected, when, and from where
- **Configuration changes** — OIDC provider updates, LLM configuration changes, and application settings modifications
- **Activity counts** — Aggregate usage metrics per user, application, and organization

## Application Logs

View microservice logs directly from the dashboard with the ability to temporarily adjust logging levels for debugging. Increase verbosity on a running service to investigate an issue, then restore normal levels when done — no redeployment required.

The same dialog edits a node's [trace log filters](https://kinotic.ai/platform/configuration#trace-logging), so turning a logger up to TRACE does not have to mean drowning in whatever service talks most. Both changes last until the node restarts.

The servers' own logs are in Loki's `kinotic-system` tenant, and every stream of them carries two labels: `service_name`, the server (`kinotic-server-management`, `kinotic-server-system` or `kinotic-server-app`), and `service_instance_id`, the node. Each node reads both from its `OTEL_SERVICE_NAME` and the `service.instance.id` in its `OTEL_RESOURCE_ATTRIBUTES`, and every deployment sets them to match how its logs are shipped:

<table>
<thead>
  <tr>
    <th>
      Deployment
    </th>
    
    <th>
      How the logs reach Loki
    </th>
    
    <th>
      <code>
        service.instance.id
      </code>
    </th>
  </tr>
</thead>

<tbody>
  <tr>
    <td>
      Development server
    </td>
    
    <td>
      The OpenTelemetry agent, which labels them from those same settings
    </td>
    
    <td>
      The server's name and the container's vmid, <code>
        kinotic-server-app-123
      </code>
    </td>
  </tr>
  
  <tr>
    <td>
      Compose
    </td>
    
    <td>
      The OpenTelemetry agent, as above
    </td>
    
    <td>
      The container's name
    </td>
  </tr>
  
  <tr>
    <td>
      Kubernetes
    </td>
    
    <td>
      Alloy, from each pod's output, labelling the server pods' streams from their <code>
        app
      </code>
      
       label and pod name
    </td>
    
    <td>
      The pod's name
    </td>
  </tr>
</tbody>
</table>

The system console's Cluster page shows each server (`management`, `system` or `app`) with how many nodes run it; selecting a server lists its nodes with their Kinotic versions, searchable by name, address or id, and a node's **Logs** button shows that node's logs alone. A node with no `service.instance.id` shows every node of its server interleaved, and one with no `OTEL_SERVICE_NAME` shows no button. `LogService.tailServer` and `LogService.serverHistory` read them, for a system participant alone.

The log view, here and for a workload's logs, loads the selected time range and follows new lines only once its **Follow** button is pressed. It shows an entry that spans several lines as one row per line under the entry's timestamp, and renders the ANSI color and style escapes a line carries as a terminal would. An entry shipped with an OpenTelemetry `severity_text` shows that level beside its timestamp, colored as Spring Boot's console colors it, an entry shipped with a `scope_name` (the OpenTelemetry agent sets it to the logger's name) shows that logger before its message, abbreviated as Spring Boot's console abbreviates it, and an entry shipped with an `exception_stacktrace` (the OpenTelemetry agent keeps a logged exception there rather than in the message) shows the stack trace under its message.

## Workload Logs

Logs from micro VM workloads (builds, deploys, and application containers) are shipped to Grafana Loki and can be tailed live or queried historically, per workload.

The workload runner starts the processes it runs (the sync's install, entity sync and UI builds, and an application's microservice) with `FORCE_COLOR=1`, unless the workload sets its own `FORCE_COLOR`, so tools that honor it, such as bun, chalk and picocolors, keep the ANSI colors they would print to a terminal, and the log view renders them.

### Log shipping architecture

Every node runs a managed [Grafana Alloy](https://grafana.com/docs/alloy/latest/) process whose pipeline is regenerated as workloads come and go; Alloy tails each running workload's log files and pushes them to Loki, and receives the traces and metrics of the workloads that elect telemetry and pushes them to Tempo and Mimir (see [Workload Traces and Metrics](#workload-traces-and-metrics)). What a workload has to do for its logs to be shipped depends on the node's [VM provider](https://kinotic.ai/platform/configuration#vm-provider):

<table>
<thead>
  <tr>
    <th>
      Provider
    </th>
    
    <th>
      What is shipped
    </th>
    
    <th>
      What the workload must do
    </th>
  </tr>
</thead>

<tbody>
  <tr>
    <td>
      <code>
        CLOUD_HYPERVISOR
      </code>
    </td>
    
    <td>
      The workload's stdout and stderr, captured by the container runtime
    </td>
    
    <td>
      Nothing — write to stdout and stderr
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        BOXLITE
      </code>
    </td>
    
    <td>
      Any <code>
        *.log
      </code>
      
       file under <code>
        /var/log/kinotic
      </code>
      
      , a per-workload host directory mounted into the VM
    </td>
    
    <td>
      Write log files into that directory itself. The node names it as <code>
        KINOTIC_LOG_DIR
      </code>
      
       in the guest environment, with the <code>
        logPolicy
      </code>
      
       as <code>
        KINOTIC_LOG_MAX_SIZE_MB
      </code>
      
       and <code>
        KINOTIC_LOG_MAX_FILES
      </code>
      
      ; the workload-runner image honours this, writing a size-rotated <code>
        workload.log
      </code>
      
       there
    </td>
  </tr>
</tbody>
</table>

`CLOUD_HYPERVISOR` nodes label each stream `stdout` or `stderr`. Both providers bound what a workload's logs occupy on the node through `logPolicy` — `maxSizeMb` is the size at which the current file rotates, and `maxFiles` how many rotated files are kept beside it — the container runtime enforcing it on `CLOUD_HYPERVISOR`, and the image itself on `BOXLITE`.

Workload VMs run detached from the vm-manager process by default (`Workload.detached`), and the vm-manager persists each workload's state on the node. If the vm-manager restarts (a crash, a systemd restart), it reattaches to the detached VMs that are still running and regenerates the Alloy pipeline, so their logs keep shipping. A non-detached workload runs in the foreground — the call that starts it resolves only once its run has ended, with the exit code — and ends with the vm-manager process.

On a deployment's job run page the **Sync project source** step expands into the sync workload's log, the way a CI step does: open while the step runs, where its **Follow** button follows new lines as they arrive, and readable afterwards from the run's history. The node's removal of an ended run waits for the shipper to read the workload's log files to the end first, so a run over in seconds still ships every line it wrote, and a workload's logs outlive its VM: they are read by the organization and workload id, so the sync and publish workloads, which the node removes as their runs end, stay readable from the run's history until the workload's record is deleted — from the console, by the retention sweep once the run is older than `kinotic.systemApi.workload.retentionDays`, or with its project or application — which deletes its log streams with it (see [Workload retention](https://kinotic.ai/platform/configuration#workload-retention)).

A run that has ended — stopped, exited, or failed — is removed from the node once the server holds its outcome: the node ships what the VM wrote, then removes the VM, its disk and its log files. The workload's record and its logs remain until the record is deleted, so a microservice restart from the console runs a fresh VM with a new `vm_id`.

Every log stream carries these labels:

<table>
<thead>
  <tr>
    <th>
      Label
    </th>
    
    <th>
      Value
    </th>
  </tr>
</thead>

<tbody>
  <tr>
    <td>
      <code>
        workload_id
      </code>
    </td>
    
    <td>
      The workload's id
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        vm_id
      </code>
    </td>
    
    <td>
      The provider's id for the micro VM
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        stream
      </code>
    </td>
    
    <td>
      <code>
        stdout
      </code>
      
       or <code>
        stderr
      </code>
      
      , on <code>
        CLOUD_HYPERVISOR
      </code>
      
       nodes
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        node_id
      </code>
    </td>
    
    <td>
      The vm-manager node the workload runs on
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        application_id
      </code>
    </td>
    
    <td>
      The workload's application, when it has one
    </td>
  </tr>
</tbody>
</table>

Loki runs multi-tenant. A workload's logs are stored in its organization's tenant (`X-Scope-OrgID` = the organization id), so one organization's queries can never see another's streams. System workloads with no organization ship to the reserved `kinotic-system` tenant — organization ids beginning with `kinotic` are reserved for the system. System users can query across tenants with pipe-separated ids (for example `acme|kinotic-system`).

### Reading workload logs

The `LogService` (`@kinotic-ai/management-api`) streams (`tail`) and queries (`history`) the logs of workloads the caller may view: an organization participant sees its own organization's workloads, a system participant sees any. Its `tailServer` and `serverHistory` read a Kinotic server's logs the same way (see [Application Logs](#application-logs)). A history covers its range up to but excluding its `end`, and a tail starts at the moment it is given, including it: it first sends the entries since then and then each new one, so a tail started at a history's `end` reads on from it with no entry repeated or missed, which is how the console's log view follows. Every method replies with Loki's raw response bytes, which the TypeScript client parses, so its methods return Loki's JSON response, and a tail each Loki tail frame, as an object. A tail whose viewer falls behind is suspended like any other stream (see [Streaming](https://kinotic.ai/apps/services/streaming#a-caller-that-falls-behind)): its server stops reading from Loki, and Loki drops the entries it cannot hold for a paused tail, naming them in the `dropped_entries` of the next frame. The dropped entries remain in Loki, and `history` reads them.

## Workload Traces and Metrics

A workload that sets `telemetry` to `true` is given an OTLP endpoint of its own on the node it runs on, and the traces and metrics it exports there are shipped to Tempo and Mimir under its organization's tenant, carrying the same identity as its log streams. Telemetry is elected per workload: the node ships nothing for a workload that leaves it off, whatever the workload's runtime exports. The runtime workload of every [deployed project](https://kinotic.ai/platform/configuration#project-deployment) elects it, under the project's name as its service name.

### What the node does

When the workload's VM is created the node issues it an endpoint — a host port its Alloy listens on for that workload alone, and a bearer token only that guest is given — and names it in the guest environment through the standard OpenTelemetry variables, which every OpenTelemetry SDK reads:

<table>
<thead>
  <tr>
    <th>
      Variable
    </th>
    
    <th>
      Value
    </th>
  </tr>
</thead>

<tbody>
  <tr>
    <td>
      <code>
        OTEL_EXPORTER_OTLP_ENDPOINT
      </code>
    </td>
    
    <td>
      <code>
        http://<the node, as the guest reaches it>:<port>
      </code>
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        OTEL_EXPORTER_OTLP_PROTOCOL
      </code>
    </td>
    
    <td>
      <code>
        http/protobuf
      </code>
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        OTEL_EXPORTER_OTLP_HEADERS
      </code>
    </td>
    
    <td>
      <code>
        authorization=Bearer%20<token>
      </code>
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        OTEL_TRACES_EXPORTER
      </code>
    </td>
    
    <td>
      <code>
        otlp
      </code>
      
       where the node ships traces (<code>
        KINOTIC_TEMPO_URL
      </code>
      
      ), else <code>
        none
      </code>
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        OTEL_METRICS_EXPORTER
      </code>
    </td>
    
    <td>
      <code>
        otlp
      </code>
      
       where the node ships metrics (<code>
        KINOTIC_MIMIR_URL
      </code>
      
      ), else <code>
        none
      </code>
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        OTEL_LOGS_EXPORTER
      </code>
    </td>
    
    <td>
      <code>
        none
      </code>
      
       — logs ship through the files above
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        OTEL_SERVICE_NAME
      </code>
    </td>
    
    <td>
      The workload's name, unless the workload's own <code>
        environment
      </code>
      
       sets it
    </td>
  </tr>
</tbody>
</table>

The exporter variables are laid over the workload's own `environment` and `secrets`, so a workload cannot point its exporter elsewhere by setting them itself; the service name is the one variable the workload may set, since it is how its spans and metrics are grouped. The endpoint holds for the workload's life, restarts included, and is released when the workload is destroyed. Each receiver accepts only its own token, so a guest cannot push into another workload's stream. A workload electing telemetry on a node that ships neither signal runs without an endpoint.

### What the workload must do

Export over OTLP from that environment. An OpenTelemetry SDK configured from the environment — the Java agent, or the Node SDK with its default configuration — does so without any code of its own. The Kinotic runtimes instrument every service invocation through the OpenTelemetry API, so a Kinotic application whose process runs such an SDK ships a span per call, continuing the trace of the caller that invoked it. A runtime that ignores the variables ships nothing.

A deployed project needs nothing of its own: the `workload-runner` image preloads the Node SDK into the microservice process, started only when the endpoint variable is present and flushing its pending spans when the process is stopped. The SDK registers against the global OpenTelemetry API, which the project's own `@opentelemetry/api` — the one `@kinotic-ai/core` records through — resolves as long as it is the same major version and its minor version is no newer than the image's; patch versions play no part. A project whose copy is of a newer minor or another major records nothing, and the microservice's log says so as the process starts, naming both versions: pin the project's `@opentelemetry/api` to the image's minor version or an older one until the image is updated. A project that starts an SDK of its own finds the API already registered, so that SDK exports nothing: leave the bootstrap to the image.

A workload with `network.mode` `DISABLED` has no way to reach the endpoint, so a node refuses one that also elects telemetry rather than starting it silent.

### How a guest reaches its endpoint

<table>
<thead>
  <tr>
    <th>
      Provider
    </th>
    
    <th>
      The guest reaches the node at
    </th>
    
    <th>
      What the node does
    </th>
  </tr>
</thead>

<tbody>
  <tr>
    <td>
      <code>
        CLOUD_HYPERVISOR
      </code>
    </td>
    
    <td>
      The docker bridge gateway (<code>
        172.17.0.1
      </code>
      
       unless the daemon is configured otherwise)
    </td>
    
    <td>
      Binds the receiver to that address alone and opens the workload's port to the workload's address in the host firewall, above the floor that shields the node's own services from every guest
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        BOXLITE
      </code>
    </td>
    
    <td>
      boxlite's host alias <code>
        192.168.127.254
      </code>
      
      , whose proxy completes the connection over the host's loopback
    </td>
    
    <td>
      Binds the receiver to loopback and adds the alias to the workload's egress allowlist. boxlite's allowlist matches hosts rather than ports, so a workload holding an endpoint on a <code>
        BOXLITE
      </code>
      
       node can reach every loopback service of the node, not only its receiver
    </td>
  </tr>
</tbody>
</table>

The port is opened by the same per-workload rules as the workload's [egress](https://kinotic.ai/platform/configuration#workload-egress), so a `CLOUD_HYPERVISOR` node that does not deny egress by default refuses a workload electing telemetry, as it refuses one declaring `allowedHosts`.

### Identity and tenant

Every span and every metric arrives with these resource attributes, matching the labels on the workload's log streams:

<table>
<thead>
  <tr>
    <th>
      Attribute
    </th>
    
    <th>
      Value
    </th>
  </tr>
</thead>

<tbody>
  <tr>
    <td>
      <code>
        workload_id
      </code>
    </td>
    
    <td>
      The workload's id
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        vm_id
      </code>
    </td>
    
    <td>
      The provider's id for the micro VM
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        node_id
      </code>
    </td>
    
    <td>
      The vm-manager node the workload runs on
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        application_id
      </code>
    </td>
    
    <td>
      The workload's application, when it has one
    </td>
  </tr>
</tbody>
</table>

Traces and metrics are pushed with `X-Scope-OrgID` set to the organization id, or `kinotic-system` for system workloads with no organization — the same tenant the logs go to. Tempo and Mimir run multi-tenant (`multitenancy_enabled: true`, as the docker-compose stack and the Kubernetes deployment set them), so each organization's telemetry is kept apart the way Loki keeps its logs, and Tempo's metrics-generator writes the span metrics it derives — `traces_spanmetrics_calls_total`, `traces_spanmetrics_latency_bucket` — into the same tenant, carrying `application_id` and `workload_id` beside `service` so one application's RED metrics can be selected within its organization.

The platform servers name the backend each of their HTTP client spans called as its `peer.service` — `elasticsearch`, `loki`, `tempo`, or `mimir` — and the span metrics carry it as `peer_service`, so a query over the system tenant can select those calls or leave them out: `sum by (span_name) (rate(traces_spanmetrics_calls_total{peer_service!="elasticsearch"}[5m]))` charts the servers' work without the bare `GET` / `POST` spans of their Elasticsearch calls.

### Retention

Loki, Tempo and Mimir each keep 30 days of data and delete what is older: Loki's compactor deletes log chunks past `retention_period`, Tempo's compactor deletes trace blocks past `block_retention`, and Mimir's compactor deletes metric blocks past `compactor_blocks_retention_period`, all `720h`. The Kubernetes deployment sets them in `deployment/helm/observability/values-loki.yaml`, `values-tempo.yaml` and `deployment/helm/mimir/values.yaml`; the docker-compose stack and the development server, which runs the compose stack's config files, set them in `deployment/docker-compose/compose-otel.yml` (Loki's `-store.retention`), `tempo.yml` and `mimir.yml`. A workload's logs can go sooner, deleted with its record (see [Workload retention](https://kinotic.ai/platform/configuration#workload-retention)).

### Reading workload traces and metrics

The `TelemetryService` (`@kinotic-ai/management-api`, `Kinotic.telemetry`) searches traces (`searchTraces`, a TraceQL query over a time range), fetches one trace with all its spans within a time range of at most a day that covers it (`findTrace`), and evaluates PromQL (`queryMetrics`, a range query at a step). Each call names an organization: an organization participant may name only its own, and a system participant any, or none for the system's own telemetry. The tenant is the boundary; what a query selects within it is the caller's to decide. All three reply with the raw Tempo and Prometheus response bytes, which the TypeScript client parses, so its methods return the backends' JSON responses as objects.

The portal shows them on an application's **Observability** page: a trace search — by service, span name, errors, and duration — opening each trace on its own page, whose link carries the trace's time window, as a waterfall (a trace that comes back from that window without its root span, or with a span whose parent is missing, is looked up again over the day before the window's end) of its spans with their attributes, and the requests, errors, and latency of the calls the application's services handle (their server spans, so the calls a service makes, such as to Elasticsearch, stay out of its numbers) beside a free PromQL query, the errors chart leading to the traces with a failed span. The organization's **Observability** page has the same view across all of its applications or one of them, and so does the system console at **Organizations → (organization) → Observability**, with each application's view under **Applications → (application) → Observability**. The console's own **Observability** page, under System, reads the system tenant: the traces and metrics of the servers, the gateway, and the worker nodes themselves. The system server's reconciler runs outside tracing: its periodic scans and the passes it runs over records add no traces.

## Configuration

<table>
<thead>
  <tr>
    <th>
      Setting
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
        kinotic.managementApi.lokiUrl
      </code>
      
       / <code>
        KINOTIC_MANAGEMENTAPI_LOKIURL
      </code>
      
       (server)
    </td>
    
    <td>
      Loki HTTP API the server queries (default <code>
        http://localhost:3100
      </code>
      
      )
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        KINOTIC_LOKI_URL
      </code>
      
       (vm-manager)
    </td>
    
    <td>
      Loki HTTP API the node's Alloy pushes logs to; unset disables log shipping
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        kinotic.managementApi.tempoUrl
      </code>
      
       / <code>
        KINOTIC_MANAGEMENTAPI_TEMPOURL
      </code>
      
       (server)
    </td>
    
    <td>
      Tempo HTTP API the server queries (default <code>
        http://localhost:3200
      </code>
      
      )
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        kinotic.managementApi.mimirUrl
      </code>
      
       / <code>
        KINOTIC_MANAGEMENTAPI_MIMIRURL
      </code>
      
       (server)
    </td>
    
    <td>
      Mimir HTTP API the server queries, whose Prometheus API is under <code>
        /prometheus
      </code>
      
       (default <code>
        http://localhost:9009
      </code>
      
      )
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        KINOTIC_TEMPO_URL
      </code>
      
       (vm-manager)
    </td>
    
    <td>
      Base URL of the OTLP/HTTP endpoint the node's Alloy pushes traces to — Tempo's own (<code>
        http://tempo:4318
      </code>
      
      ), or a collector in front of it; unset disables trace shipping
    </td>
  </tr>
  
  <tr>
    <td>
      <code>
        KINOTIC_MIMIR_URL
      </code>
      
       (vm-manager)
    </td>
    
    <td>
      Base URL of the OTLP/HTTP endpoint the node's Alloy pushes metrics to — Mimir's own (<code>
        http://mimir:9009/otlp
      </code>
      
      ), or a collector in front of it; unset disables metric shipping
    </td>
  </tr>
</tbody>
</table>

The vm-manager resolves the Alloy binary from the `PATH`, downloading its pinned release when none is found. Both the download and Alloy's launch happen while the node starts up, before it registers and accepts workloads, so no workload operation waits on them. One Alloy process ships logs, traces, and metrics; a node configured for some of them runs it for those alone.


## Sitemap

See the full [sitemap](https://kinotic.ai/sitemap.md) for all pages.
