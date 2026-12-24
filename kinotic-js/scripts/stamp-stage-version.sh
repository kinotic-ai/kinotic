#!/usr/bin/env bash
# Gives every first-party npm package the version the staging branch publishes this commit's packages as,
# and pins the CLI and the workload runner to it. The staging workflows run it in their own checkouts, and
# its edits are never committed: a branch's package.json files hold the versions develop publishes.
#
# The version is 0.0.0-stage.N, N being the number of commits in the history, so the npm release and the
# images built from one commit agree on it and a later commit's is higher. 5.0.0-stage.N would satisfy the
# ^5.0.0-beta.N ranges projects hold on released packages, since "stage" sorts after "beta".
#
# Needs the full git history, bun and jq. Prints the version.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

if [ "$(git rev-parse --is-shallow-repository)" = true ]; then
  echo "The version counts the commits in the history, which a shallow clone lacks" >&2
  exit 1
fi
version="0.0.0-stage.$(git rev-list --count HEAD)"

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
(cd workspace && bun install --lockfile-only >&2)
echo "$version"
