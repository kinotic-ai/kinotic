# ── One Kinotic stack ─────────────────────────────────────────────────────────
# Everything a stack runs on its own: the Elasticsearch nodes, OpenFGA with its database, Loki,
# Tempo and Mimir, the one-shot migration, the three servers, and Summit 42 when the stack's Azure
# root enables it. The stack's Elasticsearch, OpenFGA, migration and servers live on its own
# private network, behind the shared edge;
# its stores live on the LAN, where its nodes reach them. This module creates nothing: the root
# creates the containers, their images and the files they read from the maps it returns, together
# with the containers every stack shares.

locals {
  loki_ip  = split("/", var.loki_ip)[0]
  tempo_ip = split("/", var.tempo_ip)[0]
  mimir_ip = split("/", var.mimir_ip)[0]

  private_prefix       = split("/", var.private_cidr)[1]
  private_gateway      = cidrhost(var.private_cidr, 1)
  es_ips               = [for i in range(length(var.es_data_dirs)) : cidrhost(var.private_cidr, 11 + i)]
  migration_private_ip = cidrhost(var.private_cidr, 21)
  gitea_private_ip     = cidrhost(var.private_cidr, 27)
  config_root          = "${var.data_dir}/config"
  data_root            = "${var.data_dir}/data"
  compose_dir          = "${path.module}/../../../../docker-compose"

  # The management server's private address and port, which Gitea's push webhooks are delivered to
  management_webhook_address = "${cidrhost(var.private_cidr, 20)}:58503"

  # The cluster is healthy once every node has joined; the migration and the servers wait for it,
  # and the host reaches the private network directly
  es_healthy = "curl -sf 'http://${local.es_ips[0]}:9200/_cluster/health?wait_for_nodes=${length(local.es_ips)}&wait_for_status=yellow&timeout=30s' >/dev/null"

  # OpenFGA, its database and the one-shot containers that prepare them
  openfga_ip         = cidrhost(var.private_cidr, 15)
  openfga_migrate_ip = cidrhost(var.private_cidr, 16)
  openfga_init_ip    = cidrhost(var.private_cidr, 17)
  openfga_db_ip      = cidrhost(var.private_cidr, 18)
  # Postgres listens on TCP only once its initialization is done, so a connection is readiness
  openfga_db_listening = "timeout 2 bash -c 'exec 3<>/dev/tcp/${local.openfga_db_ip}/5432'"
  # OpenFGA's database, which admits every connection without a password: the private network is
  # the isolation, the decision Elasticsearch runs under, so there is no password to place.
  # plan_cache_mode has Postgres plan each of the engine's prepared statements for its values, as
  # compose.openfga.yml explains
  openfga_datastore_env = {
    OPENFGA_DATASTORE_ENGINE = "postgres"
    OPENFGA_DATASTORE_URI    = "postgres://openfga@${local.openfga_db_ip}:5432/openfga?sslmode=disable&plan_cache_mode=force_custom_plan"
  }
  # The engine's API, which no preshared key guards: the private network is the isolation here as
  # it is for its database and for Elasticsearch
  openfga_url     = "http://${local.openfga_ip}:8080"
  openfga_healthy = "curl -sf ${local.openfga_url}/healthz >/dev/null"
  # The system store is listed, which also takes a healthy engine
  openfga_system_store_exists = "curl -sf '${local.openfga_url}/stores?name=kinotic-system' | grep -Eq '\"name\":[[:space:]]*\"kinotic-system\"'"
  # Creates the system store, the one store named kinotic-system that every server looks up by
  # name and never creates, unless the engine has it. Store names are not unique, so the listing is
  # checked first, and a listing that fails stops the script rather than creating a second store
  openfga_init_script = <<-EOT
    #!/bin/sh
    set -e
    stores=$(curl -sf '${local.openfga_url}/stores?name=kinotic-system')
    if echo "$stores" | grep -Eq '"name":[[:space:]]*"kinotic-system"'; then
      echo 'The system store kinotic-system exists'
    else
      curl -sf -X POST '${local.openfga_url}/stores' -H 'Content-Type: application/json' -d '{"name":"kinotic-system"}'
      echo; echo 'Created the system store kinotic-system'
    fi
  EOT

  # Loki, Tempo and Mimir run the compose stack's config files, with the compose service
  # names replaced by the containers' addresses, which the servers and the nodes reach them at
  service_urls = {
    "http://loki:3100"  = "http://${local.loki_ip}:3100"
    "http://mimir:9009" = "http://${local.mimir_ip}:9009"
    "http://tempo:3200" = "http://${local.tempo_ip}:3200"
  }
  tempo_config = replace(file("${local.compose_dir}/tempo.yml"), "http://mimir:9009", local.service_urls["http://mimir:9009"])

  es_nodes = { for i, dir in var.es_data_dirs : "es-${i + 1}" => {
    vm_id    = 101 + i + var.vmid_offset
    ip       = local.es_ips[i]
    data_dir = dir
  } }

  # Every setting the docker image turns into -E flags. Security is off: the cluster is
  # reachable only on the private network, from the containers on it and the host.
  # -XX:-UseBASE64Intrinsics is Elastic's mitigation for CVE-2026-114938 until a release bundles a fixed JDK.
  # With action.auto_create_index off, a write to an index that does not exist fails rather than creating it
  # with mappings guessed from the document: every index is created by a migration or by publishing an entity
  # definition, so a missing one was deleted.
  es_env = merge({
    "cluster.name"             = "${var.name_prefix}kinotic"
    "node.roles"               = "master,data,ingest,transform"
    "xpack.security.enabled"   = "false"
    "action.auto_create_index" = "false"
    "ES_JAVA_OPTS"             = "-Xms${var.sizing.es_memory_mb / 2}m -Xmx${var.sizing.es_memory_mb / 2}m -XX:-UseBASE64Intrinsics"
    }, length(local.es_ips) == 1 ? {
    "discovery.type" = "single-node"
    } : {
    "cluster.initial_master_nodes" = join(",", keys(local.es_nodes))
    "discovery.seed_hosts"         = join(",", local.es_ips)
  })

  es_containers = { for name, node in local.es_nodes : "${var.name_prefix}${name}" => {
    vm_id            = node.vm_id
    description      = "Elasticsearch ${var.name_prefix}${name}: master-eligible, data on ${node.data_dir}"
    image            = "elasticsearch"
    cores            = var.sizing.es_cores
    memory           = var.sizing.es_memory_mb
    order            = 10
    start_on_boot    = true
    run_once         = false
    interfaces       = [{ bridge = var.private_network, address = "${node.ip}/${local.private_prefix}", gateway = local.private_gateway }]
    mounts           = [{ volume = node.data_dir, path = "/usr/share/elasticsearch/data", read_only = false }]
    entrypoint       = var.images.elasticsearch.entrypoint
    image_env        = var.images.elasticsearch.env
    env              = merge(local.es_env, { "node.name" = name })
    privileged_ports = false
    secrets_env      = null
    files            = {}
    uid              = 1000
    gid              = 0
    wait_for         = null
    verify           = null
    done_while       = null
    timeout          = 300
  } }

  management_env = {
    # the management server's API as a browser reaches it
    KINOTIC_MANAGEMENTAPI_APIBASEURL = "https://${var.azure.api_hostname}"
    KINOTIC_MANAGEMENTAPI_LOKIURL    = local.service_urls["http://loki:3100"]
    KINOTIC_MANAGEMENTAPI_TEMPOURL   = local.service_urls["http://tempo:3200"]
    KINOTIC_MANAGEMENTAPI_MIMIRURL   = local.service_urls["http://mimir:9009"]
    # the Turnstile site the portal's sign-up and find-my-organizations forms present; its secret is in secrets.yml
    KINOTIC_MANAGEMENTSERVER_TURNSTILE_SITEKEY = var.azure.turnstile_site_key
  }

  # Where the management and system servers reach the stack's Gitea, which hosts the repositories of
  # organizations that have not linked GitHub; its passwords are in each server's gitea.yml. Nothing
  # outside the private network reaches Gitea: a person's Git client and a deployment's sync workload
  # clone and push through the management server's /git, which checks the token each presents, one
  # the system issued for that repository, and forwards to Gitea with a credential of its own.
  gitea_env = {
    KINOTIC_MANAGEMENTAPI_GITEA_APIURL             = "http://${local.gitea_private_ip}:3000"
    KINOTIC_MANAGEMENTAPI_GITEA_WORKLOADGITBASEURL = "https://${var.azure.api_hostname}/git"
    KINOTIC_MANAGEMENTAPI_GITEA_WEBHOOKBASEURL     = "https://${local.management_webhook_address}"
  }

  # The three servers, and Summit 42 when the stack's Azure root enables it, by image name. Each
  # serves on its own port on the private network, behind the edge, under the hostnames its
  # certificate carries, and adds what is its alone to the environment every server shares.
  servers = merge({
    kinotic-server-management = {
      vm_id       = 121 + var.vmid_offset
      private_ip  = cidrhost(var.private_cidr, 20)
      port        = 58503
      hostnames   = [var.azure.api_hostname]
      description = "the organizations' API: the portal, the CLI, MCP hosts, the GitHub webhook"
      env         = merge(local.management_env, local.gitea_env)
    }
    kinotic-server-system = {
      vm_id       = 122 + var.vmid_offset
      private_ip  = cidrhost(var.private_cidr, 22)
      port        = 58504
      hostnames   = [var.azure.system_api_hostname]
      description = "the system's own API: the system console, the nodes' vm-manager"
      env = merge(local.gitea_env, {
        KINOTIC_MANAGEMENTAPI_SYSTEMAPIBASEURL = "https://${var.azure.system_api_hostname}"
        KINOTIC_SYSTEMSERVER_CONSOLEBASEURL    = "https://${var.azure.console_hostname}"
        # What a workload dials, by the name its certificate carries, and the one destination its
        # egress policy permits; the node pins every server's name to the edge's LAN address
        # (hosts_entry)
        KINOTIC_SYSTEMAPI_DEPLOYMENT_MANAGEMENTSERVER_HOST = var.azure.api_hostname
        KINOTIC_SYSTEMAPI_DEPLOYMENT_MANAGEMENTSERVER_PORT = tostring(var.public_port)
        KINOTIC_SYSTEMAPI_DEPLOYMENT_APPSERVER_HOST        = var.azure.apps_api_domain
        KINOTIC_SYSTEMAPI_DEPLOYMENT_APPSERVER_PORT        = tostring(var.public_port)
        KINOTIC_MANAGEMENTAPI_LOKIURL                      = local.service_urls["http://loki:3100"]
        KINOTIC_MANAGEMENTAPI_TEMPOURL                     = local.service_urls["http://tempo:3200"]
        KINOTIC_MANAGEMENTAPI_MIMIRURL                     = local.service_urls["http://mimir:9009"]
      })
    }
    kinotic-server-app = {
      vm_id       = 123 + var.vmid_offset
      private_ip  = cidrhost(var.private_cidr, 23)
      port        = 58505
      hostnames   = [var.azure.apps_api_domain, "*.${var.azure.apps_api_domain}"]
      description = "every application's API, at <organizationId>--<applicationId>.${var.azure.apps_api_domain}"
      env = {
        # the app server provisions no organization's record, and holds no DNS token to do it with
        KINOTIC_DOMAIN_PUBLISHEDSITES_CLOUDFLARE_ENABLED = "false"
      }
    }
    },
    # A member of the cluster that runs the management server's modules in process, so it reads the
    # management server's secrets and takes its environment, with its own certificate. Its UI is on
    # the sites Worker, which redeploy.sh uploads it to.
    { for hostname in compact([try(var.azure.summit42_api_hostname, null)]) : "summit-42" => {
      vm_id       = 125 + var.vmid_offset
      private_ip  = cidrhost(var.private_cidr, 24)
      port        = 8080
      hostnames   = [hostname]
      description = "the app builder's services and its email sign-up"
      image       = "kinoticai/summit-42:${var.summit42_version}"
      mounts = [
        { volume = "${var.secrets_dir}/${var.name_prefix}kinotic-server-management", path = "/etc/kinotic", read_only = true },
        { volume = "${var.secrets_dir}/${var.name_prefix}summit-42/certs", path = "/etc/summit-42/certs", read_only = true },
      ]
      env = merge(local.management_env, {
        SUMMIT42_UIBASEURL = "https://${var.azure.summit42_hostname}"
        # The management server's dev-server profile, which Summit 42's image does not carry
        SPRING_CONFIG_IMPORT                                    = "optional:file:/etc/kinotic/secrets.yml"
        KINOTIC_DOMAIN_SYSTEMSECRETS_JWTSIGNINGKEYSPATH         = "/etc/kinotic/platform-secrets/jwt-signing-keys"
        KINOTIC_DOMAIN_SECRETSTORAGE_BACKEND                    = "AZURE"
        KINOTIC_MANAGEMENTAPI_ENTITYDEFINITION_NUMBEROFSHARDS   = "1"
        KINOTIC_MANAGEMENTAPI_ENTITYDEFINITION_NUMBEROFREPLICAS = "1"
        SUMMIT42_SSL_ENABLED                                    = "true"
        SUMMIT42_SSL_CERTPATH                                   = "/etc/summit-42/certs/fullchain.pem"
        SUMMIT42_SSL_KEYPATH                                    = "/etc/summit-42/certs/privkey.pem"
      })
  } })

  # The stack's own images by container name: each server's, Kinotic's three tagged kinotic_version,
  # and kinotic-migration's. Another stack's file of the same image and tag is a different file, so
  # a prefixed stack names its own.
  kinotic_images = { for name, reference in merge(
    { for name, server in local.servers : name => try(server.image, "kinoticai/${name}:${var.kinotic_version}") },
    { kinotic-migration = "kinoticai/kinotic-migration:${var.kinotic_version}" }
    ) : "${var.name_prefix}${name}" => {
    reference = reference
    file_name = var.name_prefix == "" ? null : "${var.name_prefix}${replace(basename(reference), ":", "_")}.tar"
  } }

  # The non-secret half of what every server's environment shares: the compose services', the
  # Azure root's outputs, and the addresses only this stack knows. The secret half is merged on
  # the host. -XX:-UseBASE64Intrinsics keeps Base64 off the AVX-512 decode intrinsic of
  # CVE-2026-114938, which this host's CPU runs; the images' Liberica JRE is 25.0.5, before the fix in
  # 25.0.5.1
  server_env = merge(var.azure.dev_server_env, merge([for i, ip in local.es_ips : {
    "KINOTIC_DOMAIN_ELASTICCONNECTIONS_${i}_SCHEME" = "http"
    "KINOTIC_DOMAIN_ELASTICCONNECTIONS_${i}_HOST"   = ip
    "KINOTIC_DOMAIN_ELASTICCONNECTIONS_${i}_PORT"   = "9200"
    }]...),
    # A single node has nowhere to put a replica, so an entity's index would never leave yellow
    length(local.es_ips) == 1 ? { KINOTIC_MANAGEMENTAPI_ENTITYDEFINITION_NUMBEROFREPLICAS = "0" } : {}, {
      SPRING_PROFILES_ACTIVE                                                              = "dev-server"
      BPL_JVM_HEAD_ROOM                                                                   = "10"
      JAVA_TOOL_OPTIONS                                                                   = "-XX:-UseBASE64Intrinsics -XX:MaxDirectMemorySize=512m -javaagent:/workspace/BOOT-INF/classes/opentelemetry-javaagent.jar --add-opens=java.base/java.nio=ALL-UNNAMED --add-opens=java.base/java.util=ALL-UNNAMED --add-opens=java.base/java.lang=ALL-UNNAMED --add-opens=java.base/java.lang.invoke=ALL-UNNAMED"
      KINOTIC_MAX_OFF_HEAP_MEMORY                                                         = "419430400"
      KINOTIC_DOMAIN_EMAIL_ENABLED                                                        = "true"

      # Every application's API host and the portal, as a browser reaches them; the emailed
      # verification and invite links open in the portal
      KINOTIC_DOMAIN_APPAPIBASEURL = "https://${var.azure.apps_api_domain}"
      KINOTIC_DOMAIN_PORTALBASEURL = "https://${var.azure.portal_hostname}"

      # The authorization engine, whose system store openfga-init created
      KINOTIC_AUTHZ_APIURL = local.openfga_url

      # The servers find each other over their private addresses and form one Ignite cluster
      KINOTIC_IGNITE_DISCOVERYTYPE  = "LOCAL"
      KINOTIC_IGNITE_LOCALADDRESSES = join(",", [for server in local.servers : "${server.private_ip}:47500"])

      # No collector: the agent exports each signal to its store's OTLP endpoint, under the
      # system tenant, which is what the compose collector stamps on the servers' telemetry
      OTEL_TRACES_EXPORTER                = "otlp"
      OTEL_METRICS_EXPORTER               = "otlp"
      OTEL_LOGS_EXPORTER                  = "otlp"
      OTEL_EXPORTER_OTLP_PROTOCOL         = "http/protobuf"
      OTEL_EXPORTER_OTLP_TRACES_ENDPOINT  = "http://${local.tempo_ip}:4318/v1/traces"
      OTEL_EXPORTER_OTLP_METRICS_ENDPOINT = "http://${local.mimir_ip}:9009/otlp/v1/metrics"
      OTEL_EXPORTER_OTLP_LOGS_ENDPOINT    = "http://${local.loki_ip}:3100/otlp/v1/logs"
      OTEL_EXPORTER_OTLP_HEADERS          = "X-Scope-OrgID=kinotic-system"
      # jvm.buffer.* and jvm.system.cpu.*, which the agent gates behind this flag
      OTEL_INSTRUMENTATION_RUNTIME_TELEMETRY_EMIT_EXPERIMENTAL_TELEMETRY = "true"
      # Bridges Micrometer's global registry, where Vert.x registers its HTTP, WebSocket, event bus and pool meters
      OTEL_INSTRUMENTATION_MICROMETER_ENABLED = "true"
      # Names the bare transport spans under each Elasticsearch call and each Loki, Tempo and Mimir query
      OTEL_INSTRUMENTATION_COMMON_PEER_SERVICE_MAPPING = join(",", concat(
        [for ip in local.es_ips : "${ip}:9200=elasticsearch"],
        ["${local.loki_ip}:3100=loki", "${local.tempo_ip}:3200=tempo", "${local.mimir_ip}:9009=mimir"]
      ))
  })

  server_containers = { for name, server in local.servers : "${var.name_prefix}${name}" => {
    vm_id         = server.vm_id
    description   = "${var.name_prefix}${name}: ${server.description}; on :${server.port} with TLS, behind the edge"
    image         = "${var.name_prefix}${name}"
    cores         = var.sizing.server_cores
    memory        = var.sizing.server_memory_mb
    order         = 30
    start_on_boot = true
    run_once      = false
    # The private network alone, for Elasticsearch, the other servers and the edge; the host
    # routes and source-NATs the rest, Azure and the stores on the LAN among it
    interfaces = [{ bridge = var.private_network, address = "${server.private_ip}/${local.private_prefix}", gateway = local.private_gateway }]
    # secrets.yml, the JWT key set and the certificate, placed by sync-secrets.sh and certbot
    mounts     = try(server.mounts, [{ volume = "${var.secrets_dir}/${var.name_prefix}${name}", path = "/etc/kinotic", read_only = true }])
    entrypoint = var.images.cnb.entrypoint
    image_env  = var.images.cnb.env
    env = merge(local.server_env, server.env, {
      KINOTIC_IGNITE_LOCALADDRESS = server.private_ip
      OTEL_SERVICE_NAME           = "${var.name_prefix}${name}"
      OTEL_RESOURCE_ATTRIBUTES    = "service.name=${var.name_prefix}${name},service.instance.id=${var.name_prefix}${name}-${server.vm_id}"
    })
    secrets_env      = "${var.secrets_dir}/${var.name_prefix}kinotic-servers.env"
    files            = {}
    uid              = 1002
    gid              = 1001
    privileged_ports = false
    wait_for         = local.es_healthy
    verify           = null
    done_while       = null
    timeout          = 300
  } }

  containers = merge(local.es_containers, local.server_containers, {
    "${var.name_prefix}openfga-db" = {
      vm_id         = 114 + var.vmid_offset
      description   = "Postgres: OpenFGA's database, the relationships of every authorization store"
      image         = "postgres"
      cores         = 2
      memory        = var.sizing.openfga_db_mb
      order         = 12
      start_on_boot = true
      run_once      = false
      interfaces    = [{ bridge = var.private_network, address = "${local.openfga_db_ip}/${local.private_prefix}", gateway = local.private_gateway }]
      mounts        = [{ volume = "${local.data_root}/${var.name_prefix}openfga-db", path = "/var/lib/postgresql/data", read_only = false }]
      entrypoint    = var.images.postgres.entrypoint
      image_env     = var.images.postgres.env
      # The image creates the openfga user and database on an empty data directory, and admits
      # every connection without a password
      env = {
        POSTGRES_DB               = "openfga"
        POSTGRES_USER             = "openfga"
        POSTGRES_HOST_AUTH_METHOD = "trust"
      }
      privileged_ports = false
      secrets_env      = null
      files            = {}
      uid              = 999
      gid              = 999
      wait_for         = null
      verify           = null
      done_while       = null
      timeout          = 300
    }
    "${var.name_prefix}openfga-migrate" = {
      vm_id            = 115 + var.vmid_offset
      description      = "The one-shot schema migration of OpenFGA's database, once per image and configuration"
      image            = "openfga"
      cores            = 1
      memory           = 256
      order            = 14
      start_on_boot    = false
      run_once         = true
      interfaces       = [{ bridge = var.private_network, address = "${local.openfga_migrate_ip}/${local.private_prefix}", gateway = local.private_gateway }]
      mounts           = []
      entrypoint       = "/openfga migrate"
      image_env        = var.images.openfga.env
      env              = local.openfga_datastore_env
      privileged_ports = false
      secrets_env      = null
      files            = {}
      uid              = 65532
      gid              = 65532
      wait_for         = local.openfga_db_listening
      verify           = null
      # The engine is healthy only on a datastore at the revision it requires, so a migration that
      # failed runs again on the next apply instead of counting as done
      done_while = local.openfga_healthy
      timeout    = 300
    }
    "${var.name_prefix}openfga" = {
      vm_id         = 116 + var.vmid_offset
      description   = "OpenFGA on :8080, the authorization engine every server of the stack checks against"
      image         = "openfga"
      cores         = 2
      memory        = var.sizing.openfga_mb
      order         = 16
      start_on_boot = true
      run_once      = false
      interfaces    = [{ bridge = var.private_network, address = "${local.openfga_ip}/${local.private_prefix}", gateway = local.private_gateway }]
      mounts        = []
      entrypoint    = var.images.openfga.entrypoint
      image_env     = var.images.openfga.env
      # The caches compose.openfga.yml runs with: a check answers from cached subproblems, which the
      # cache controller invalidates once it reads a write from the store's changelog, so a cached
      # answer can predate a write by the controller's interval, ten seconds by default
      env = merge(local.openfga_datastore_env, {
        OPENFGA_PLAYGROUND_ENABLED           = "false"
        OPENFGA_CHECK_QUERY_CACHE_ENABLED    = "true"
        OPENFGA_CHECK_ITERATOR_CACHE_ENABLED = "true"
        OPENFGA_SHARED_ITERATOR_ENABLED      = "true"
        OPENFGA_CACHE_CONTROLLER_ENABLED     = "true"
      })
      privileged_ports = false
      secrets_env      = null
      files            = {}
      uid              = 65532
      gid              = 65532
      wait_for         = null
      verify           = null
      done_while       = null
      timeout          = 300
    }
    "${var.name_prefix}openfga-init" = {
      vm_id            = 117 + var.vmid_offset
      description      = "The one-shot creation of the system store, kinotic-system, unless the engine has it"
      image            = "curl"
      cores            = 1
      memory           = 128
      order            = 18
      start_on_boot    = false
      run_once         = true
      interfaces       = [{ bridge = var.private_network, address = "${local.openfga_init_ip}/${local.private_prefix}", gateway = local.private_gateway }]
      mounts           = [{ volume = "${local.config_root}/${var.name_prefix}openfga-init", path = "/etc/openfga-init", read_only = true }]
      entrypoint       = "/bin/sh /etc/openfga-init/init.sh"
      image_env        = var.images.curl.env
      env              = {}
      privileged_ports = false
      secrets_env      = null
      files            = { "init.sh" = local.openfga_init_script }
      uid              = 100
      gid              = 101
      wait_for         = local.openfga_healthy
      verify           = local.openfga_system_store_exists
      # Runs again while the engine lists no system store, as on a database created since the last
      # run, or is not healthy, which waits for the engine and fails the apply when it stays
      # unhealthy, as it does after a schema migration that failed. The failed apply makes
      # terraform run the applier again, and with it the migration
      done_while = local.openfga_system_store_exists
      timeout    = 300
    }
    "${var.name_prefix}loki" = {
      vm_id            = 110 + var.vmid_offset
      description      = "Loki: logs, multi-tenant; the node's Alloy and the servers push here"
      image            = "loki"
      cores            = 2
      memory           = var.sizing.loki_mb
      order            = 20
      start_on_boot    = true
      run_once         = false
      interfaces       = [{ bridge = var.bridge, address = var.loki_ip, gateway = var.gateway }]
      mounts           = [{ volume = "${local.data_root}/${var.name_prefix}loki", path = "/loki", read_only = false }]
      entrypoint       = var.images.loki.entrypoint
      image_env        = var.images.loki.env
      env              = {}
      privileged_ports = false
      secrets_env      = null
      files            = {}
      uid              = 10001
      gid              = 10001
      wait_for         = null
      verify           = null
      done_while       = null
      timeout          = 300
    }
    "${var.name_prefix}tempo" = {
      vm_id         = 111 + var.vmid_offset
      description   = "Tempo: traces, multi-tenant; span metrics to Mimir"
      image         = "tempo"
      cores         = 2
      memory        = var.sizing.tempo_mb
      order         = 20
      start_on_boot = true
      run_once      = false
      interfaces    = [{ bridge = var.bridge, address = var.tempo_ip, gateway = var.gateway }]
      mounts = [
        { volume = "${local.config_root}/${var.name_prefix}tempo", path = "/etc/tempo", read_only = true },
        { volume = "${local.data_root}/${var.name_prefix}tempo", path = "/var/tempo", read_only = false },
      ]
      entrypoint = var.images.tempo.entrypoint
      image_env  = var.images.tempo.env
      # The Go runtime sees no container limit on its own; this makes it collect harder as the heap
      # nears the limit instead of growing into an OOM kill, leaving room for memory outside the heap
      env              = { GOMEMLIMIT = "${floor(var.sizing.tempo_mb * 0.78125)}MiB" }
      privileged_ports = false
      secrets_env      = null
      files            = { "tempo.yml" = local.tempo_config }
      uid              = 10001
      gid              = 10001
      wait_for         = null
      verify           = null
      done_while       = null
      timeout          = 300
    }
    "${var.name_prefix}mimir" = {
      vm_id         = 112 + var.vmid_offset
      description   = "Mimir: metrics, multi-tenant"
      image         = "mimir"
      cores         = 2
      memory        = var.sizing.mimir_mb
      order         = 20
      start_on_boot = true
      run_once      = false
      interfaces    = [{ bridge = var.bridge, address = var.mimir_ip, gateway = var.gateway }]
      mounts = [
        { volume = "${local.config_root}/${var.name_prefix}mimir", path = "/etc/mimir", read_only = true },
        { volume = "${local.data_root}/${var.name_prefix}mimir", path = "/var/mimir", read_only = false },
      ]
      entrypoint       = var.images.mimir.entrypoint
      image_env        = var.images.mimir.env
      env              = {}
      privileged_ports = false
      secrets_env      = null
      files            = { "mimir.yml" = file("${local.compose_dir}/mimir.yml") }
      uid              = 10001
      gid              = 10001
      wait_for         = null
      verify           = null
      done_while       = null
      timeout          = 300
    }
    "${var.name_prefix}gitea" = {
      vm_id         = 113 + var.vmid_offset
      description   = "Gitea: the repositories of the organizations that have not linked GitHub, on :3000 of the private network alone; the servers administer it and forward Git to it"
      image         = "gitea"
      cores         = 2
      memory        = 1024
      order         = 20
      start_on_boot = true
      run_once      = false
      interfaces    = [{ bridge = var.private_network, address = "${local.gitea_private_ip}/${local.private_prefix}", gateway = local.private_gateway }]
      # The repositories and the SQLite database, and the app.ini Gitea completes with the secrets it
      # generates on its first start, both kept across containers; kinotic-gitea-backup uploads a dump
      # of them every night
      mounts = [
        { volume = "${local.data_root}/${var.name_prefix}gitea", path = "/var/lib/gitea", read_only = false },
        { volume = "${local.data_root}/${var.name_prefix}gitea-config", path = "/etc/gitea", read_only = false },
        { volume = "${local.config_root}/${var.name_prefix}gitea", path = "/etc/kinotic-gitea", read_only = true },
      ]
      entrypoint = var.images.gitea.entrypoint
      image_env  = var.images.gitea.env
      env = {
        GITEA__security__INSTALL_LOCK        = "true"
        GITEA__server__ROOT_URL              = "http://${local.gitea_private_ip}:3000/"
        GITEA__server__DISABLE_SSH           = "true"
        GITEA__service__DISABLE_REGISTRATION = "true"
        GITEA__service__REQUIRE_SIGNIN_VIEW  = "true"
        # Gitea hosts Git repositories and nothing else: no workflow of a pushed repository is ever
        # queued for a runner, and no package registry is offered
        GITEA__actions__ENABLED  = "false"
        GITEA__packages__ENABLED = "false"
        # git's receive.maxInputSize, in bytes: one push carries at most 500 MiB, which bounds how far
        # past kinotic.managementApi.gitea.organizationStorageLimit an organization's last push takes it
        GITEA__git_0X2E_config__receive_0X2E_maxInputSize = "524288000"
        GITEA__database__DB_TYPE                          = "sqlite3"
        # Webhooks may go only to the management server
        GITEA__security__EGRESS_MODE       = "strict"
        GITEA__security__ALLOWED_HOST_LIST = local.management_webhook_address
        # Push webhooks go to the management server's private address, which its certificate, issued
        # for its public hostname, does not name; the deliveries are HMAC-signed, and this network
        # holds only the stack's own containers
        GITEA__webhook__SKIP_TLS_VERIFY = "true"
        KINOTIC_GITEA_ADMIN_USERNAME    = "kinotic_admin"
      }
      privileged_ports = false
      # KINOTIC_GITEA_ADMIN_PASSWORD, the password the servers' gitea.yml holds
      secrets_env = "${var.secrets_dir}/${var.name_prefix}gitea.env"
      # compose.gitea.yml's command: the database is migrated and the administrator created before
      # the server starts, so the servers' first request finds both
      files = { "start.sh" = <<-EOT
        set -e
        # Gitea creates this with its first repository, and gitea dump fails without it
        mkdir -p "$GITEA_WORK_DIR/git/repositories"
        gitea -c "$GITEA_APP_INI" migrate
        gitea -c "$GITEA_APP_INI" admin user list --admin | grep -q " $KINOTIC_GITEA_ADMIN_USERNAME " \
          || gitea -c "$GITEA_APP_INI" admin user create --admin --must-change-password=false \
               --username "$KINOTIC_GITEA_ADMIN_USERNAME" --password "$KINOTIC_GITEA_ADMIN_PASSWORD" \
               --email "$KINOTIC_GITEA_ADMIN_USERNAME@kinotic.invalid"
        exec gitea -c "$GITEA_APP_INI" web
      EOT
      }
      uid        = 1000
      gid        = 1000
      wait_for   = null
      verify     = "curl -sf http://${local.gitea_private_ip}:3000/api/healthz >/dev/null"
      done_while = null
      timeout    = 300
    }
    "${var.name_prefix}kinotic-migration" = {
      vm_id         = 120 + var.vmid_offset
      description   = "The one-shot migration: runs to completion against ${var.name_prefix}es-1, once per image and configuration"
      image         = "${var.name_prefix}kinotic-migration"
      cores         = 2
      memory        = var.sizing.migration_mb
      order         = 25
      start_on_boot = false
      run_once      = true
      interfaces    = [{ bridge = var.private_network, address = "${local.migration_private_ip}/${local.private_prefix}", gateway = local.private_gateway }]
      mounts        = []
      entrypoint    = var.images.cnb.entrypoint
      image_env     = var.images.cnb.env
      # No fixture migration applies: no test users, no console samples
      env = {
        SPRING_PROFILES_ACTIVE           = "dev-server"
        KINOTIC_MIGRATION_ELASTIC_SCHEME = "http"
        KINOTIC_MIGRATION_ELASTIC_HOST   = local.es_ips[0]
        KINOTIC_MIGRATION_ELASTIC_PORT   = "9200"
      }
      privileged_ports = false
      secrets_env      = null
      files            = {}
      uid              = 1002
      gid              = 1001
      wait_for         = local.es_healthy
      verify           = "curl -sf http://${local.es_ips[0]}:9200/migration_history >/dev/null"
      done_while       = null
      timeout          = 900
    }
  })
}
