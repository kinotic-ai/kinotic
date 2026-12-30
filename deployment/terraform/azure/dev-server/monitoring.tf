# ── Alert email ───────────────────────────────────────────────────────────────
# The identity Grafana on the development server sends its alerts as (proxmox/monitoring.tf), through
# the email service's SMTP endpoint, which takes an SMTP username linked to the application and the
# application's client secret as its password. Its role covers the email service alone, and holds only the
# permissions sending over SMTP needs.

locals {
  # The username's domain is the sender's, which is one the email service is linked to
  alerts_smtp_username = "${var.project}-${local.environment}-alerts@${local.global.email_sender_domain}"
}

resource "azuread_application" "alerts" {
  count = local.settings.monitoring ? 1 : 0

  display_name = "${var.project}-${local.environment}-alerts"
}

resource "azuread_service_principal" "alerts" {
  count = local.settings.monitoring ? 1 : 0

  client_id = azuread_application.alerts[0].client_id
}

resource "azuread_application_password" "alerts" {
  count = local.settings.monitoring ? 1 : 0

  application_id = azuread_application.alerts[0].id
  display_name   = "${var.project}-${local.environment}-alerts"
  # The provider's own default is two years, and an expired password would silence every email
  end_date = "2031-12-10T00:00:00Z"
}

# What Azure requires of an application that sends over SMTP. The email service is shared with the servers, so
# the role leaves out reading its access keys and deleting it, which Contributor would allow.
resource "azurerm_role_definition" "smtp_sender" {
  count = local.settings.monitoring ? 1 : 0

  name        = "${var.project}-${local.environment}-smtp-sender"
  description = "Send email over SMTP through a communication service"
  # A role is assignable from a resource group up; the assignment below narrows it to the email service
  scope = regex("^/subscriptions/[^/]+/resourceGroups/[^/]+", local.global.email_communication_service_id)

  permissions {
    actions = [
      "Microsoft.Communication/CommunicationServices/Read",
      "Microsoft.Communication/CommunicationServices/Write",
      "Microsoft.Communication/EmailServices/write",
    ]
  }
}

resource "azurerm_role_assignment" "alerts_email" {
  count = local.settings.monitoring ? 1 : 0

  scope                            = local.global.email_communication_service_id
  role_definition_id               = azurerm_role_definition.smtp_sender[0].role_definition_resource_id
  principal_id                     = azuread_service_principal.alerts[0].object_id
  skip_service_principal_aad_check = true
}

resource "azapi_resource" "alerts_smtp_username" {
  count = local.settings.monitoring ? 1 : 0

  type      = "Microsoft.Communication/communicationServices/smtpUsernames@2025-09-01"
  parent_id = local.global.email_communication_service_id
  name      = "${var.project}-${local.environment}-alerts"

  body = {
    properties = {
      username           = local.alerts_smtp_username
      entraApplicationId = azuread_application.alerts[0].client_id
      tenantId           = module.environment.tenant_id
    }
  }

  depends_on = [azurerm_role_assignment.alerts_email]
}

output "alerts_smtp_env" {
  description = "The email service's SMTP credentials, for the keychain's grafana.env (dev-server-secret-file.sh), or null where no monitoring runs"
  value = local.settings.monitoring ? join("\n", [
    "GF_SMTP_USER=${local.alerts_smtp_username}",
    "GF_SMTP_PASSWORD=${azuread_application_password.alerts[0].value}",
  ]) : null
  sensitive = true
}
