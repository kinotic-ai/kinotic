#!/bin/bash
# Dumps production's Gitea, the only copy of the repositories of the organizations that have not
# linked GitHub, and uploads the dump to the Azure container named in gitea-backup.env
# (sync-secrets.sh), as gitea-<UTC time>.tar.gz. The dump is Gitea's own (gitea dump: the
# repositories, the database and app.ini), taken while it serves. An empty dump is refused, and a
# failure at any step fails the unit.
#
# Restore, into the Gitea container stopped with its data directories emptied: unpack the dump and
# follow Gitea's restore steps (https://docs.gitea.com/administration/backup-and-restore), putting
# repos/ under <data_dir>/data/gitea/git/repositories, gitea-db.sql into the SQLite database
# and app.ini into <data_dir>/data/gitea-config
set -euo pipefail

env_file="${SECRETS_DIR:-/etc/kinotic/secrets}/gitea-backup.env"
# read, not sourced: a SAS joins its fields with &, which a shell takes as a control operator
container_url=$(sed -n 's/^GITEA_BACKUP_CONTAINER_URL=//p' "$env_file")
sas=$(sed -n 's/^GITEA_BACKUP_SAS=//p' "$env_file")
[ -n "$container_url" ] && [ -n "$sas" ] || { echo "gitea-backup.env names no destination" >&2; exit 1; }

vmid=$(pct list | awk '$NF == "gitea" { print $1 }')
[ -n "$vmid" ] || { echo "the host has no gitea container" >&2; exit 1; }

dump=$(mktemp)
# also when systemd stops a run that passed its deadline
trap 'rm -f "$dump"' EXIT

# Gitea refuses to run as root, so the dump runs as the image's git user, with the image's environment
pct exec "$vmid" -- su git -s /bin/sh -c \
  'GITEA_WORK_DIR=/var/lib/gitea GITEA_CUSTOM=/var/lib/gitea/custom HOME=/var/lib/gitea/git TMPDIR=/tmp/gitea /usr/local/bin/gitea -c /etc/gitea/app.ini dump --type tar.gz --file - --tempdir /tmp/gitea --quiet' \
  > "$dump" || { echo "the dump of gitea failed" >&2; exit 1; }
size=$(stat -c %s "$dump")
[ "$size" -gt 1024 ] || { echo "the dump of gitea is empty" >&2; exit 1; }

name="gitea-$(date -u +%Y%m%dT%H%M%SZ).tar.gz"
# Streamed from the file, so the dump is never held in memory; a single Put Blob takes up to 5000 MiB
curl -sS --fail-with-body -T "$dump" -H 'x-ms-blob-type: BlockBlob' -H 'x-ms-version: 2021-08-06' \
  "$container_url/$name?$sas" >/dev/null || { echo "uploading $name failed" >&2; exit 1; }
echo "uploaded $name, $size bytes"
