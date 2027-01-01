# ── The development server on Proxmox ────────────────────────────────────────
# One container per service, on one host, for each stack: production, and stage when var.stage
# is set. A stack (modules/kinotic-stack) is every service the compose stack runs locally — the
# management, system and app servers, the one-shot migration, the Elasticsearch nodes, Loki, Tempo,
# Mimir — each an unprivileged LXC container created from the image compose pulls, with its state
# in a host directory, on a private network of its own, and with its own Azure environment.
# Stage follows develop and production runs the release promoted from it (redeploy.sh).
# The stacks share the edge, an HAProxy container on the LAN that takes the router's forwarded 443
# and passes each TLS connection, unopened, to the server its SNI names, apart from the license
# key server's, whose TLS it terminates; production alone runs the license key server. The
# workload nodes are separate machines provisioned with deployment/vm-node; they dial their
# stack's servers through the edge and its stores on the LAN, and the stacks output's
# vm_manager_env is their configuration.
#
# Terraform owns what the Proxmox API exposes: the private networks, the images, the
# containers with their mounts, and the files it uploads to the host. The rest —
# the environment each entrypoint sees, which the API validates as word-keyed and
# Elasticsearch's dotted settings are not, the console log, the resolvers, and the
# ownership of the mounted directories — host/kinotic-apply-container.py applies on the
# host from a manifest per container, merging in the secrets the operator placed there,
# so nothing secret passes through this root or its state (README.md).

data "terraform_remote_state" "azure" {
  backend = "local"
  config = {
    path = var.azure_state_path
  }
}

# The dev-server Azure root's stage workspace
data "terraform_remote_state" "azure_stage" {
  count   = var.stage == null ? 0 : 1
  backend = "local"
  config = {
    path = var.stage.azure_state_path
  }
}

locals {
  azure = data.terraform_remote_state.azure.outputs

  edge_ip = split("/", var.edge_ip)[0]

  # Production's private network also holds the license key server at .25 and its database at .26
  license_server_ip = cidrhost(var.private_cidr, 25)
  licenses_db_ip    = cidrhost(var.private_cidr, 26)

  private_prefix  = split("/", var.private_cidr)[1]
  private_gateway = cidrhost(var.private_cidr, 1)

  # The router forwards the public 443 to the same port on the edge, which serves every name there
  public_port = 443

  config_root = "${var.data_dir}/config"
  data_root   = "${var.data_dir}/data"

  # Each stack's own settings; the module derives the rest
  stacks = merge({
    production = {
      name_prefix     = ""
      vmid_offset     = 0
      private_network = var.private_network
      private_cidr    = var.private_cidr
      loki_ip         = var.loki_ip
      tempo_ip        = var.tempo_ip
      mimir_ip        = var.mimir_ip
      es_data_dirs    = var.es_data_dirs
      azure           = local.azure
      vm_nodes        = var.vm_nodes
      second_copies   = true
      sizing = {
        es_cores         = var.es_cores
        es_heap_mb       = var.es_heap_mb
        es_memory_mb     = var.es_memory_mb
        server_cores     = var.server_cores
        server_memory_mb = var.server_memory_mb
        migration_mb     = 2048
        loki_mb          = 1024
        tempo_mb         = 2048
        mimir_mb         = 2048
      }
    }
    }, var.stage == null ? {} : {
    # One Elasticsearch node, and every container sized to what a stack with a handful of test
    # organizations uses, so the host's memory goes to production's workloads
    stage = {
      name_prefix     = "stage-"
      vmid_offset     = 100
      private_network = var.stage.private_network
      private_cidr    = var.stage.private_cidr
      loki_ip         = var.stage.loki_ip
      tempo_ip        = var.stage.tempo_ip
      mimir_ip        = var.stage.mimir_ip
      es_data_dirs    = [var.stage.es_data_dir]
      azure           = data.terraform_remote_state.azure_stage[0].outputs
      vm_nodes        = var.stage.vm_nodes
      second_copies   = false
      sizing = {
        es_cores         = 2
        es_heap_mb       = 768
        es_memory_mb     = 1536
        server_cores     = 2
        server_memory_mb = 2048
        migration_mb     = 1536
        loki_mb          = 512
        tempo_mb         = 768
        mimir_mb         = 768
      }
    }
  })

  # Each image's entrypoint and environment, as its OCI config declares them. Proxmox takes
  # both from the image when it creates the container, and the provider deletes whichever
  # the configuration leaves unset on the next update, so they are stated here.
  images = {
    elasticsearch = {
      entrypoint = "/bin/tini -- /usr/local/bin/docker-entrypoint.sh eswrapper"
      env = {
        PATH              = "/usr/share/elasticsearch/bin:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
        container         = "oci"
        ELASTIC_CONTAINER = "true"
        SHELL             = "/bin/bash"
      }
    }
    # Loki runs compose-otel.yml's command: 30 days' retention and the deletion API. The
    # compactor works under /loki, the mounted data directory, by the image config's path prefix.
    loki = {
      entrypoint = "/usr/bin/loki -config.file=/etc/loki/local-config.yaml -auth.enabled=true -querier.multi-tenant-queries-enabled=true -store.retention=720h -compactor.retention-enabled=true -compactor.delete-request-store=filesystem -compactor.delete-request-cancel-period=1h"
      env = {
        PATH          = "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin:/busybox"
        SSL_CERT_FILE = "/etc/ssl/certs/ca-certificates.crt"
      }
    }
    tempo = {
      entrypoint = "/tempo -config.file=/etc/tempo/tempo.yml"
      env        = { PATH = "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin" }
    }
    mimir = {
      entrypoint = "/bin/mimir -target=all -config.file=/etc/mimir/mimir.yml"
      env = {
        PATH          = "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
        SSL_CERT_FILE = "/etc/ssl/certs/ca-certificates.crt"
      }
    }
    # The image's docker-entrypoint.sh runs a bare haproxy command with -W -db
    haproxy = {
      entrypoint = "/usr/local/bin/docker-entrypoint.sh haproxy -f /usr/local/etc/haproxy/haproxy.cfg"
      env        = { PATH = "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin" }
    }
    # The license key server: the Temurin JRE's environment and the server's own, run as the
    # image's licenses user in its working directory. -XX:-UseBASE64Intrinsics keeps Base64 off the
    # AVX-512 decode intrinsic of CVE-2026-114938, which this host's CPU runs; the image's Temurin JRE
    # is 25.0.5, before the fix in 25.0.5.1
    license_key_server = {
      entrypoint = "java -jar /opt/license-key-server/license-key-server.jar"
      env = {
        PATH                         = "/opt/java/openjdk/bin:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
        JAVA_HOME                    = "/opt/java/openjdk"
        LANG                         = "en_US.UTF-8"
        LANGUAGE                     = "en_US:en"
        LC_ALL                       = "en_US.UTF-8"
        JAVA_TOOL_OPTIONS            = "-XX:-UseBASE64Intrinsics --add-opens=java.base/java.nio=ALL-UNNAMED --add-opens=java.base/java.util=ALL-UNNAMED --add-opens=java.base/java.lang=ALL-UNNAMED --add-opens=java.base/java.lang.invoke=ALL-UNNAMED -XX:MaxDirectMemorySize=256m -XX:+DisableExplicitGC"
        KINOTIC_IGNITE_WORKDIRECTORY = "/var/lib/license-key-server/ignite"
      }
    }
    # The image's docker-entrypoint.sh initializes an empty data directory, then runs postgres
    # as the postgres user
    postgres = {
      entrypoint = "/usr/local/bin/docker-entrypoint.sh postgres"
      env = {
        PATH   = "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin:/usr/lib/postgresql/${split(".", var.postgres_version)[0]}/bin"
        LANG   = "en_US.utf8"
        PGDATA = "/var/lib/postgresql/data"
      }
    }
    # Gitea's rootless image: docker-entrypoint.sh writes app.ini from the GITEA__* environment, then
    # runs its arguments, the start script the stack places (modules/kinotic-stack)
    gitea = {
      entrypoint = "/usr/bin/dumb-init -- /usr/local/bin/docker-entrypoint.sh /bin/sh /etc/kinotic-gitea/start.sh"
      env = {
        PATH           = "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
        GITEA_WORK_DIR = "/var/lib/gitea"
        GITEA_CUSTOM   = "/var/lib/gitea/custom"
        GITEA_TEMP     = "/tmp/gitea"
        TMPDIR         = "/tmp/gitea"
        GITEA_APP_INI  = "/etc/gitea/app.ini"
        HOME           = "/var/lib/gitea/git"
      }
    }
    # The buildpack images: the three servers and kinotic-migration
    cnb = {
      entrypoint = "/cnb/process/web"
      env = {
        PATH                 = "/cnb/process:/cnb/lifecycle:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
        CNB_LAYERS_DIR       = "/layers"
        CNB_APP_DIR          = "/workspace"
        CNB_PLATFORM_API     = "0.14"
        CNB_DEPRECATION_MODE = "quiet"
      }
    }
  }

  # Every image a container is created from, by the key a container names it with: the stacks' own
  # images by container name, and the third-party images every stack shares
  image_ids = merge({ for name, image in proxmox_oci_image.stack : name => image.id }, {
    elasticsearch = proxmox_oci_image.elasticsearch.id
    loki          = proxmox_oci_image.loki.id
    tempo         = proxmox_oci_image.tempo.id
    mimir         = proxmox_oci_image.mimir.id
    gitea         = proxmox_oci_image.gitea.id
  })

  stack_containers = { for name, c in merge([for stack in module.stack : stack.containers]...) :
  name => merge(c, { image = local.image_ids[c.image] }) }

  # The license key server rate-limits by the client's address, so the edge terminates TLS for
  # its names and sets X-Forwarded-For, then re-encrypts to it; every other name passes through
  license_server = {
    hostnames  = local.azure.license_server_hostnames
    private_ip = local.license_server_ip
    port       = 58503
  }
  licenses_db_ready = "bash -c '</dev/tcp/${local.licenses_db_ip}/5432' 2>/dev/null"

  edge_config = templatefile("${path.module}/haproxy.cfg.tftpl", {
    port       = local.public_port
    servers    = merge([for stack in module.stack : stack.servers]...)
    terminated = { license-key-server = merge(local.license_server, { cert = "/usr/local/etc/haproxy-certs/licenses.pem" }) }
  })

  containers = merge(local.stack_containers, local.monitoring_containers, {
    licenses-db = {
      vm_id         = 126
      description   = "Postgres: the license key server's database"
      image         = proxmox_oci_image.postgres.id
      cores         = 2
      memory        = 1024
      order         = 20
      start_on_boot = true
      run_once      = false
      interfaces    = [{ bridge = var.private_network, address = "${local.licenses_db_ip}/${local.private_prefix}", gateway = local.private_gateway }]
      mounts        = [{ volume = "${local.data_root}/licenses-db", path = "/var/lib/postgresql/data", read_only = false }]
      entrypoint    = local.images.postgres.entrypoint
      image_env     = local.images.postgres.env
      # The image creates the licenses user and database on an empty data directory, with the
      # password from licenses-db.env
      env = {
        POSTGRES_DB   = "licenses"
        POSTGRES_USER = "licenses"
      }
      privileged_ports = false
      secrets_env      = "${var.secrets_dir}/licenses-db.env"
      files            = {}
      uid              = 999
      gid              = 999
      wait_for         = null
      verify           = local.licenses_db_ready
      timeout          = 300
    }
    license-key-server = {
      vm_id         = 127
      description   = "The license key server: licenses.kinotic.ai and licenses-console.kinotic.ai, on :58503 with TLS, behind the edge"
      image         = proxmox_oci_image.license_key_server.id
      cores         = 2
      memory        = 2048
      order         = 30
      start_on_boot = true
      run_once      = false
      interfaces    = [{ bridge = var.private_network, address = "${local.license_server_ip}/${local.private_prefix}", gateway = local.private_gateway }]
      # The certificate for both names, placed by certbot
      mounts     = [{ volume = "${var.secrets_dir}/license-key-server/certs", path = "/etc/license-key-server/certs", read_only = true }]
      entrypoint = local.images.license_key_server.entrypoint
      image_env  = local.images.license_key_server.env
      env = merge(local.azure.license_server_env, {
        KINOTIC_LICENSES_DATABASE_HOST  = local.licenses_db_ip
        KINOTIC_APIGATEWAY_SSL_ENABLED  = "true"
        KINOTIC_APIGATEWAY_SSL_CERTPATH = "/etc/license-key-server/certs/fullchain.pem"
        KINOTIC_APIGATEWAY_SSL_KEYPATH  = "/etc/license-key-server/certs/privkey.pem"
      })
      privileged_ports = false
      secrets_env      = "${var.secrets_dir}/license-key-server.env"
      files            = {}
      uid              = 10001
      gid              = 10001
      wait_for         = local.licenses_db_ready
      verify           = "curl -skf https://${local.license_server_ip}:58503/health"
      timeout          = 300
    }
    edge = {
      vm_id         = 124
      description   = "The edge: HAProxy on :${local.public_port}, which the router forwards to; passes each TLS connection, unopened, to the server its SNI names, and terminates TLS for the license key server"
      image         = proxmox_oci_image.haproxy.id
      cores         = 1
      memory        = 256
      order         = 35
      start_on_boot = true
      run_once      = false
      # The LAN for peers, GitHub and the nodes, with the address the router reserves for the
      # fixed MAC; each stack's private network, at .10, for its servers
      interfaces = concat(
        [{ bridge = var.bridge, address = "dhcp", gateway = null, mac = var.edge_mac }],
        [for stack in values(local.stacks) : {
          bridge  = stack.private_network
          address = "${cidrhost(stack.private_cidr, 10)}/${split("/", stack.private_cidr)[1]}"
          gateway = null
          mac     = null
        }]
      )
      # The certificate it terminates the license key server's names with, placed by certbot
      mounts = [
        { volume = "${local.config_root}/edge", path = "/usr/local/etc/haproxy", read_only = true },
        { volume = "${var.secrets_dir}/edge", path = "/usr/local/etc/haproxy-certs", read_only = true },
      ]
      entrypoint       = local.images.haproxy.entrypoint
      image_env        = local.images.haproxy.env
      env              = {}
      privileged_ports = local.public_port < 1024
      secrets_env      = null
      files            = { "haproxy.cfg" = local.edge_config }
      uid              = 99
      gid              = 99
      wait_for         = null
      verify           = null
      timeout          = 300
    }
  })

  # The startup order is the apply order too: Elasticsearch, the stores, the migration, the
  # servers, and the edge, which opens them to the internet once they are up
  apply_order = [for entry in sort([for name, c in local.containers : format("%02d %s", c.order, name)]) : split(" ", entry)[1]]

  # Every config file, uploaded flat as a snippet and copied by the applier into the host
  # directory the container bind-mounts
  config_uploads = merge([for name, c in local.containers : {
    for rel, content in c.files : "${name}/${rel}" => {
      container = name
      file_name = "kinotic-${name}-${replace(rel, "/", "-")}"
      content   = content
      dst       = "${local.config_root}/${name}/${rel}"
    }
  }]...)

  manifests = { for name, c in local.containers : name => {
    vmid        = c.vm_id
    name        = name
    image       = c.image
    entrypoint  = c.entrypoint
    env         = c.env
    secrets_env = c.secrets_env
    files = [for key, upload in local.config_uploads : {
      src  = "${var.snippets_dir}/${upload.file_name}"
      dst  = upload.dst
      mode = "0644"
      uid  = c.uid
      gid  = c.gid
    } if upload.container == name]
    # Every mounted host directory, owned by the container's user before the container exists:
    # Proxmox unpacks the image over the mounts inside the container's user namespace, which
    # cannot take ownership of a directory real root owns
    dirs        = [for m in c.mounts : { path = m.volume, uid = c.uid, gid = c.gid }]
    console_log = "/var/log/kinotic/${name}.log"
    dns         = var.dns_servers
    # The hook script's path on the host, for the containers that bind a port below 1024
    privileged_ports = c.privileged_ports ? "${var.snippets_dir}/kinotic-unprivileged-ports.sh" : null
    run_once         = c.run_once
    wait_for         = c.wait_for
    verify           = c.verify
    ready            = try(c.ready, null)
    timeout          = c.timeout
  } }
}

# ── The stacks ────────────────────────────────────────────────────────────────

module "stack" {
  source   = "./modules/kinotic-stack"
  for_each = local.stacks

  name_prefix     = each.value.name_prefix
  vmid_offset     = each.value.vmid_offset
  private_network = each.value.private_network
  private_cidr    = each.value.private_cidr
  loki_ip         = each.value.loki_ip
  tempo_ip        = each.value.tempo_ip
  mimir_ip        = each.value.mimir_ip
  es_data_dirs    = each.value.es_data_dirs
  second_copies   = each.value.second_copies
  sizing          = each.value.sizing
  azure           = each.value.azure
  # The release redeploy.sh deployed to the stack, or the tag develop's builds move to
  kinotic_version = try(var.releases[each.key].kinotic, var.kinotic_version)
  bridge          = var.bridge
  gateway         = var.gateway
  public_port     = local.public_port
  images          = local.images
  data_dir        = var.data_dir
  secrets_dir     = var.secrets_dir
}

# ── The private networks ──────────────────────────────────────────────────────
# A simple SDN zone with a VNet per stack: a bridge with no physical port, whose subnet the host
# gateways and source-NATs, so the Elasticsearch nodes reach the snapshot container in Azure while
# nothing on the LAN reaches them, and no stack reaches another's.

resource "proxmox_sdn_zone_simple" "private" {
  id    = var.private_network
  nodes = [var.proxmox_node]
}

resource "proxmox_sdn_vnet" "private" {
  for_each = local.stacks

  id   = each.value.private_network
  zone = proxmox_sdn_zone_simple.private.id
}

resource "proxmox_sdn_subnet" "private" {
  for_each = local.stacks

  vnet    = proxmox_sdn_vnet.private[each.key].id
  cidr    = each.value.private_cidr
  gateway = cidrhost(each.value.private_cidr, 1)
  snat    = true
}

moved {
  from = proxmox_sdn_vnet.private
  to   = proxmox_sdn_vnet.private["production"]
}

moved {
  from = proxmox_sdn_subnet.private
  to   = proxmox_sdn_subnet.private["production"]
}

# SDN objects are pending until the cluster's SDN configuration is applied
resource "proxmox_sdn_applier" "private" {
  depends_on = [proxmox_sdn_subnet.private]

  lifecycle {
    replace_triggered_by = [proxmox_sdn_zone_simple.private, proxmox_sdn_vnet.private, proxmox_sdn_subnet.private]
  }
}

# ── Images ────────────────────────────────────────────────────────────────────
# The images compose pulls, and the edge's HAProxy, as container templates. A tag is pulled
# once: a stack moves to a new build by a new tag, its release's (redeploy.sh), and a republished
# tag is picked up only by replacing the image and the containers built from it (README.md).

# Each stack's servers and migration
resource "proxmox_oci_image" "stack" {
  for_each = merge([for stack in module.stack : stack.kinotic_images]...)

  node_name    = var.proxmox_node
  datastore_id = var.files_datastore_id
  reference    = "docker.io/${each.value.reference}"
  file_name    = each.value.file_name
  overwrite    = false
}

moved {
  from = proxmox_oci_image.server
  to   = proxmox_oci_image.stack
}

moved {
  from = proxmox_oci_image.kinotic_migration
  to   = proxmox_oci_image.stack["kinotic-migration"]
}

resource "proxmox_oci_image" "elasticsearch" {
  node_name    = var.proxmox_node
  datastore_id = var.files_datastore_id
  reference    = "docker.elastic.co/elasticsearch/elasticsearch:${var.elasticsearch_version}"
  overwrite    = false
}

resource "proxmox_oci_image" "loki" {
  node_name    = var.proxmox_node
  datastore_id = var.files_datastore_id
  reference    = "docker.io/grafana/loki:${var.loki_version}"
  overwrite    = false
}

resource "proxmox_oci_image" "tempo" {
  node_name    = var.proxmox_node
  datastore_id = var.files_datastore_id
  reference    = "docker.io/grafana/tempo:${var.tempo_version}"
  overwrite    = false
}

resource "proxmox_oci_image" "mimir" {
  node_name    = var.proxmox_node
  datastore_id = var.files_datastore_id
  reference    = "docker.io/grafana/mimir:${var.mimir_version}"
  overwrite    = false
}

resource "proxmox_oci_image" "gitea" {
  node_name    = var.proxmox_node
  datastore_id = var.files_datastore_id
  reference    = "docker.io/gitea/gitea:${var.gitea_version}"
  overwrite    = false
}

resource "proxmox_oci_image" "postgres" {
  node_name    = var.proxmox_node
  datastore_id = var.files_datastore_id
  reference    = "docker.io/library/postgres:${var.postgres_version}"
  overwrite    = false
}

resource "proxmox_oci_image" "license_key_server" {
  node_name    = var.proxmox_node
  datastore_id = var.files_datastore_id
  reference    = "docker.io/kinoticai/license-key-server:${var.license_server_version}"
  overwrite    = false
}

resource "proxmox_oci_image" "haproxy" {
  node_name    = var.proxmox_node
  datastore_id = var.files_datastore_id
  reference    = "docker.io/library/haproxy:${var.haproxy_version}"
  overwrite    = false
}

# Proxmox refuses an image whose layers name files by absolute path, as the buildpacks that build Kinotic's
# images do, so every image's paths are made relative once it is pulled. The rewrite changes the archive's
# size, which each image's overwrite = false keeps from being pulled again.
#
# Terraform destroys a container it replaces before it pulls the new image: apply this resource on its own
# first, as redeploy.sh does, and an image that cannot be pulled or rewritten leaves the containers running.
resource "terraform_data" "relative_layer_paths" {
  triggers_replace = sha256(file("${path.module}/host/kinotic-relative-layer-paths.py"))

  provisioner "local-exec" {
    command = "ssh -o BatchMode=yes root@${var.proxmox_host} python3 - ${join(" ", local.pulled_images)} < '${path.module}/host/kinotic-relative-layer-paths.py'"
  }

  lifecycle {
    replace_triggered_by = [
      proxmox_oci_image.stack,
      proxmox_oci_image.elasticsearch,
      proxmox_oci_image.loki,
      proxmox_oci_image.tempo,
      proxmox_oci_image.mimir,
      proxmox_oci_image.gitea,
      proxmox_oci_image.postgres,
      proxmox_oci_image.license_key_server,
      proxmox_oci_image.haproxy,
      proxmox_oci_image.grafana,
    ]
  }
}

locals {
  pulled_images = sort(distinct(concat(values(local.image_ids), proxmox_oci_image.grafana[*].id, [
    proxmox_oci_image.postgres.id,
    proxmox_oci_image.license_key_server.id,
    proxmox_oci_image.haproxy.id,
  ])))
}

# ── Files on the host ─────────────────────────────────────────────────────────

resource "proxmox_virtual_environment_file" "unprivileged_ports_hook" {
  content_type = "snippets"
  datastore_id = var.files_datastore_id
  node_name    = var.proxmox_node

  source_raw {
    file_name = "kinotic-unprivileged-ports.sh"
    data      = file("${path.module}/host/kinotic-unprivileged-ports.sh")
  }
}

resource "proxmox_virtual_environment_file" "applier" {
  content_type = "snippets"
  datastore_id = var.files_datastore_id
  node_name    = var.proxmox_node

  source_raw {
    file_name = "kinotic-apply-container.py"
    data      = file("${path.module}/host/kinotic-apply-container.py")
  }
}

resource "proxmox_virtual_environment_file" "config" {
  for_each = local.config_uploads

  content_type = "snippets"
  datastore_id = var.files_datastore_id
  node_name    = var.proxmox_node

  source_raw {
    file_name = each.value.file_name
    data      = each.value.content
  }
}

resource "proxmox_virtual_environment_file" "manifest" {
  for_each = local.manifests

  content_type = "snippets"
  datastore_id = var.files_datastore_id
  node_name    = var.proxmox_node

  source_raw {
    file_name = "kinotic-${each.key}.manifest.json"
    data      = jsonencode(each.value)
  }
}

# ── The containers ────────────────────────────────────────────────────────────

resource "proxmox_virtual_environment_container" "fleet" {
  for_each = local.containers

  node_name    = var.proxmox_node
  vm_id        = each.value.vm_id
  description  = each.value.description
  tags         = ["kinotic", "dev-server"]
  unprivileged = true

  # The applier starts a container once its environment is in place and stops it to change
  # it, so whether one runs is not this resource's to reconcile
  started       = false
  start_on_boot = each.value.start_on_boot

  operating_system {
    template_file_id = each.value.image
  }

  cpu {
    cores = each.value.cores
  }

  memory {
    dedicated = each.value.memory
    swap      = 0
  }

  disk {
    datastore_id = var.vm_datastore_id
    size         = 8
  }

  # An OCI image has no network stack for Proxmox to hand the address to: the host sets it
  dynamic "network_interface" {
    for_each = each.value.interfaces
    content {
      name         = "eth${network_interface.key}"
      bridge       = network_interface.value.bridge
      mac_address  = lookup(network_interface.value, "mac", null)
      host_managed = true
    }
  }

  # The image's own environment; the manifest's is applied on the host, since the API
  # validates each key as a word and Elasticsearch's dotted settings are not
  environment_variables = each.value.image_env

  initialization {
    hostname   = each.key
    entrypoint = each.value.entrypoint

    dns {
      servers = var.dns_servers
    }

    dynamic "ip_config" {
      for_each = each.value.interfaces
      content {
        ipv4 {
          address = ip_config.value.address
          gateway = ip_config.value.gateway
        }
      }
    }
  }

  dynamic "mount_point" {
    for_each = each.value.mounts
    content {
      volume    = mount_point.value.volume
      path      = mount_point.value.path
      read_only = mount_point.value.read_only
    }
  }

  startup {
    order    = each.value.order
    up_delay = each.value.order == 10 ? 30 : 0
  }

  lifecycle {
    # A replaced container reads back Proxmox's console defaults as drift, and the in-place
    # update that clears them restarts the container on the next apply
    ignore_changes = [started, console]
  }

  depends_on = [proxmox_sdn_applier.private, terraform_data.prepare, terraform_data.relative_layer_paths]
}

# The management server takes the vmid the single kinotic-server had, so the container is replaced in
# place rather than created beside one that still holds its vmid
moved {
  from = proxmox_virtual_environment_container.fleet["kinotic-server"]
  to   = proxmox_virtual_environment_container.fleet["kinotic-org-server"]
}

# The servers' modules were renamed; each container follows its server's new name
moved {
  from = proxmox_virtual_environment_container.fleet["kinotic-org-server"]
  to   = proxmox_virtual_environment_container.fleet["kinotic-server-management"]
}

moved {
  from = proxmox_virtual_environment_container.fleet["kinotic-system-server"]
  to   = proxmox_virtual_environment_container.fleet["kinotic-server-system"]
}

moved {
  from = proxmox_virtual_environment_container.fleet["kinotic-app-server"]
  to   = proxmox_virtual_environment_container.fleet["kinotic-server-app"]
}

locals {
  applier_triggers = {
    applier   = sha256(file("${path.module}/host/kinotic-apply-container.py"))
    manifests = { for name, m in local.manifests : name => sha256(jsonencode(m)) }
    configs   = { for key, upload in local.config_uploads : key => sha256(upload.content) }
  }
  applier_command = "ssh -o BatchMode=yes root@${var.proxmox_host} python3 ${var.snippets_dir}/kinotic-apply-container.py"
  manifest_paths  = join(" ", [for name in local.apply_order : "${var.snippets_dir}/kinotic-${name}.manifest.json"])
}

# Places every container's directories and config files before the containers exist:
# Proxmox mounts the bind mounts and unpacks the image over them inside the container's
# user namespace, which cannot take ownership of a host directory real root owns
resource "terraform_data" "prepare" {
  triggers_replace = local.applier_triggers

  provisioner "local-exec" {
    command = "${local.applier_command} --prepare ${local.manifest_paths}"
  }

  depends_on = [
    proxmox_virtual_environment_file.applier,
    proxmox_virtual_environment_file.unprivileged_ports_hook,
    proxmox_virtual_environment_file.config,
    proxmox_virtual_environment_file.manifest,
  ]
}

# Runs the applier over every manifest in startup order, after any of them, their config
# files, or the applier itself changed. A container replaced by hand keeps its vmid, so
# nothing here notices: run the same command yourself (README.md).
resource "terraform_data" "apply" {
  triggers_replace = local.applier_triggers

  provisioner "local-exec" {
    command = "${local.applier_command} ${local.manifest_paths}"
  }

  depends_on = [proxmox_virtual_environment_container.fleet, terraform_data.prepare]
}
