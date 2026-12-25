#!/usr/bin/env bash
# Gives every first-party npm package the checked-out commit's stage version (stage-version.sh), and pins the
# CLI and the workload runner to it. A release of the staging branch runs it in its own checkouts, and its
# edits are never committed: a branch's package.json files hold the versions develop publishes.
#
# Needs the full git history, bun and jq.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

version=$(scripts/stage-version.sh)

edit() {   # <package.json> <jq filter>
  local edited
  edited=$(jq --arg version "$version" "$2" "$1")
  printf '%s\n' "$edited" > "$1"
}

for manifest in workspace/packages/*/package.json; do
  edit "$manifest" 'if .private then . else .version = $version end'
done
pins='.dependencies |= with_entries(if .key | startswith("@kinotic-ai/") then .value = $version else . end)'
edit kinotic-cli/package.json ".version = \$version | $pins"
edit workload-runner/package.json "$pins"

# bun writes a packed package's workspace: dependencies as the versions bun.lock records
(cd workspace && bun install --lockfile-only)
echo "Stamped $version"
