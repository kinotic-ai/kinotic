#!/usr/bin/env bash
# Places a stack's secret files the operator keychain holds (../dev-server-secret-file.sh) in the
# host's secrets directory, each server's directory owned by the user its container runs as, and
# restarts the stack's containers that read them: the applier for the servers, Gitea, Grafana, the license key server
# and its database, whose env files it merges, and a reboot for each server, which reads its mounted
# directory itself. The Cloudflare DNS token in kinotic-servers.env is also written into the
# credentials file certbot's dns-cloudflare plugin and kinotic-dyndns read, so the host's
# certificates and records follow the same token. The certificates certbot placed on the host are
# left alone.
#
#   sync-secrets.sh [production|stage] [host]    production by default; host defaults to the root's
#                                                proxmox_host output
#
# Production's files are every file without stage's stage- prefix, the license key server's among them.
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
STACK="${1:-production}"
case "$STACK" in
  production) PREFIX="" ;;
  stage) PREFIX="stage-" ;;
  *) echo "usage: $0 [production|stage] [host]" >&2; exit 2 ;;
esac
HOST="${2:-$(terraform -chdir="$HERE" output -raw proxmox_host)}"
FILES="$HERE/../dev-server-secret-file.sh"
DEST="${SECRETS_DIR:-/etc/kinotic/secrets}"
SNIPPETS="${SNIPPETS_DIR:-/var/lib/vz/snippets}"

# Each file goes from the keychain to the host over ssh, and is never a file of this Mac
"$FILES" list | { if [[ -n "$PREFIX" ]]; then grep "^$PREFIX" || true; else grep -v '^stage-' || true; fi; } | while IFS= read -r path; do
  "$FILES" get "$path" | ssh "root@$HOST" "install -D -m 0600 /dev/stdin '$DEST/$path'"
done
# cnb, uid 1002 and gid 1001 in the servers' containers, is 101002:101001 on the host
ssh "root@$HOST" "
  chmod -R u=rwX,go= '$DEST'
  chown -R 0:0 '$DEST'
  # Every stack's: the ownership above is reset across the whole directory
  for dir in '$DEST'/*kinotic-server-*; do
    # certbot's deploy hook installs each server's certificate into its certs directory
    [ -d \"\$dir\" ] && mkdir -p \"\$dir/certs\" && chown -R 101002:101001 \"\$dir\"
  done
  # licenses, uid and gid 10001 in the license key server's container; haproxy, 99, in the edge's
  [ -d '$DEST/license-key-server' ] && chown -R 110001:110001 '$DEST/license-key-server'
  [ -d '$DEST/edge' ] && chown -R 100099:100099 '$DEST/edge'
  token=\$(sed -n 's/^KINOTIC_DOMAIN_PUBLISHEDSITES_CLOUDFLARE_APITOKEN=//p' '$DEST/${PREFIX}kinotic-servers.env')
  [ -n \"\$token\" ] && printf 'dns_cloudflare_api_token = %s\n' \"\$token\" | install -m 0600 /dev/stdin /etc/kinotic/certbot-cloudflare.ini
  for manifest in '$SNIPPETS'/kinotic-${PREFIX}kinotic-server-*.manifest.json '$SNIPPETS/kinotic-${PREFIX}gitea.manifest.json' '$SNIPPETS/kinotic-${PREFIX}grafana.manifest.json' '$SNIPPETS/kinotic-${PREFIX}licenses-db.manifest.json' '$SNIPPETS/kinotic-${PREFIX}license-key-server.manifest.json'; do
    [ -e \"\$manifest\" ] && python3 '$SNIPPETS/kinotic-apply-container.py' \"\$manifest\"
  done
  # Each server reads secrets.yml and its key set from the mount, which the applier does not watch.
  # One at a time, each answering its ready check before the next, so a server with a second copy
  # stays up
  for manifest in '$SNIPPETS'/kinotic-${PREFIX}kinotic-server-*.manifest.json; do
    server=\$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))[\"vmid\"])' \"\$manifest\" 2>/dev/null)
    ready=\$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1])).get(\"ready\") or \"\")' \"\$manifest\" 2>/dev/null)
    if [ -n \"\$server\" ] && pct status \"\$server\" | grep -q running; then
      pct reboot \"\$server\"
      if [ -n \"\$ready\" ]; then
        for _ in \$(seq 1 60); do sh -c \"\$ready\" && break; sleep 5; done
      fi
    fi
  done
  true
"
