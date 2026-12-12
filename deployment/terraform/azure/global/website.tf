# ── The website ──────────────────────────────────────────────────────────────
# kinotic.ai is served by the website Worker from the generated site (Workers static assets), which
# .github/workflows/website-deploy.yml deploys with wrangler together with its route on the apex
# (website/wrangler.jsonc). The Worker answers the apex in full, so its record points at TEST-NET-1
# (RFC 5737), never routed, as the platform UIs' records do. www.kinotic.ai is redirected to the
# apex by the zone's redirect rule below and reaches no Worker.

resource "cloudflare_dns_record" "website" {
  zone_id = cloudflare_zone.main.id
  name    = var.domain_name
  type    = "A"
  content = "192.0.2.1"
  proxied = true
  ttl     = 1
  comment = "The website, served by the website Worker (website/wrangler.jsonc)"
}

resource "cloudflare_dns_record" "website_www" {
  zone_id = cloudflare_zone.main.id
  name    = "www.${var.domain_name}"
  type    = "A"
  content = "192.0.2.1"
  proxied = true
  ttl     = 1
  comment = "Redirected to the apex by the zone's redirect rule"
}

# The zone's one Single Redirects ruleset. A zone holds one ruleset per phase, so a redirect rule made
# in the dashboard means the ruleset already exists: import it (an import block with its id) and carry
# its rules over here before the first apply, or the create fails.
resource "cloudflare_ruleset" "redirects" {
  zone_id = cloudflare_zone.main.id
  name    = "Redirects"
  kind    = "zone"
  phase   = "http_request_dynamic_redirect"

  rules = [
    {
      ref         = "www_to_apex"
      description = "www.${var.domain_name} to the apex, keeping the path and query"
      expression  = "(http.host eq \"www.${var.domain_name}\")"
      action      = "redirect"
      action_parameters = {
        from_value = {
          status_code           = 301
          preserve_query_string = true
          target_url = {
            expression = "concat(\"https://${var.domain_name}\", http.request.uri.path)"
          }
        }
      }
    }
  ]
}
