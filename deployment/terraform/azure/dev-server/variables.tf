variable "project" {
  description = "Project name"
  type        = string
  default     = "kinotic"
}

variable "location" {
  description = "Azure region"
  type        = string
  default     = "centralus"
}

variable "api_label" {
  description = "The management server's label in the platform zone, after the environment's prefix (stage-): api for api.kinotic.ai, the API of the portal, the CLI and MCP hosts, and the GitHub App's webhook"
  type        = string
  default     = "api"
}

variable "system_api_label" {
  description = "The system server's label in the platform zone, after the environment's prefix: system-api for system-api.kinotic.ai, the system console's API"
  type        = string
  default     = "system-api"
}

variable "portal_label" {
  description = "The portal's label in the platform zone, after the environment's prefix, served by the sites Worker from the sites account: portal for portal.kinotic.ai"
  type        = string
  default     = "portal"
}

variable "console_label" {
  description = "The system console's label in the platform zone, after the environment's prefix, served the same way: console for console.kinotic.ai"
  type        = string
  default     = "console"
}

variable "trusted_ui_hostnames" {
  description = "Hostnames of the UIs built on Kinotic beside the portal and Summit 42 that the management server accepts CORS requests from and returns its sign-in, sign-up and invitation flows to"
  type        = list(string)
  default     = []
}

variable "public_ip" {
  description = "The public IPv4 address the router forwards 443 from, as the first value of every server's record; kinotic-dyndns.timer on the host keeps the records current afterwards"
  type        = string
}

variable "cloudflare_zone_name" {
  description = "The Cloudflare zone every environment's sites domain is in: the zone itself for production, stage.<zone> for stage"
  type        = string
  default     = "kinotic.io"
}

variable "cloudflare_zone_id" {
  description = "The zone's id; set it in local.auto.tfvars"
  type        = string
}

variable "cloudflare_account_id" {
  description = "The Cloudflare account the sites Worker is deployed in; set it in local.auto.tfvars"
  type        = string
}

variable "cloudflare_api_token" {
  description = "The token this root applies the zones with: Workers Scripts and Turnstile Sites edit on the account, DNS, Workers routes and zone settings edit on the customers' zone and the platform zone; with-dev-server-secrets.sh sets it from the operator keychain (proxmox/README.md, Operator secrets)"
  type        = string
  sensitive   = true
}

variable "cloudflare_dns_api_token" {
  description = "A token holding DNS edit on the platform zone and the customers' zone and nothing else, placed on the host for the servers to create organizations' sites records with, for certbot's DNS-01 challenges and for kinotic-dyndns; with-dev-server-secrets.sh sets it from the operator keychain (proxmox/README.md, Operator secrets)"
  type        = string
  sensitive   = true
}

variable "system_sign_in_provider_ids" {
  description = "By environment, the id each system console gave its Entra sign-in provider, the last segment of the callback URL it shows; an environment is absent until the provider is added there"
  type        = map(string)
  default     = {}
}
