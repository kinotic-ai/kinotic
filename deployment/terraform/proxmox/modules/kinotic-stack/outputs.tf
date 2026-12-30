output "containers" {
  description = "Every container of the stack by name, as the root's fleet takes it; image is a key of the root's image ids"
  value       = local.containers
}

output "kinotic_images" {
  description = "The stack's own images by container name: the reference to pull and the file it is kept in, null for the provider's default"
  value       = local.kinotic_images
}

output "servers" {
  description = "Each server by container name, for the edge: the private address and port of each of its copies, and its hostnames"
  value = { for name, server in local.servers : "${var.name_prefix}${name}" => {
    addresses = [for instance in values(local.server_instances) : "${instance.private_ip}:${instance.port}" if instance.server == name]
    hostnames = server.hostnames
  } }
}

output "rollout" {
  description = "The containers a new Kinotic release replaces, in the order a rolling deploy replaces them one at a time: the migration, then each server followed by its second copy"
  value = concat(["${var.name_prefix}kinotic-migration"], flatten([
    for name, server in local.servers : [
      for instance_name, instance in local.server_instances : "${var.name_prefix}${instance_name}" if instance.server == name
    ]
  ]))
}

output "migration" {
  description = "The migration container's name and vmid"
  value       = { name = "${var.name_prefix}kinotic-migration", vm_id = 120 + var.vmid_offset }
}

output "elasticsearch_url" {
  description = "The stack's cluster on its private network, which the host reaches directly"
  value       = "http://${local.es_ips[0]}:9200"
}

# The machine credentials, which are also the node's identity, go in vm-manager.secrets.env
# beside it (deployment/vm-node/README.md). The system server is named
# as its certificate names it, and the node resolves that name to the edge (hosts_entry).
# Workloads resolve through the node's own dnsmasq on the docker bridge address, which is what
# lets a hostname in their egress policy be enforced; setup-node.sh prints the node's address.
output "vm_manager_env" {
  description = "The stack's nodes' /etc/kinotic/vm-manager.env: its system server and stores as the nodes reach them"
  value       = <<-EOT
    KINOTIC_VM_PROVIDER=CLOUD_HYPERVISOR
    KINOTIC_SERVER_HOST=${var.azure.system_api_hostname}
    KINOTIC_SERVER_PORT=${var.public_port}
    KINOTIC_SERVER_USE_SSL=true
    KINOTIC_WORKLOAD_DATA_DIR=/var/lib/kinotic/workloads
    KINOTIC_WORKLOAD_DNS=172.17.0.1
    KINOTIC_LOKI_URL=${local.service_urls["http://loki:3100"]}
    KINOTIC_TEMPO_URL=http://${local.tempo_ip}:4318
    KINOTIC_MIMIR_URL=${local.service_urls["http://mimir:9009"]}/otlp
  EOT
}

output "server_hostnames" {
  description = "Each server's first hostname by container name, which the edge routes to it"
  value       = { for name, server in local.servers : "${var.name_prefix}${name}" => server.hostnames[0] }
}
