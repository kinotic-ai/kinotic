# ── Proxmox ───────────────────────────────────────────────────────────────────

variable "proxmox_host" {
  description = "The Proxmox host's address, for the API and for SSH as root (uploads, and the container applier)"
  type        = string
}

variable "proxmox_password" {
  description = "root@pam's password: bind mounts into containers are allowed for that user alone, and an API token authenticates as root@pam!name, which fails the check. with-dev-server-secrets.sh sets it from the operator keychain (README.md, Operator secrets)"
  type        = string
  sensitive   = true
}

variable "proxmox_insecure" {
  description = "Skip verification of the API's TLS certificate. The host's certificate must be trusted: import the PVE certificate into the operator's keychain. -var proxmox_insecure=true is the exception for a host still on the installer's self-signed certificate"
  type        = bool
  default     = false
}

variable "proxmox_node" {
  description = "The node everything runs on"
  type        = string
  default     = "pve"
}

variable "vm_datastore_id" {
  description = "Datastore for the container root filesystems"
  type        = string
  default     = "local-zfs"
}

variable "files_datastore_id" {
  description = "Datastore the OCI images (vztmpl) and the uploaded manifests, config files, and applier (snippets) go to; host/prepare-host.sh enables both content types"
  type        = string
  default     = "local"
}

variable "snippets_dir" {
  description = "Where that datastore keeps snippets on the host"
  type        = string
  default     = "/var/lib/vz/snippets"
}

# ── Network ───────────────────────────────────────────────────────────────────

variable "bridge" {
  description = "The LAN bridge: the edge, Loki, Tempo and Mimir attach to it"
  type        = string
  default     = "vmbr0"
}

variable "private_network" {
  description = "The name of the SDN zone, and of production's VNet, which its Elasticsearch nodes, migration and servers, the license key server and its database, and the edge's second interface attach to: a bridge with no physical port that the host gateways and source-NATs"
  type        = string
  default     = "kinotic"
  validation {
    condition     = can(regex("^[a-z][a-z0-9]{0,7}$", var.private_network))
    error_message = "A VNet name is at most 8 lowercase alphanumerics starting with a letter."
  }
}

variable "private_cidr" {
  description = "Production's private network; the host takes .1, the edge .10, the ES nodes .11 to .13, the servers .20, .22 and .23, the migration .21, Summit 42 .24, the license key server .25 and its database .26"
  type        = string
  default     = "10.10.0.0/24"
}

variable "edge_ip" {
  description = "The LAN address the router reserves for the edge's MAC, in CIDR notation; the interface takes it by DHCP, since the router forwards by device and reserves the address when it does, and the nodes dial every server there"
  type        = string
}

variable "edge_mac" {
  description = "The edge's LAN MAC address, fixed so the router's reservation and forward survive a container replacement"
  type        = string
}

variable "loki_ip" {
  description = "Production's Loki's LAN address in CIDR notation"
  type        = string
}

variable "tempo_ip" {
  description = "Production's Tempo's LAN address in CIDR notation"
  type        = string
}

variable "mimir_ip" {
  description = "Production's Mimir's LAN address in CIDR notation"
  type        = string
}

variable "gateway" {
  description = "The LAN's default gateway"
  type        = string
}

variable "dns_servers" {
  description = "Resolvers for every container"
  type        = list(string)
}

# ── Disks and directories ─────────────────────────────────────────────────────

variable "es_data_dirs" {
  description = "Host directories production's three Elasticsearch nodes keep their data in, one physical disk each: the ZFS datasets host/prepare-host.sh creates"
  type        = list(string)
  default     = ["/es1/data", "/es2/data", "/es3/data"]
  validation {
    condition     = length(var.es_data_dirs) == 3
    error_message = "Three Elasticsearch data directories, one per node: quorum survives one disk only with three master-eligible nodes."
  }
}

variable "data_dir" {
  description = "Host directory the other containers' state and config live under"
  type        = string
  default     = "/var/lib/kinotic"
}

variable "secrets_dir" {
  description = "Host directory the operator places secrets in (sync-secrets.sh); the applier merges them, terraform never reads them"
  type        = string
  default     = "/etc/kinotic/secrets"
}

# ── Images ────────────────────────────────────────────────────────────────────

variable "kinotic_version" {
  description = "The tag develop's builds of the three servers' images and kinotic-migration's move to; a stack with no release in releases runs it, and redeploy.sh resolves it to the build's own sha-<commit> tag"
  type        = string
  default     = "5.0.0-SNAPSHOT"
}

variable "summit42_version" {
  description = "Tag of Summit 42's image, which production runs (the dev-server Azure root's settings)"
  type        = string
  default     = "0.1.0-SNAPSHOT"
}

variable "elasticsearch_version" {
  type    = string
  default = "9.6.0"
}

variable "loki_version" {
  type    = string
  default = "3.4.2"
}

variable "tempo_version" {
  type    = string
  default = "2.6.1"
}

variable "mimir_version" {
  type    = string
  default = "2.14.3"
}

variable "license_server_version" {
  description = "The license key server's image tag on Docker Hub: main follows the license-key-server repository's default branch"
  type        = string
  default     = "main"
}

variable "openfga_version" {
  description = "OpenFGA, the authorization engine; the tag compose.openfga.yml runs"
  type        = string
  default     = "v1.21.0"
}

variable "curl_version" {
  description = "The curl image the one-shot store creation runs; the tag compose.openfga.yml runs"
  type        = string
  default     = "8.17.0"
}

variable "gitea_version" {
  description = "Each stack's Gitea, which hosts the repositories of organizations that have not linked GitHub; the rootless image compose.gitea.yml runs"
  type        = string
  default     = "28.2.0-rootless"
}

variable "postgres_version" {
  description = "Postgres, which holds the license key server's database and, in a server of its own per stack, OpenFGA's; its major version names the binaries' directory"
  type        = string
  default     = "17.12"
}

variable "haproxy_version" {
  description = "The edge's HAProxy, from the 3.2 LTS line"
  type        = string
  default     = "3.2.24"
}

# ── Sizing ────────────────────────────────────────────────────────────────────

variable "server_cores" {
  description = "Per server"
  type        = number
  default     = 4
}

variable "server_memory_mb" {
  description = "Per server"
  type        = number
  default     = 4096
}

variable "es_cores" {
  type    = number
  default = 2
}

variable "es_memory_mb" {
  description = "Per node; half of it is heap"
  type        = number
  default     = 4096
}

variable "azure_state_path" {
  description = "The dev-server Azure root's state file, whose outputs configure the servers"
  type        = string
  default     = "../azure/dev-server/terraform.tfstate"
}

variable "vm_nodes" {
  description = "The ssh targets (user@host) of production's nodes, which redeploy.sh keeps on its release's vm-manager"
  type        = list(string)
  default     = []
}

variable "vm_manager_version" {
  description = "The @kinotic-ai/vm-manager npm dist-tag stage follows, which production then gets by promotion; a SNAPSHOT server pairs with the beta tag"
  type        = string
  default     = "beta"
}

# ── Stage ─────────────────────────────────────────────────────────────────────

variable "stage" {
  description = "The stage stack, which runs beside production and follows develop; null runs production alone. Its stores take three free LAN addresses, its nodes are the ssh targets redeploy.sh keeps on its vm-manager, and its Azure outputs are the dev-server root's stage workspace"
  type = object({
    loki_ip          = string
    tempo_ip         = string
    mimir_ip         = string
    vm_nodes         = optional(list(string), [])
    private_network  = optional(string, "kstage")
    private_cidr     = optional(string, "10.10.1.0/24")
    es_data_dir      = optional(string, "/es1/stage")
    azure_state_path = optional(string, "../azure/dev-server/terraform.tfstate.d/stage/terraform.tfstate")
  })
  default = null
}

variable "releases" {
  description = "What redeploy.sh last deployed to each stack, by stack name: the sha-<commit> tag of Kinotic's images, the kinotic-frontend tree its UIs were built from, and the vm-manager version its nodes run. redeploy.sh writes it to releases.auto.tfvars.json"
  type = map(object({
    kinotic    = string
    frontend   = optional(string)
    vm_manager = optional(string)
  }))
  default = {}
}

# ── Workload nodes ────────────────────────────────────────────────────────────

variable "workers" {
  description = "The workload nodes this host runs as VMs, by hostname: each an Ubuntu VM on the LAN with its own XFS disks for Docker's data root and the workload data, which the node kit (deployment/vm-node) provisions"
  type = map(object({
    vm_id            = number
    ip               = string
    cores            = number
    memory_mb        = number
    docker_disk_gb   = optional(number, 100)
    workload_disk_gb = optional(number, 50)
  }))
  default = {}
}

variable "worker_ssh_keys" {
  description = "Public keys that may ssh to each worker as kinotic, the user the node kit runs as"
  type        = list(string)
  default     = []
}

variable "worker_image_url" {
  description = "The Ubuntu cloud image the workers are created from; the node kit needs 22.04 or later"
  type        = string
  default     = "https://cloud-images.ubuntu.com/releases/resolute/release/ubuntu-26.04-server-cloudimg-amd64.img"
}
