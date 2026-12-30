#!/usr/bin/env bash
# Stores what Grafana needs to send alerts (monitoring.tf) as grafana.env, a secret file of the operator
# keychain (../dev-server-secret-file.sh): a generated admin password, the email service's SMTP
# credentials, read from the dev-server Azure root's alerts_smtp_env output, the addresses alerts go to, and
# the Teams channel's webhook, which it prompts for without echo. It refuses to overwrite a file it
# generated before, since Grafana keeps the admin password it was first started with.
#
#   generate-monitoring-secrets.sh <email address>[,<email address>...]
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
FILES="$HERE/../dev-server-secret-file.sh"
[[ $# -eq 1 && "$1" == *@* ]] || { echo "usage: $0 <email address>[,<email address>...]" >&2; exit 2; }
"$FILES" list | grep -qx grafana.env \
  && { echo "The keychain holds grafana.env; change it with ../dev-server-secret-file.sh edit" >&2; exit 1; }

smtp="$(terraform -chdir="$HERE/../azure/dev-server" output -raw alerts_smtp_env)"
[[ "$smtp" == GF_SMTP_USER=* ]] || { echo "The dev-server Azure root has no alerts_smtp_env output; apply it first" >&2; exit 1; }

printf 'Teams webhook URL: ' >&2
IFS= read -rs webhook
echo >&2
# Grafana refuses to start with a Teams contact point that has no address
[[ "$webhook" == https://* ]] || { echo "The webhook is an https:// address" >&2; exit 1; }

"$FILES" put grafana.env <<ENV
GF_SECURITY_ADMIN_PASSWORD=$(openssl rand -base64 32 | tr -d '/+=' | cut -c1-32)
$smtp
ALERT_EMAILS=$1
TEAMS_WEBHOOK_URL=$webhook
ENV
echo "Stored grafana.env in the keychain. Place it on the host before the apply that creates Grafana (README.md, Monitoring)"
