#!/usr/bin/env bash
# Puts maintenance.html in front of the portal and the system console while an environment's
# servers are down for planned work, and takes it away again. The customers' published sites are
# left as they are. Each UI's own page is kept beside it in the sites account as index.live.html
# until the page is taken away. The sites Worker keeps an index for a minute, so a change shows
# within the minute; a page already open in a browser changes when it is loaded again.
#
#   maintenance.sh <root> on|off|status
#
#   maintenance.sh dev-server on                    # the development server's production
#   TF_WORKSPACE=stage maintenance.sh dev-server on # its stage stack
#
# deploy-ui.sh uploads a UI's index, which takes the page away: run `off` before it.
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
USAGE="usage: maintenance.sh <root> on|off|status"
ROOT="$HERE/${1:?$USAGE}"
ACTION="${2:?$USAGE}"
[[ "$ACTION" =~ ^(on|off|status)$ ]] || { echo "$USAGE" >&2; exit 2; }

endpoint=$(terraform -chdir="$ROOT" output -raw sites_storage_blob_endpoint)
account=$(sed -E 's#https://([^.]+)\..*#\1#' <<<"$endpoint")
hostnames=("$(terraform -chdir="$ROOT" output -raw portal_hostname)" "$(terraform -chdir="$ROOT" output -raw console_hostname)")

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

blob() {   # <command> [args...]
  az storage blob "$@" --auth-mode login --account-name "$account" --container-name sites --only-show-errors
}

upload() {   # <file> <blob name>
  blob upload --file "$1" --name "$2" --content-type text/html --overwrite --no-progress >/dev/null
}

for hostname in "${hostnames[@]}"; do
  index="$hostname/index.html" live="$hostname/index.live.html"
  on=$(blob exists --name "$live" --query exists --output tsv)
  if [[ "$ACTION" == on ]]; then
    # kept once, so an `on` that is run again never keeps the maintenance page as the UI's own
    if [[ "$on" == false ]]; then
      blob download --name "$index" --file "$work/$hostname" --no-progress >/dev/null
      upload "$work/$hostname" "$live"
    fi
    upload "$HERE/maintenance.html" "$index"
    on=true
  elif [[ "$ACTION" == off && "$on" == true ]]; then
    blob download --name "$live" --file "$work/$hostname" --no-progress >/dev/null
    upload "$work/$hostname" "$index"
    # deleted last, so an `off` that stops partway can be run again
    blob delete --name "$live" >/dev/null
    on=false
  fi
  [[ "$on" == true ]] && echo "https://$hostname: maintenance page" || echo "https://$hostname: live"
done
