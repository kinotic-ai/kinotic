#!/usr/bin/env bash
# Generates what a stack of the development server needs that nothing else issues, as the secret
# files of the operator keychain (../dev-server-secret-file.sh), which sync-secrets.sh places in the
# host's secrets directory. Each server's directory is bind-mounted at /etc/kinotic in that server's
# container; the env files are merged into a container's environment by the applier on the host.
# Nothing here passes through terraform.
#
#   generate-secrets.sh [production|stage]    production by default
#
# A stage file's path carries the stage- prefix its containers do (stage-kinotic-servers.env,
# stage-kinotic-server-management/secrets.yml); stage runs no license key server.
#
#   kinotic-servers.env                       AZURE_CLIENT_SECRET, from the Azure root, merged
#                                             into every server's environment
#   kinotic-<org|system|app>-server/secrets.yml
#                                             the secret-storage master key, the same for every
#                                             server; the org and system servers', which load the
#                                             GitHub module, also the GitHub App's private key and
#                                             webhook secret; the org server's also the Turnstile
#                                             site's secret key and the Meta Conversions API's
#                                             dataset id and access token
#   kinotic-<org|system|app>-server/platform-secrets/jwt-signing-keys
#                                             the server's own JWT key set: an activeKeyId and
#                                             a keys list, so a key can be added at migration
#   license-key-server.env                    the license key server's Azure secrets and its
#                                             database password
#   licenses-db.env                           the same password, as the database's POSTGRES_PASSWORD
#   licenses-db-backup.env                    where kinotic-licenses-backup uploads the database's
#                                             dumps, from the Azure root
set -euo pipefail

FILES="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/../dev-server-secret-file.sh"
STACK="${1:-production}"
case "$STACK" in
  production) PREFIX="" ;;
  stage) PREFIX="stage-" ;;
  *) echo "usage: $0 [production|stage]" >&2; exit 2 ;;
esac
# A production file's path has no prefix, so it is every path without stage's
existing="$("$FILES" list | { if [[ -n "$PREFIX" ]]; then grep "^$PREFIX" || true; else grep -v '^stage-' || true; fi; })"
[ -z "$existing" ] || { echo "The keychain holds $STACK's secret files; refusing to overwrite generated secrets" >&2; exit 1; }

key() { openssl rand -base64 32; }
password() { openssl rand -base64 24 | tr -d '/+=' | cut -c1-24; }

# SecretNameDeriver derives every stored secret's name from it, and the servers store and read
# the same secrets, so there is one
master_key="$(key)"

master_key_yaml="# Imported by the dev-server profile (application-dev-server.yml)
kinotic:
  domain:
    secretStorage:
      # Generated once: SecretNameDeriver derives every stored secret's name from it, so it
      # is carried to the cloud at migration
      masterKey: \"$master_key\""
# Stage has a GitHub App of its own, whose webhook is stage's management server: its id and slug are
# set here too, and its webhook secret is generated, for the App's settings page to take. Each is
# set before the App exists, since the servers refuse to start with one blank.
if [[ "$STACK" == stage ]]; then
  github_app_yaml="
      # The stage GitHub App's id and slug, from its settings page
      appId: \"0\"
      appSlug: \"kinotic-ai-stage\""
  webhook_secret="$(openssl rand -hex 32)"
else
  github_app_yaml=""
  webhook_secret=""
fi
github_yaml="  managementApi:
    github:${github_app_yaml}
      # The GitHub App's private key, from its settings page, and its webhook secret
      appPrivateKey: |
        -----BEGIN RSA PRIVATE KEY-----
        -----END RSA PRIVATE KEY-----
      webhookSecret: \"$webhook_secret\""
turnstile_yaml="  managementServer:
    turnstile:
      # The portal's Turnstile site's secret key: terraform output -raw turnstile_secret_key, in
      # deployment/terraform/azure/dev-server
      secretKey: \"\"
    metaConversions:
      # Reports each new organization and its first deployment to Meta's Conversions API while the
      # system's kinotic.cloud feature flag is on. Set the Meta Pixel's id as datasetId and the access
      # token from Events Manager (Settings, Conversions API)
      datasetId: \"\"
      accessToken: \"\""
system_api_yaml="  systemApi:
    hubSpot:
      # Sends every organization's members to HubSpot as leads while the system's kinotic.cloud feature
      # flag is on. Set a HubSpot service key that may write contacts
      accessToken: \"\"
    metaAds:
      # Reads the names of the ads that brought founders from Meta. Set a system user's access token
      # with the ads_read permission on the ad account
      accessToken: \"\""

for server in kinotic-server-management kinotic-server-system kinotic-server-app; do
  printf '{"activeKeyId":"v1","keys":[{"id":"v1","key":"%s"}]}\n' "$(key)" \
    | "$FILES" put "$PREFIX$server/platform-secrets/jwt-signing-keys"
done
printf '%s\n' "$master_key_yaml" "$github_yaml" "$turnstile_yaml" | "$FILES" put "${PREFIX}kinotic-server-management/secrets.yml"
printf '%s\n' "$master_key_yaml" "$github_yaml" "$system_api_yaml" | "$FILES" put "${PREFIX}kinotic-server-system/secrets.yml"
printf '%s\n' "$master_key_yaml" | "$FILES" put "${PREFIX}kinotic-server-app/secrets.yml"

"$FILES" put "${PREFIX}kinotic-servers.env" <<ENV
# terraform output -raw secrets_env, in deployment/terraform/azure/dev-server's $([[ "$STACK" == stage ]] && echo stage || echo default) workspace
AZURE_CLIENT_SECRET=
KINOTIC_DOMAIN_PUBLISHEDSITES_CLOUDFLARE_APITOKEN=
ENV

if [[ "$STACK" == stage ]]; then
  echo "Stored in the keychain. With ../dev-server-secret-file.sh edit <file>, fill in stage-kinotic-servers.env"
  echo "from the dev-server root's secrets_env output in its stage workspace, the stage GitHub App's id, slug,"
  echo "private key and webhook secret in stage-kinotic-server-management/secrets.yml and"
  echo "stage-kinotic-server-system/secrets.yml, and the stage workspace's turnstile_secret_key output in"
  echo "stage-kinotic-server-management/secrets.yml, then: ./sync-secrets.sh stage"
  exit 0
fi

# The license key server and its database share the database's password; the server's Azure
# half is the dev-server root's license_server_secrets_env output
db_password="$(password)"
"$FILES" put license-key-server.env <<ENV
# terraform output -raw license_server_secrets_env, in deployment/terraform/azure/dev-server
AZURE_CLIENT_SECRET=
KINOTIC_LICENSES_STAFFOIDC_CLIENTSECRET=
KINOTIC_LICENSES_DATABASE_PASSWORD=$db_password
ENV
echo "POSTGRES_PASSWORD=$db_password" | "$FILES" put licenses-db.env
"$FILES" put licenses-db-backup.env <<ENV
# terraform output -raw licenses_db_backup_env, in deployment/terraform/azure/dev-server
LICENSES_DB_BACKUP_CONTAINER_URL=
LICENSES_DB_BACKUP_SAS=
ENV

echo "Stored in the keychain. With ../dev-server-secret-file.sh edit <file>, fill in kinotic-servers.env,"
echo "license-key-server.env and licenses-db-backup.env from the dev-server root's secrets_env,"
echo "license_server_secrets_env and licenses_db_backup_env outputs, the GitHub App values in"
echo "kinotic-server-management/secrets.yml and kinotic-server-system/secrets.yml, and the dev-server root's"
echo "turnstile_secret_key output in kinotic-server-management/secrets.yml, then: ./sync-secrets.sh"
