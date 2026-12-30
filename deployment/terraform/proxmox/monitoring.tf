# ── Monitoring ────────────────────────────────────────────────────────────────
# What tells the operators that something on the host is wrong: Alloy and Proxmox on the host send
# metrics to production's Mimir under a tenant of their own (host/install-monitoring.sh), and Grafana
# evaluates the alerts below over them, and over the logs of production's servers in Loki, and sends each by
# email and to a Teams channel. It is created once
# var.monitoring is set. It runs on the host it watches, so it cannot report the host itself, its power or its
# internet connection being down.

locals {
  monitoring_enabled = var.monitoring != null
  monitoring_tenant  = "dev-server"
  mimir_ip           = split("/", var.mimir_ip)[0]
  mimir_port         = 9009

  # Production's containers. A VM's memory reads as full on the host, whatever its guest uses.
  watched_guests = "type=\"lxc\",name!~\"stage-.*\""

  # Each alert's PromQL, or LogQL for one whose datasource is loki, which gives a value per thing it
  # watches, and the bound that value breaks when something is wrong. An urgent alert goes out at once, by email and to Teams; a daily one is
  # collected into one email a day.
  alerts = {
    monitoring-silent = {
      title     = "Monitoring has stopped receiving metrics"
      severity  = "urgent"
      expr      = "absent_over_time(node_load1[10m]) or absent_over_time(proxmox_vm_mem_bytes[10m])"
      breach    = "gt"
      threshold = 0
      for       = "2m"
      summary   = "No metrics from the host for 10 minutes, so no other alert can fire. Check alloy.service on the host and the mimir container."
    }
    store-down = {
      title     = "Loki, Tempo or Mimir is not answering"
      severity  = "urgent"
      expr      = "min by (name) (up{job=\"stores\"})"
      breach    = "lt"
      threshold = 1
      for       = "5m"
      summary   = "{{ $labels.name }} has not answered for 5 minutes."
    }
    server-down = {
      title     = "A Kinotic server is not answering"
      severity  = "urgent"
      expr      = "max by (name) (probe_success)"
      breach    = "lt"
      threshold = 1
      for       = "5m"
      summary   = "{{ $labels.name }} has failed its health check for 5 minutes."
    }
    kin-at-capacity = {
      title      = "Kin is turning people away"
      severity   = "urgent"
      datasource = "loki"
      # The words are those UseConversationService logs when it refuses a turn
      expr      = "sum by (service_name) (count_over_time({service_name=~\"kinotic-server-.*\"} |= \"refused: the server runs\" [10m]))"
      breach    = "gt"
      threshold = 0
      for       = "0s"
      # store-down reports a Loki that does not answer
      exec_error = "OK"
      summary    = "{{ $labels.service_name }} refused {{ printf \"%.0f\" $values.A.Value }} messages to Kin in 10 minutes: it ran as many turns at once as kinotic.domain.use.maxRunningTurns allows. Raise it if the container has memory to spare, or add a server. To open the conversations, run this in Grafana's Explore on Loki: {service_name=\"{{ $labels.service_name }}\"} |= \"refused: the server runs\""
    }
    server-errors = {
      title      = "A Kinotic server logged an error"
      severity   = "urgent"
      datasource = "loki"
      # Counted for each class that logged one, so an error of another class is sent while the first still fires.
      # The errors kin-at-capacity reports are left to it
      expr       = "sum by (service_name, scope_name) (count_over_time({service_name=~\"kinotic-server-.*\"} | severity_text=\"ERROR\" != \"refused: the server runs\" [10m]))"
      breach     = "gt"
      threshold  = 0
      for        = "0s"
      exec_error = "OK"
      summary    = "{{ $labels.service_name }} logged {{ printf \"%.0f\" $values.A.Value }} errors from {{ $labels.scope_name }} in 10 minutes. To read them, open Explore in Grafana, choose Loki, and run: {service_name=\"{{ $labels.service_name }}\"} | severity_text=\"ERROR\""
    }
    elasticsearch-health = {
      title     = "Elasticsearch is not green"
      severity  = "urgent"
      expr      = "max(elasticsearch_cluster_health_status{color=\"green\"})"
      breach    = "lt"
      threshold = 1
      for       = "5m"
      # A cluster with no elected master answers no health request, so there is nothing to read
      no_data = "Alerting"
      summary = "Production's cluster has not been green for 5 minutes: a node is down, copies of data are missing, or it has no elected master."
    }
    elasticsearch-snapshot-failed = {
      title     = "An Elasticsearch backup failed"
      severity  = "urgent"
      expr      = "sum(increase(elasticsearch_slm_stats_snapshots_failed_total[6h]))"
      breach    = "gt"
      threshold = 0.5
      for       = "0s"
      summary   = "The nightly snapshot failed or is incomplete."
    }
    elasticsearch-snapshot-missing = {
      title     = "No Elasticsearch backup in 26 hours"
      severity  = "urgent"
      expr      = "max(elasticsearch_slm_stats_snapshots_taken_total) - max(elasticsearch_slm_stats_snapshots_taken_total offset 26h)"
      breach    = "lt"
      threshold = 1
      for       = "10m"
      summary   = "The nightly snapshot policy has completed no snapshot in 26 hours."
    }
    backup-overdue = {
      title     = "A backup has not run in 26 hours"
      severity  = "urgent"
      expr      = "(time() - max by (name) (node_systemd_timer_last_trigger_seconds{name=~\"kinotic-.*-backup.timer\"})) / 3600"
      breach    = "gt"
      threshold = 26
      for       = "10m"
      summary   = "{{ $labels.name }} last ran {{ printf \"%.0f\" $values.A.Value }} hours ago."
    }
    unit-failed = {
      title     = "A service on the host failed"
      severity  = "urgent"
      expr      = "max by (name) (node_systemd_unit_state{state=\"failed\"})"
      breach    = "gt"
      threshold = 0
      for       = "2m"
      summary   = "{{ $labels.name }} is in the failed state. A backup that fails shows up here. See: journalctl -u {{ $labels.name }}"
    }
    container-memory = {
      title     = "A container is almost out of memory"
      severity  = "urgent"
      expr      = "100 * max by (name) (proxmox_vm_mem_bytes{${local.watched_guests}}) / max by (name) (proxmox_vm_maxmem_bytes{${local.watched_guests}})"
      breach    = "gt"
      threshold = 85
      for       = "10m"
      summary   = "{{ $labels.name }} uses {{ printf \"%.0f\" $values.A.Value }}% of its memory limit. Linux kills it at 100%."
    }
    container-cpu = {
      title     = "A container's CPU is pinned"
      severity  = "urgent"
      expr      = "100 * max by (name) (avg_over_time(proxmox_vm_cpu_percent{${local.watched_guests}}[10m]))"
      breach    = "gt"
      threshold = 90
      for       = "2m"
      summary   = "{{ $labels.name }} has used {{ printf \"%.0f\" $values.A.Value }}% of its CPUs for 10 minutes."
    }
    container-restarted = {
      title     = "A container stopped by itself and was restarted"
      severity  = "urgent"
      expr      = "(time() - max by (name) (kinotic_container_restarted_timestamp_seconds{name!~\"stage-.*\"})) / 60"
      breach    = "lt"
      threshold = 30
      for       = "0s"
      summary   = "kinotic-keepalive restarted {{ $labels.name }}. Its log is /var/log/kinotic/{{ $labels.name }}.log on the host."
    }
    out-of-memory = {
      title     = "Linux killed a process that ran out of memory"
      severity  = "urgent"
      expr      = "sum(increase(node_vmstat_oom_kill[30m]))"
      breach    = "gt"
      threshold = 0.5
      for       = "0s"
      summary   = "journalctl -k -g oom on the host names the container."
    }
    host-memory = {
      title     = "The host is almost out of memory"
      severity  = "urgent"
      expr      = "100 * max(node_memory_MemAvailable_bytes / node_memory_MemTotal_bytes)"
      breach    = "lt"
      threshold = 8
      for       = "10m"
      summary   = "{{ printf \"%.0f\" $values.A.Value }}% of the host's memory is available."
    }
    host-cpu = {
      title     = "The host's CPU is pinned"
      severity  = "urgent"
      expr      = "100 * (1 - avg(rate(node_cpu_seconds_total{mode=\"idle\"}[10m])))"
      breach    = "gt"
      threshold = 90
      for       = "10m"
      summary   = "The host has used {{ printf \"%.0f\" $values.A.Value }}% of its CPU for 20 minutes."
    }
    temperature = {
      title    = "The host is running hot"
      severity = "urgent"
      # Each bound is the part's own: the CPU throttles at 95°C, a drive at about 80°C
      expr      = "max by (chip_name) (node_hwmon_temp_celsius * on (chip) group_left (chip_name) node_hwmon_chip_names{chip_name=\"k10temp\"}) / 90 or max by (chip_name) (node_hwmon_temp_celsius * on (chip) group_left (chip_name) node_hwmon_chip_names{chip_name=\"nvme\"}) / 75"
      breach    = "gt"
      threshold = 1
      for       = "5m"
      summary   = "{{ if eq $labels.chip_name \"nvme\" }}An SSD is above 75°C{{ else }}The CPU is above 90°C{{ end }}. Check the fans."
    }
    zfs-pool = {
      title     = "An Elasticsearch drive has a fault"
      severity  = "urgent"
      expr      = "max by (zpool) (node_zfs_zpool_state{state!=\"online\"})"
      breach    = "gt"
      threshold = 0
      for       = "2m"
      summary   = "ZFS pool {{ $labels.zpool }} is not online. See: zpool status {{ $labels.zpool }}"
    }
    disk-space = {
      title     = "A disk is filling up"
      severity  = "daily"
      expr      = "100 * max by (disk) (label_replace(proxmox_storage_used_bytes / proxmox_storage_total_bytes, \"disk\", \"$1\", \"storage\", \"(.*)\") or label_replace(1 - node_filesystem_avail_bytes{mountpoint=~\"/|/es./data\"} / node_filesystem_size_bytes, \"disk\", \"$1\", \"mountpoint\", \"(.*)\"))"
      breach    = "gt"
      threshold = 75
      for       = "30m"
      summary   = "{{ $labels.disk }} is {{ printf \"%.0f\" $values.A.Value }}% full."
    }
    memory-growth = {
      title    = "A container's memory keeps growing"
      severity = "daily"
      # A container up for less than two days is still filling its caches, and two days of readings are what
      # the forecast is made from
      expr      = "100 * max by (name) (predict_linear(proxmox_vm_mem_bytes{${local.watched_guests}}[2d], 7 * 86400) and proxmox_vm_uptime_seconds > 2 * 86400 and proxmox_vm_mem_bytes offset 2d) / max by (name) (proxmox_vm_maxmem_bytes{${local.watched_guests}})"
      breach    = "gt"
      threshold = 100
      for       = "1h"
      summary   = "At the rate of the last two days, {{ $labels.name }} reaches its memory limit within a week."
    }
    store-errors = {
      title    = "Loki, Tempo or Mimir keeps failing at its upkeep"
      severity = "daily"
      expr = join(" or ", [for metric in [
        "tempodb_blocklist_tenant_index_errors_total",
        "cortex_compactor_runs_failed_total{reason=\"error\"}",
        "loki_boltdb_shipper_compact_tables_operation_total{status=\"failure\"}",
      ] : "sum by (name) (increase(${metric}[1h]))"])
      breach    = "gt"
      threshold = 3
      for       = "30m"
      summary   = "{{ $labels.name }} failed {{ printf \"%.0f\" $values.A.Value }} times in an hour to index or compact what it stores, so older data may not be found. Its log is /var/log/kinotic/{{ $labels.name }}.log."
    }
    certificate-expiry = {
      title     = "A certificate expires soon"
      severity  = "daily"
      expr      = "(min by (name) (probe_ssl_earliest_cert_expiry) - time()) / 86400"
      breach    = "lt"
      threshold = 14
      for       = "1h"
      summary   = "The certificate of {{ $labels.name }} expires in {{ printf \"%.0f\" $values.A.Value }} days. certbot renews it 30 days ahead, so its renewal is failing."
    }
  }

  # Grafana evaluates each alert once a minute: A is the query, and B is true while A breaks its bound
  alert_rules = [for uid, alert in local.alerts : {
    uid          = uid
    title        = alert.title
    condition    = "B"
    for          = alert.for
    noDataState  = try(alert.no_data, "OK")
    execErrState = try(alert.exec_error, "Alerting")
    labels       = { severity = alert.severity }
    annotations  = { summary = alert.summary }
    data = [
      {
        refId             = "A"
        datasourceUid     = try(alert.datasource, "mimir")
        relativeTimeRange = { from = 600, to = 0 }
        # Loki takes its query type by name, where Mimir's is the instant flag
        model = merge({ refId = "A", instant = true, expr = alert.expr },
        try(alert.datasource, "mimir") == "loki" ? { queryType = "instant" } : {})
      },
      {
        refId             = "B"
        datasourceUid     = "__expr__"
        relativeTimeRange = { from = 0, to = 0 }
        model = {
          refId      = "B"
          type       = "threshold"
          expression = "A"
          conditions = [{ evaluator = { type = alert.breach, params = [alert.threshold] } }]
        }
      },
    ]
  }]

  # Grafana puts grafana.env's values in place of $ALERT_EMAILS and $TEAMS_WEBHOOK_URL, and reads $$ as $
  email_receiver = {
    uid      = "email"
    type     = "email"
    settings = { addresses = "$ALERT_EMAILS", singleEmail = true }
  }

  grafana_files = {
    "provisioning/datasources/mimir.yaml" = yamlencode({
      apiVersion = 1
      datasources = [{
        uid            = "mimir"
        name           = "Mimir"
        type           = "prometheus"
        url            = "http://${local.mimir_ip}:${local.mimir_port}/prometheus"
        isDefault      = true
        jsonData       = { httpHeaderName1 = "X-Scope-OrgID", timeInterval = "30s" }
        secureJsonData = { httpHeaderValue1 = local.monitoring_tenant }
      }]
    })
    # The tenant production's servers send their own logs to
    "provisioning/datasources/loki.yaml" = yamlencode({
      apiVersion = 1
      datasources = [{
        uid  = "loki"
        name = "Loki"
        type = "loki"
        url  = "http://${split("/", var.loki_ip)[0]}:3100"
        jsonData = {
          httpHeaderName1 = "X-Scope-OrgID"
          # A link beside each message Kin refused, to its conversation in the system console, which has a page
          # for a conversation that builds an application and has had an answer. Grafana reads $$ as $
          derivedFields = [{
            name            = "conversation"
            matcherRegex    = "Chat turn of conversation (\\S+) refused"
            url             = "https://${local.stacks["production"].azure.console_hostname}/builder-reviews/$$${__value.raw}"
            urlDisplayLabel = "Open the conversation"
          }]
        }
        secureJsonData = { httpHeaderValue1 = "kinotic-system" }
      }]
    })
    "provisioning/dashboards/dashboards.yaml" = yamlencode({
      apiVersion = 1
      providers  = [{ name = "kinotic", type = "file", options = { path = "/etc/grafana/provisioning/dashboards" } }]
    })
    "provisioning/dashboards/server.json" = file("${path.module}/dashboards/server.json")
    "kinotic/start.sh"                    = file("${path.module}/grafana/start.sh")
    "provisioning/alerting/alerts.yaml" = yamlencode({
      apiVersion = 1
      groups     = [{ orgId = 1, name = "server", folder = "Alerts", interval = "1m", rules = local.alert_rules }]
      contactPoints = [
        { orgId = 1, name = "urgent", receivers = [
          local.email_receiver,
          # Grafana's own Teams type takes no logo, so this posts the card it would, with Kinotic's above the title
          { uid = "teams", type = "webhook", settings = {
            url     = "$TEAMS_WEBHOOK_URL"
            payload = { template = replace(file("${path.module}/grafana/teams-card.tmpl"), "$", "$$") }
          } },
        ] },
        { orgId = 1, name = "daily", receivers = [merge(local.email_receiver, { uid = "email-daily" })] },
      ]
      policies = [{
        orgId           = 1
        receiver        = "urgent"
        group_by        = ["alertname"]
        group_wait      = "30s"
        group_interval  = "5m"
        repeat_interval = "12h"
        routes = [{
          receiver        = "daily"
          object_matchers = [["severity", "=", "daily"]]
          group_by        = ["severity"]
          group_wait      = "5m"
          group_interval  = "24h"
          repeat_interval = "24h"
        }]
      }]
    })
  }

  monitoring_containers = local.monitoring_enabled ? {
    grafana = {
      vm_id         = 125
      description   = "Grafana on :3000, with a login: the host's dashboard, and the alerts it sends by email and to Teams"
      image         = proxmox_oci_image.grafana[0].id
      cores         = 1
      memory        = 1024
      order         = 25
      start_on_boot = true
      run_once      = false
      interfaces    = [{ bridge = var.bridge, address = var.monitoring.grafana_ip, gateway = var.gateway }]
      # Each directory of files is a mount of its own, so that it is owned by the container's user, as
      # unpacking the image over it requires
      mounts = concat(
        [{ volume = "${local.data_root}/grafana", path = "/var/lib/grafana", read_only = false }],
        [for dir in ["provisioning/alerting", "provisioning/dashboards", "provisioning/datasources", "kinotic"] :
          { volume = "${local.config_root}/grafana/${dir}", path = "/etc/grafana/${dir}", read_only = true }
        ]
      )
      entrypoint = "sh /etc/grafana/kinotic/start.sh"
      image_env = {
        PATH                  = "/usr/share/grafana/bin:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
        GF_PATHS_CONFIG       = "/etc/grafana/grafana.ini"
        GF_PATHS_DATA         = "/var/lib/grafana"
        GF_PATHS_HOME         = "/usr/share/grafana"
        GF_PATHS_LOGS         = "/var/log/grafana"
        GF_PATHS_PLUGINS      = "/var/lib/grafana/plugins"
        GF_PATHS_PROVISIONING = "/etc/grafana/provisioning"
      }
      env = {
        GF_SERVER_ROOT_URL                        = "http://${split("/", var.monitoring.grafana_ip)[0]}:3000"
        GF_DASHBOARDS_DEFAULT_HOME_DASHBOARD_PATH = "/etc/grafana/provisioning/dashboards/server.json"
        GF_ANALYTICS_REPORTING_ENABLED            = "false"
        GF_PLUGINS_PREINSTALL_DISABLED            = "true"
        # The first two are Grafana's default, and the last is where grafana/start.sh puts the alert email with
        # Kinotic's look; each is read from /usr/share/grafana/public, and a later file replaces an earlier one
        GF_EMAILS_TEMPLATES_PATTERN = "emails/*.html,emails/*.txt,../../../../var/lib/grafana/kinotic-emails/*.html"
        GF_SMTP_ENABLED             = "true"
        GF_SMTP_HOST                = "smtp.azurecomm.net:587"
        GF_SMTP_STARTTLS_POLICY     = "MandatoryStartTLS"
        GF_SMTP_FROM_ADDRESS        = local.azure.email_sender_address
        GF_SMTP_FROM_NAME           = "Kinotic alerts"
      }
      privileged_ports = false
      # The admin password, the email service's credentials and where the alerts go (generate-monitoring-secrets.sh)
      secrets_env = "${var.secrets_dir}/grafana.env"
      files       = local.grafana_files
      uid         = 472
      gid         = 0
      wait_for    = null
      verify      = "curl -sf http://${split("/", var.monitoring.grafana_ip)[0]}:3000/api/health >/dev/null"
      timeout     = 300
    }
  } : {}

  # Production's servers and the license key server, each copy by its address
  health_urls = merge(
    { for entry in flatten([for name, server in module.stack["production"].servers : [
      for i, address in server.addresses : { name = i == 0 ? name : "${name}-${i + 1}", url = "https://${address}/health" }
    ]]) : entry.name => entry.url },
    { license-key-server = "https://${local.license_server_ip}:${local.license_server.port}/health" }
  )
}

resource "proxmox_oci_image" "grafana" {
  count = local.monitoring_enabled ? 1 : 0

  node_name    = var.proxmox_node
  datastore_id = var.files_datastore_id
  reference    = "docker.io/grafana/grafana:${var.grafana_version}"
}

resource "proxmox_virtual_environment_file" "monitoring" {
  for_each = local.monitoring_enabled ? {
    "kinotic-install-monitoring.sh" = file("${path.module}/host/install-monitoring.sh")
    "kinotic.alloy" = templatefile("${path.module}/host/kinotic.alloy.tftpl", {
      mimir_url         = "http://${local.mimir_ip}:${local.mimir_port}"
      tenant            = local.monitoring_tenant
      metrics_dir       = "${var.data_dir}/state/metrics"
      elasticsearch_url = module.stack["production"].elasticsearch_url
      health_urls       = local.health_urls
      stores = {
        loki  = "${split("/", var.loki_ip)[0]}:3100"
        tempo = "${split("/", var.tempo_ip)[0]}:3200"
        mimir = "${local.mimir_ip}:${local.mimir_port}"
      }
    })
  } : {}

  content_type = "snippets"
  datastore_id = var.files_datastore_id
  node_name    = var.proxmox_node

  source_raw {
    file_name = each.key
    data      = each.value
  }
}

# Installs or updates the host's half whenever its script or its config changes
resource "terraform_data" "monitoring" {
  count = local.monitoring_enabled ? 1 : 0

  triggers_replace = { for name, f in proxmox_virtual_environment_file.monitoring : name => sha256(f.source_raw[0].data) }

  provisioner "local-exec" {
    command = "ssh -o BatchMode=yes root@${var.proxmox_host} bash ${var.snippets_dir}/kinotic-install-monitoring.sh ${var.snippets_dir}/kinotic.alloy ${local.mimir_ip} ${local.mimir_port} ${local.monitoring_tenant}"
  }
}
