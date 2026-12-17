#!/usr/bin/env bash
# Deploys a stack's new release, and nothing else. Stage follows develop; production runs the
# release stage last deployed, so it never gets a build stage did not run first.
#
#   redeploy.sh stage [--dry-run]         develop's newest build of Kinotic's images, its
#                                         sha-<commit> tag, kinotic-frontend as this checkout
#                                         has it, and the vm-manager vm_manager_version resolves to
#   redeploy.sh production [--dry-run]    stage's release; then Summit 42 and the license key
#                                         server, which production alone runs and which follow
#                                         their own repositories
#
#   --dry-run prints the decisions and changes nothing
#
# A release is the three things the stack runs: the tag of Kinotic's server and migration images,
# the commit whose kinotic-frontend its portal and system console were built from, and the
# vm-manager version on its nodes. redeploy.sh records each stack's in releases.auto.tfvars.json,
# which the root reads, so a new tag replaces exactly the containers built from the old one, and a
# replaced migration runs again. The plan is refused when it would change another stack.
#
# Run it under ../with-dev-server-secrets.sh, whose root@pam password its plan and apply take.
#
# Runs from the machine that applies this root: terraform, az (signed in), pnpm, bun, and ssh to the
# host and the nodes. A config change in main.tf is still a terraform apply; this is for new builds.
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
AZURE="$HERE/../azure/dev-server"
REPO="$(cd "$HERE/../../.." && pwd)"
RELEASES="$HERE/releases.auto.tfvars.json"
STACK="${1:-}"
[[ "$STACK" == stage || "$STACK" == production ]] || { echo "usage: $0 <stage|production> [--dry-run]" >&2; exit 2; }
DRY_RUN=false
[[ "${2:-}" == "--dry-run" ]] && DRY_RUN=true
# The dev-server Azure root's workspace for the stack
[[ "$STACK" == stage ]] && WORKSPACE=stage || WORKSPACE=default

out() { terraform -chdir="$HERE" output -raw "$1"; }
stack() { terraform -chdir="$HERE" output -json stacks | python3 -c 'import sys, json; v = json.load(sys.stdin)[sys.argv[1]][sys.argv[2]]; print(v if isinstance(v, str) else json.dumps(v))' "$STACK" "$1"; }
azure() { TF_WORKSPACE="$WORKSPACE" terraform -chdir="$AZURE" output -json "$1" | python3 -c 'import sys, json; v = json.load(sys.stdin); print("" if v is None else v if isinstance(v, str) else json.dumps(v))'; }
release() {   # <stack> <field>: the field of the stack's recorded release, empty when it has none
  python3 -c 'import sys, json, os
p, stack, field = sys.argv[1:]
r = json.load(open(p))["releases"] if os.path.exists(p) else {}
print(r.get(stack, {}).get(field) or "")' "$RELEASES" "$1" "$2"
}
HOST="$(out proxmox_host)"
STATE="${STATE_DIR:-/var/lib/kinotic/state}"
MARKER="$STATE/images.deployed"

hub_digest() {   # <repository>:<tag>
  curl -fsS "https://hub.docker.com/v2/repositories/${1%:*}/tags/${1##*:}" \
    | python3 -c 'import sys, json; print(json.load(sys.stdin)["digest"])'
}

# Plans with the given arguments and applies the plan, refusing one that changes a resource of
# another stack: stage's resources are keyed by its stage- prefix, or by its name
apply_for_stack() {
  local plan
  plan="$(mktemp)"
  terraform -chdir="$HERE" plan -input=false -out="$plan" "$@" >/dev/null
  terraform -chdir="$HERE" show -json "$plan" | python3 -c '
import sys, json
stack = sys.argv[1]
foreign = []
for rc in json.load(sys.stdin).get("resource_changes", []):
    if rc["change"]["actions"] in (["no-op"], ["read"]):
        continue
    address = rc["address"]
    if address.startswith("terraform_data."):
        continue
    if ("[\"stage" in address) != (stack == "stage"):
        foreign.append(address)
if foreign:
    sys.exit("The plan changes another stack, which a redeploy of " + stack + " leaves alone; review and apply it with terraform:\n  " + "\n  ".join(foreign))
' "$STACK"
  terraform -chdir="$HERE" apply -input=false "$plan"
  rm -f "$plan"
}

wait_for() {   # <hostname>...
  for hostname in "$@"; do
    echo "==> Waiting for https://$hostname"
    for _ in $(seq 1 60); do
      # any HTTP status means the server's TLS listener is up behind the edge
      [[ "$(curl -s -o /dev/null -w '%{http_code}' --max-time 5 "https://$hostname/")" != "000" ]] && break
      sleep 5
    done
  done
}

# ---- the release -----------------------------------------------------------------------------
if [[ "$STACK" == stage ]]; then
  # develop's builds move kinotic_version; each is also tagged sha-<commit>, which stays put
  moving="$(out kinotic_version)"
  digest="$(hub_digest "kinoticai/kinotic-server-management:$moving")"
  kinotic="$(curl -fsS "https://hub.docker.com/v2/repositories/kinoticai/kinotic-server-management/tags?page_size=100&ordering=last_updated" \
    | python3 -c 'import sys, json
digest = sys.argv[1]
print(next((t["name"] for t in json.load(sys.stdin)["results"] if t["name"].startswith("sha-") and t.get("digest") == digest), ""))' "$digest")"
  [[ -n "$kinotic" ]] || { echo "No sha- tag on Docker Hub shares $moving's digest; the build that pushed it predates sha tags" >&2; exit 1; }
  frontend="$(git -C "$REPO" rev-parse HEAD)"
  [[ -n "$(git -C "$REPO" status --porcelain -- kinotic-frontend)" ]] && frontend="$frontend-dirty"
  vm_manager="$(npm view "@kinotic-ai/vm-manager@$(out vm_manager_version)" version 2>/dev/null | tail -1 | tr -d "'\"")"
else
  kinotic="$(release stage kinotic)"
  frontend="$(release stage frontend)"
  vm_manager="$(release stage vm_manager)"
  [[ -n "$kinotic" ]] || { echo "Stage has no release to promote: redeploy.sh stage first" >&2; exit 1; }
  [[ "$frontend" != *-dirty ]] || { echo "Stage's UIs were built from uncommitted kinotic-frontend changes, which production cannot be built from; commit them and redeploy stage" >&2; exit 1; }
fi
echo "==> Release for $STACK: Kinotic $kinotic, kinotic-frontend at ${frontend:-none}, vm-manager ${vm_manager:-none}"
# Recorded before it is deployed: a step that fails is retried by the next run, which finds the
# stack short of its release
if ! $DRY_RUN; then
  python3 -c 'import sys, json, os
p, stack, kinotic, frontend, vm_manager = sys.argv[1:]
doc = json.load(open(p)) if os.path.exists(p) else {"releases": {}}
doc["releases"][stack] = {"kinotic": kinotic, "frontend": frontend or None, "vm_manager": vm_manager or None}
json.dump(doc, open(p, "w"), indent=2)' "$RELEASES" "$STACK" "$kinotic" "$frontend" "$vm_manager"
fi

# ---- Kinotic's images ------------------------------------------------------------------------
deployed="$(stack kinotic_version)"
if [[ "$kinotic" == "$deployed" ]]; then
  echo "==> Images: $STACK runs Kinotic $kinotic"
elif $DRY_RUN; then
  echo "==> Images: $STACK runs Kinotic $deployed; would replace its servers and migration with $kinotic"
else
  echo "==> Images: $STACK runs Kinotic $deployed; replacing its servers and migration with $kinotic"
  # The marker is per vmid, so the migration's replacement would otherwise not run
  ssh "root@$HOST" "rm -f '$STATE/$(stack migration | python3 -c 'import sys, json; print(json.load(sys.stdin)["vm_id"])').ran'"
  apply_for_stack
  wait_for $(stack server_hostnames | python3 -c 'import sys, json; print(" ".join(h for n, h in json.load(sys.stdin).items() if n != "summit-42"))')
fi

# ---- the portal and the system console -------------------------------------------------------
portal_hostname="$(stack portal_hostname)"
deployed_tree="$(curl -fsS --max-time 10 "https://$portal_hostname/version.json" 2>/dev/null \
  | python3 -c 'import sys, json; print(json.load(sys.stdin).get("commitSha", ""))' 2>/dev/null || true)"
if [[ "$STACK" == stage ]]; then
  wanted_tree="$(git -C "$REPO" rev-parse HEAD:kinotic-frontend)"
  [[ "$frontend" == *-dirty ]] && wanted_tree="$wanted_tree-dirty"
else
  wanted_tree="$(git -C "$REPO" rev-parse "$frontend:kinotic-frontend")"
fi
if [[ "$wanted_tree" == "$deployed_tree" && "$wanted_tree" != *-dirty ]]; then
  echo "==> UIs: $portal_hostname serves kinotic-frontend $wanted_tree"
elif $DRY_RUN; then
  echo "==> UIs: kinotic-frontend is $wanted_tree, $portal_hostname serves ${deployed_tree:-nothing}; would build and deploy"
else
  echo "==> UIs: kinotic-frontend is $wanted_tree, $portal_hostname serves ${deployed_tree:-nothing}"
  if [[ "$STACK" == stage ]]; then
    TF_WORKSPACE=stage "$AZURE/../deploy-ui.sh" dev-server stage
  else
    # Built from the commit stage's were, in a worktree of its own
    worktree="$(mktemp -d)"
    git -C "$REPO" worktree add --detach "$worktree" "$frontend" >/dev/null
    KINOTIC_FRONTEND="$worktree/kinotic-frontend" "$AZURE/../deploy-ui.sh" dev-server dev-server
    git -C "$REPO" worktree remove --force "$worktree"
  fi
fi

# ---- the vm-manager on each node ---------------------------------------------------------------
stack vm_nodes | python3 -c 'import sys, json; print("\n".join(json.load(sys.stdin)))' | while read -r node; do
  [[ -z "$node" || -z "$vm_manager" ]] && continue
  installed="$(ssh -n "$node" "bun -e \"console.log(require('/opt/kinotic/vm-manager/node_modules/@kinotic-ai/vm-manager/package.json').version)\" 2>/dev/null" || true)"
  if [[ "$installed" == "$vm_manager" ]]; then
    echo "==> Node $node: vm-manager $installed"
  elif $DRY_RUN; then
    echo "==> Node $node: vm-manager ${installed:-absent}; would install $vm_manager"
  else
    echo "==> Node $node: vm-manager ${installed:-absent}; installing $vm_manager"
    rsync -rlt "$REPO/deployment/vm-node/" "$node:vm-node/"
    ssh -n "$node" "cd vm-node && sudo -n VM_MANAGER_VERSION='$vm_manager' ./install-vm-manager.sh"
  fi
done

[[ "$STACK" == production ]] || exit 0

# ---- Summit 42's image and the license key server's ------------------------------------------
# Neither is promoted from stage: each follows its own repository's default branch, by its tag's
# digest on Docker Hub. The marker holds one "name=digest" word per image.
deployed_images="$(ssh "root@$HOST" "cat '$MARKER' 2>/dev/null || true")"
deployed_digest() { tr ' ' '\n' <<<"$deployed_images" | sed -n "s/^$1=//p"; }
wanted_images="" changed=() changed_hosts=() replace=()
summit42_image="$(terraform -chdir="$HERE" output -json summit42_image | python3 -c 'import sys, json; print(json.load(sys.stdin) or "")')"
if [[ -n "$summit42_image" ]]; then
  digest="$(hub_digest "$summit42_image")"
  wanted_images="summit-42=$digest"
  if [[ "$digest" != "$(deployed_digest summit-42)" ]]; then
    changed+=(summit-42)
    changed_hosts+=("$(stack server_hostnames | python3 -c 'import sys, json; print(json.load(sys.stdin)["summit-42"])')")
    replace+=(-replace='proxmox_oci_image.stack["summit-42"]' -replace='proxmox_virtual_environment_container.fleet["summit-42"]')
  fi
fi
digest="$(hub_digest "kinoticai/license-key-server:$(out license_server_version)")"
wanted_images="$wanted_images license-key-server=$digest"
if [[ "$digest" != "$(deployed_digest license-key-server)" ]]; then
  changed+=(license-key-server)
  changed_hosts+=("$(azure license_server_hostnames | python3 -c 'import sys, json; print(json.load(sys.stdin)[0])')")
  replace+=(-replace=proxmox_oci_image.license_key_server -replace='proxmox_virtual_environment_container.fleet["license-key-server"]')
fi
if (( ${#changed[@]} == 0 )); then
  echo "==> Images: Summit 42 and the license key server are what the host runs"
elif $DRY_RUN; then
  echo "==> Images: a new digest for ${changed[*]}; would replace their containers"
else
  echo "==> Images: a new digest for ${changed[*]}; replacing their containers"
  apply_for_stack "${replace[@]}"
  # A replaced container keeps its vmid, which the apply step does not treat as a change
  ssh "root@$HOST" "python3 /var/lib/vz/snippets/kinotic-apply-container.py $(printf "'/var/lib/vz/snippets/kinotic-%s.manifest.json' " "${changed[@]}")"
  wait_for "${changed_hosts[@]}"
  ssh "root@$HOST" "echo '${wanted_images# }' > '$MARKER'"
fi

# ---- Summit 42's UI --------------------------------------------------------------------------
summit42_hostname="$(azure summit42_hostname)"
if [[ -n "$summit42_hostname" ]]; then
  summit42_commit="$(git ls-remote https://github.com/kinotic-ai/summit-42 refs/heads/main | cut -f1)"
  deployed_commit="$(curl -fsS --max-time 10 "https://$summit42_hostname/version.json" 2>/dev/null \
    | python3 -c 'import sys, json; print(json.load(sys.stdin).get("commitSha", ""))' 2>/dev/null || true)"
  if [[ "$summit42_commit" == "$deployed_commit" ]]; then
    echo "==> Summit 42: $summit42_hostname serves summit-42 $summit42_commit"
  elif $DRY_RUN; then
    echo "==> Summit 42: main is $summit42_commit, $summit42_hostname serves ${deployed_commit:-nothing}; would build and deploy"
  else
    echo "==> Summit 42: main is $summit42_commit, $summit42_hostname serves ${deployed_commit:-nothing}; building"
    checkout="$(mktemp -d)"
    git clone -q --depth 1 https://github.com/kinotic-ai/summit-42 "$checkout"
    (cd "$checkout/frontend" && bun install --frozen-lockfile && \
      VITE_KINOTIC_HOST="$(azure api_hostname)" VITE_KINOTIC_PORT=443 VITE_KINOTIC_USE_SSL=true \
      VITE_SUMMIT42_API_URL="https://$(azure summit42_api_hostname)" bun run build)
    printf '{"commitSha":"%s"}\n' "$(git -C "$checkout" rev-parse HEAD)" > "$checkout/frontend/dist/version.json"
    account="$(azure sites_storage_blob_endpoint | sed -E 's#https://([^.]+)\..*#\1#')"
    az storage blob upload-batch --auth-mode login --account-name "$account" \
      --destination sites --destination-path "$summit42_hostname" \
      --source "$checkout/frontend/dist" --overwrite --only-show-errors --no-progress >/dev/null
    rm -rf "$checkout"
  fi
fi
