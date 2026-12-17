#!/bin/bash
# Dumps each stack's Gitea, the only copy of the repositories of the organizations that have not
# linked GitHub, and uploads the dump to the Azure container named in that stack's
# <prefix>gitea-backup.env (sync-secrets.sh), as <prefix>gitea-<UTC time>.tar.gz. The dump is
# Gitea's own (gitea dump: the repositories, the database and app.ini), taken while it serves.
# An empty dump is refused, and a failure at any step fails the unit.
#
# Restore, into the stack's Gitea stopped with its data directories emptied: unpack the dump and
# follow Gitea's restore steps (https://docs.gitea.com/administration/backup-and-restore), putting
# repos/ under <data_dir>/data/<prefix>gitea/git/repositories, gitea-db.sql into the SQLite database
# and app.ini into <data_dir>/data/<prefix>gitea-config
set -euo pipefail

SECRETS_DIR="${SECRETS_DIR:-/etc/kinotic/secrets}"
status=0
dump=""
# also when systemd stops a run that passed its deadline
trap 'rm -f "$dump"' EXIT

for prefix in "" "stage-"; do
  vmid=$(pct list | awk -v name="${prefix}gitea" '$NF == name { print $1 }')
  [ -n "$vmid" ] || continue
  env_file="$SECRETS_DIR/${prefix}gitea-backup.env"
  # read, not sourced: a SAS joins its fields with &, which a shell takes as a control operator
  container_url=$(sed -n 's/^GITEA_BACKUP_CONTAINER_URL=//p' "$env_file" 2>/dev/null || true)
  sas=$(sed -n 's/^GITEA_BACKUP_SAS=//p' "$env_file" 2>/dev/null || true)
  if [ -z "$container_url" ] || [ -z "$sas" ]; then
    echo "${prefix}gitea-backup.env names no destination" >&2
    status=1
    continue
  fi

  dump=$(mktemp)
  # Gitea refuses to run as root, so the dump runs as the image's git user, with the image's environment
  if pct exec "$vmid" -- su git -s /bin/sh -c \
       'GITEA_WORK_DIR=/var/lib/gitea GITEA_CUSTOM=/var/lib/gitea/custom HOME=/var/lib/gitea/git TMPDIR=/tmp/gitea /usr/local/bin/gitea -c /etc/gitea/app.ini dump --type tar.gz --file - --tempdir /tmp/gitea --quiet' \
       > "$dump" \
     && [ "$(stat -c %s "$dump")" -gt 1024 ]; then
    name="${prefix}gitea-$(date -u +%Y%m%dT%H%M%SZ).tar.gz"
    # Streamed from the file, so the dump is never held in memory; a single Put Blob takes up to 5000 MiB
    if curl -sS --fail-with-body -T "$dump" -H 'x-ms-blob-type: BlockBlob' -H 'x-ms-version: 2021-08-06' \
         "$container_url/$name?$sas" >/dev/null; then
      echo "uploaded $name, $(stat -c %s "$dump") bytes"
    else
      echo "uploading $name failed" >&2
      status=1
    fi
  else
    echo "the dump of ${prefix}gitea failed or is empty" >&2
    status=1
  fi
  rm -f "$dump"
done

exit $status
