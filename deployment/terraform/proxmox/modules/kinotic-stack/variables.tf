variable "name_prefix" {
  description = "Prefixed to every container name, host directory and secrets path of the stack; empty for production"
  type        = string
}

variable "vmid_offset" {
  description = "Added to every container's vmid: Elasticsearch from 101, the stores from 110, Gitea 113, OpenFGA's database 114, OpenFGA and its one-shot containers 115 to 117, the migration 120, the servers 121 to 123, the second copies of the management and app servers 128 and 129"
  type        = number
}

variable "private_network" {
  description = "The SDN VNet the stack's Elasticsearch nodes, migration, servers and Gitea attach to"
  type        = string
}

variable "private_cidr" {
  description = "That VNet's subnet: the host takes .1, the edge .10, the Elasticsearch nodes from .11, OpenFGA .15, its one-shot containers .16 and .17 and its database .18, the servers .20, .22 and .23, the migration .21, Gitea .27, the second copies .28 and .29"
  type        = string
}

variable "bridge" {
  description = "The LAN bridge Loki, Tempo and Mimir attach to"
  type        = string
}

variable "gateway" {
  description = "The LAN's default gateway"
  type        = string
}

variable "loki_ip" {
  description = "Loki's LAN address in CIDR notation"
  type        = string
}

variable "tempo_ip" {
  description = "Tempo's LAN address in CIDR notation"
  type        = string
}

variable "mimir_ip" {
  description = "Mimir's LAN address in CIDR notation"
  type        = string
}

variable "es_data_dirs" {
  description = "Host directories the Elasticsearch nodes keep their data in, one per node: three for a quorum that survives a lost disk, or one for a single-node cluster"
  type        = list(string)
  validation {
    condition     = contains([1, 3], length(var.es_data_dirs))
    error_message = "One Elasticsearch node, or three: quorum survives one disk only with three master-eligible nodes."
  }
}

variable "second_copies" {
  description = "Whether the management and app servers each run a second copy, which serves while the other is replaced"
  type        = bool
}

variable "sizing" {
  description = "Memory in MiB per container, and cores per server and Elasticsearch node; Elasticsearch's heap is half its memory"
  type = object({
    es_cores         = number
    es_memory_mb     = number
    server_cores     = number
    server_memory_mb = number
    migration_mb     = number
    loki_mb          = number
    tempo_mb         = number
    mimir_mb         = number
    openfga_mb       = number
    openfga_db_mb    = number
  })
}

variable "kinotic_version" {
  description = "Tag of the three servers' images and kinotic-migration's"
  type        = string
}

variable "azure" {
  description = "The stack's dev-server Azure root outputs"
  type        = any
}

variable "public_port" {
  description = "The port the edge serves every name on, which the workloads and nodes dial"
  type        = number
}

variable "images" {
  description = "Each image's entrypoint and environment, as its OCI config declares them, by image key"
  type        = map(object({ entrypoint = string, env = map(string) }))
}

variable "data_dir" {
  description = "Host directory the stack's state and config live under"
  type        = string
}

variable "secrets_dir" {
  description = "Host directory the operator places secrets in"
  type        = string
}
