output "proxmox_host" {
  description = "The host, for sync-secrets.sh and ssh"
  value       = var.proxmox_host
}

output "edge_ip" {
  description = "The edge's LAN address, which the router forwards 443 to and the nodes dial every server at"
  value       = local.edge_ip
}

# Each stack's nodes take its vm_manager_env as /etc/kinotic/vm-manager.env and its hosts_entry
# as a line of /etc/hosts, so every server's name verifies against its certificate and resolves
# to the edge on the LAN; the machine credentials, which are also the node's identity, go in
# vm-manager.secrets.env beside it (deployment/vm-node/README.md)
output "stacks" {
  description = "Each stack by name: its servers' hostnames and images, its migration, its Elasticsearch URL, its UIs' hostnames, its nodes and their configuration, and the image tag it runs"
  value = { for name, stack in module.stack : name => {
    server_hostnames  = stack.server_hostnames
    kinotic_images    = { for container, image in stack.kinotic_images : container => image.reference }
    migration         = stack.migration
    elasticsearch_url = stack.elasticsearch_url
    portal_hostname   = local.stacks[name].azure.portal_hostname
    console_hostname  = local.stacks[name].azure.console_hostname
    vm_nodes          = local.stacks[name].vm_nodes
    vm_manager_env    = stack.vm_manager_env
    hosts_entry       = "${local.edge_ip} ${join(" ", values(stack.server_hostnames))}"
    kinotic_version   = try(var.releases[name].kinotic, var.kinotic_version)
  } }
}

output "containers" {
  description = "Each container's vmid, for pct"
  value       = { for name, c in local.containers : name => c.vm_id }
}

output "kinotic_version" {
  description = "The tag develop's builds move to, which redeploy.sh resolves to a build's sha-<commit> tag for stage"
  value       = var.kinotic_version
}

output "releases" {
  description = "What redeploy.sh last deployed to each stack"
  value       = var.releases
}

output "vm_manager_version" {
  description = "The vm-manager dist-tag stage follows"
  value       = var.vm_manager_version
}

output "license_server_version" {
  description = "The license key server's image tag, which redeploy.sh compares against Docker Hub"
  value       = var.license_server_version
}

output "summit42_image" {
  description = "Summit 42's image on Docker Hub when production runs it, which redeploy.sh compares against what the host runs; null otherwise"
  value       = try(module.stack["production"].kinotic_images["summit-42"].reference, null)
}
