# The development server on Proxmox

One Proxmox host runs the platform's services for two stacks, production and stage (below): for
each, a container per service — the org, system and app servers, the one-shot migration, Gitea, the
Elasticsearch nodes (production's three on a physical disk each), Loki, Tempo, Mimir — created
from the same images the compose stack pulls; and for both, the edge, an HAProxy container that
passes each TLS connection on the router's forwarded 443 to the server its SNI names. The portal
and the system console are served by the sites Worker from the Azure root's sites account
(`deployment/terraform/azure/deploy-ui.sh dev-server dev-server` uploads them), so the host
exposes the edge alone. The workload nodes are separate machines, or VMs on this host (`workers`),
provisioned with `deployment/vm-node` and configured from their stack's `vm_manager_env` in this
root's `stacks` output. The design and the reasons are on the
[Development Server](https://kinotic.ai/platform/development-server) page; this is the
runbook.

Terraform owns what the Proxmox API exposes: the private network the Elasticsearch nodes
live on, the images, the containers with their mounts, and the files it uploads to the
host. The API validates a container's environment as word-keyed, which Elasticsearch's
dotted settings are not, and writes no resolv.conf into an OCI image, so terraform uploads
a manifest per container and `host/kinotic-apply-container.py` applies it on the host: the
environment, the resolvers, the console log, the config files each store reads, and the
ownership of the directories each container mounts. The applier merges in the secrets the
operator placed on the host, so nothing secret goes through terraform or its state.

Proxmox creates a container only from an image whose layers name files by relative path, and the
buildpacks that build Kinotic's images name them by absolute path. After it pulls an image,
terraform runs `host/kinotic-relative-layer-paths.py` on the host, which removes the leading
slashes from the pulled archive.

Each container's state lives in a host directory and survives the container: the
Elasticsearch data on ZFS datasets `/es1/data`, `/es2/data`, `/es3/data`, one pool per
disk; everything else under `/var/lib/kinotic/data/<service>`; the config files under
`/var/lib/kinotic/config/<service>`; secrets under `/etc/kinotic/secrets`.

## Before the first apply

On the host, once. Proxmox VE 9.1 or later, installed by hand on the first disk; the
enterprise repository the installer enables answers 401 without a subscription, so disable
it and enable `pve-no-subscription` under Node → Repositories.

```bash
# The three Elasticsearch drives, whole, by stable id
ls -l /dev/disk/by-id/ | grep -v part
```

Terraform authenticates as `root@pam` with its password: bind mounts into containers are
allowed for that user alone, and an API token, even one without privilege separation,
authenticates as `root@pam!name` and fails the check.

Then `host/prepare-host.sh` with the three Elasticsearch disks: the ZFS pools, the
directories, the sysctl Elasticsearch needs, the datastore content types, the timer that
restarts a container whose entrypoint exited (Proxmox does not), the timer that keeps the
servers' DNS records on the router's public address, which the ISP changes, and the host's own
exposure: SSH by key only, rpcbind off, and the Proxmox firewall admitting SSH and the web UI
from the LAN alone. The key of whoever runs it must already be in root's `authorized_keys`:

```bash
scp host/prepare-host.sh host/kinotic-dyndns.py root@<host>:
ssh root@<host> ./prepare-host.sh /dev/disk/by-id/nvme-A /dev/disk/by-id/nvme-B /dev/disk/by-id/nvme-C
```

Uploads and the applier run over SSH as root, so the key of whoever runs terraform must be
in root's `authorized_keys` on the host and loaded in their agent.

The Azure side comes first: `deployment/terraform/azure/dev-server` (its README), applied
from the same checkout, because this root reads its outputs from that state file.

The `kinotic-server-management`, `kinotic-server-system`, `kinotic-server-app` and `kinotic-migration`
images at `kinotic_version` must carry the `dev-server` profile (`application-dev-server.yml`),
which imports the secrets file: without it a server starts with no master key. The nightly `gradle-build.yml` run promotes the
`-SNAPSHOT` tags from `develop`; `gh workflow run gradle-build.yml --ref develop` does it now.

## Operator secrets

The secrets the two roots apply with, the `dev-server` Azure root's two Cloudflare tokens and
`root@pam`'s password, live in a keychain of their own on the operator's Mac and in no file of
the checkout. `../with-dev-server-secrets.sh` reads them into the environment of the one
command it runs, as `TF_VAR_cloudflare_api_token`, `TF_VAR_cloudflare_dns_api_token` and
`TF_VAR_proxmox_password`, unlocking the keychain first with its password from the terminal when
it is locked. The keychain locks itself after 15 idle minutes and on sleep, so nothing reads the
secrets unless its owner unlocked it recently. Once, from the repository root:

```bash
security create-keychain ~/Library/Keychains/kinotic.keychain-db     # asks for the keychain's own password
security set-keychain-settings -l -u -t 900 ~/Library/Keychains/kinotic.keychain-db
deployment/terraform/set-dev-server-secret.sh kinotic-cloudflare-api-token
deployment/terraform/set-dev-server-secret.sh kinotic-cloudflare-dns-api-token
deployment/terraform/set-dev-server-secret.sh kinotic-proxmox-password
```

`set-dev-server-secret.sh` prompts for the value without echo and replaces an existing entry, so a
rotation is the same command. Every `terraform plan` or `apply` in either root, and
`redeploy.sh`, runs under the wrapper; `terraform output` and the scripts that only read outputs
need no secrets:

```bash
deployment/terraform/with-dev-server-secrets.sh terraform -chdir=deployment/terraform/proxmox apply
deployment/terraform/with-dev-server-secrets.sh deployment/terraform/proxmox/redeploy.sh stage
```

The secrets the servers read (`generate-secrets.sh`) are entries of the same keychain, one for each file of the
host's secrets directory and named by its path there, so no file of this Mac holds one.
`../dev-server-secret-file.sh` lists, prints, stores and edits them, and `sync-secrets.sh` sends each from the
keychain to the host:

```bash
deployment/terraform/dev-server-secret-file.sh list
deployment/terraform/dev-server-secret-file.sh edit license-key-server.env     # in $EDITOR
terraform output -raw secrets_env | deployment/terraform/dev-server-secret-file.sh put kinotic-servers.env
```

A copy of the keychain file and of its password, kept away from this Mac, is the backup of every secret: the master
key and the JWT key sets among them are generated once and cannot be issued again.

Rotating the DNS token reaches the host too: store the new value, apply the `dev-server` root,
store its `secrets_env` as the keychain's `kinotic-servers.env` again, and run
`sync-secrets.sh`, which installs it for the servers, certbot and `kinotic-dyndns`.

## Secrets and the certificates

Placed on the host before the first apply, so the servers start with everything they need:

```bash
./generate-secrets.sh
(cd ../azure/dev-server && terraform output -raw secrets_env) | ../dev-server-secret-file.sh put kinotic-servers.env   # the principal's secret and the Cloudflare DNS token
# The shared GitHub App's private key and webhook secret, in the servers that load the GitHub module:
../dev-server-secret-file.sh edit kinotic-server-management/secrets.yml
../dev-server-secret-file.sh edit kinotic-server-system/secrets.yml
(cd ../azure/dev-server && terraform output -raw turnstile_secret_key)   # → managementServer.turnstile.secretKey in kinotic-server-management/secrets.yml
# Optional: Meta's Conversions API, which reports each new organization as a Lead event and its first deployment as a CompleteRegistration, in the same file:
#   managementServer.metaConversions.datasetId: the Meta Pixel's id, .accessToken: from Events Manager; sent while the system's kinotic.cloud feature flag is on
# Optional: HubSpot, which every organization's members are sent to as leads, in kinotic-server-system/secrets.yml:
#   systemApi.hubSpot.accessToken: a HubSpot service key that may write contacts; sent while the system's kinotic.cloud feature flag is on
# Optional: the names of the Meta ads that brought founders, shown in the system console's Customer insights, in the same file:
#   systemApi.metaAds.accessToken: a Meta system user's access token with the ads_read permission on the ad account
./sync-secrets.sh production <host>
```

`sync-secrets.sh` also writes the Cloudflare DNS token from `kinotic-servers.env` into
`/etc/kinotic/certbot-cloudflare.ini` on the host, which certbot and `kinotic-dyndns` read, so
rotating the token is one `secrets_env` output and one sync.

Each server has a directory of its own, mounted at `/etc/kinotic` in its container: its
`secrets.yml`, its own JWT key set, and its certificate. The master key in the three
`secrets.yml` files is one key, since the servers store and read the same secrets. The generated
directory is the only copy of the JWT signing keys and the master key. Keep it somewhere safe and
out of the repository; they are carried to the cloud at migration. The two
roots' state files hold the principal's secret and the storage keys, so keep them at mode 0600.

Each server's certificate is issued on the host by certbot with the `dns-cloudflare` plugin and
the DNS token the `dev-server` root takes, which holds DNS edit on both zones: the platform zone
carries the management and system servers' names, the customers' zone the app server's,
`apps-api.kinotic.io` and every application's host under it. Each certificate is installed
into the directory that server's container mounts — `cnb`, uid 1002 and gid 1001 in the
container, is 101002:101001 on the host — and each container that runs the server is restarted
in turn, two minutes apart, so a server with a second copy stays up while both take the new
certificate:

```bash
ssh root@<host>
# pyOpenSSL 26 drops X509Req, which the josepy 1.x certbot pins still imports
python3 -m venv /opt/certbot && /opt/certbot/bin/pip install certbot certbot-dns-cloudflare "pyOpenSSL>=25,<26"
# /etc/kinotic/certbot-cloudflare.ini holds the DNS token; sync-secrets.sh wrote it from kinotic-servers.env
issue() {   # <server> <vmids> <name>...
  local server=$1 vmids=$2 name domains=(); shift 2
  for name in "$@"; do domains+=(-d "$name"); done
  /opt/certbot/bin/certbot certonly --non-interactive --agree-tos --email <you> --cert-name "$server" \
    --authenticator dns-cloudflare --dns-cloudflare-credentials /etc/kinotic/certbot-cloudflare.ini \
    --deploy-hook "install -m 0640 -o 101002 -g 101001 \"\$RENEWED_LINEAGE\"/fullchain.pem \"\$RENEWED_LINEAGE\"/privkey.pem /etc/kinotic/secrets/$server/certs/ && for vmid in $vmids; do pct reboot \$vmid; sleep 120; done 2>/dev/null || true" \
    "${domains[@]}"
}
issue kinotic-server-management "121 128" api.kinotic.ai
issue kinotic-server-system 122 system-api.kinotic.ai
issue kinotic-server-app "123 129" apps-api.kinotic.io '*.apps-api.kinotic.io'
echo '0 3 * * * root /opt/certbot/bin/certbot renew -q' > /etc/cron.d/certbot
```

A certificate issued before its server had a second copy takes the new hook with
`/opt/certbot/bin/certbot reconfigure --cert-name <server> --deploy-hook "<the hook above>"`.

### The license key server

The host also runs Minds Ignited's license key server (`kinotic-ai/license-key-server`) at the names Kinotic
connects to for keys: `licenses.kinotic.ai` for customers and renewing clusters, `licenses-console.kinotic.ai`
for staff. It is container 127 on `10.10.0.25`, with its Postgres database, `licenses-db`, as container 126 on
`10.10.0.26` (data in `/var/lib/kinotic/data/licenses-db`). The license server limits sign-in codes per client
address, read from `X-Forwarded-For`, so the edge terminates TLS for its two names, sets that header to the
address the connection came from and re-encrypts to the server; every other name still passes through unopened.

Its image is `kinoticai/license-key-server` on Docker Hub, which the license-key-server repository's
workflow publishes from `main`.

Its Azure identity, its staff sign-in registration and its records come from the `dev-server` root
(`license-server.tf`); `license_server_env` is its environment, and `license_server_secrets_env` goes into
the keychain's `license-key-server.env` with the database password, which `licenses-db.env` holds as
`POSTGRES_PASSWORD` (`generate-secrets.sh` writes both). One certificate names both hosts, installed into the
server's directory and, as the PEM HAProxy reads, into the edge's:

```bash
install -d -m 0700 -o 110001 -g 110001 /etc/kinotic/secrets/license-key-server/certs
install -d -m 0700 -o 100099 -g 100099 /etc/kinotic/secrets/edge
/opt/certbot/bin/certbot certonly --non-interactive --agree-tos --cert-name licenses --key-type ecdsa \
  --authenticator dns-cloudflare --dns-cloudflare-credentials /etc/kinotic/certbot-cloudflare.ini \
  --deploy-hook "install -m 0640 -o 110001 -g 110001 \"\$RENEWED_LINEAGE\"/fullchain.pem \"\$RENEWED_LINEAGE\"/privkey.pem /etc/kinotic/secrets/license-key-server/certs/ && cat \"\$RENEWED_LINEAGE\"/fullchain.pem \"\$RENEWED_LINEAGE\"/privkey.pem | install -m 0640 -o 100099 -g 100099 /dev/stdin /etc/kinotic/secrets/edge/licenses.pem && { pct reboot 127 2>/dev/null; pct reboot 124 2>/dev/null; true; }" \
  -d licenses.kinotic.ai -d licenses-console.kinotic.ai
```

Stripe is configured by adding `KINOTIC_LICENSES_STRIPE_SECRETKEY` and `KINOTIC_LICENSES_STRIPE_WEBHOOKSECRET` to
`license-key-server.env`, which `../dev-server-secret-file.sh setenv license-key-server.env
KINOTIC_LICENSES_STRIPE_SECRETKEY KINOTIC_LICENSES_STRIPE_WEBHOOKSECRET` prompts for, and running
`sync-secrets.sh`; until then purchases and trials fail and everything else works.

The database is backed up every night: `kinotic-licenses-backup.timer` on the host runs
`host/kinotic-licenses-backup.sh`, which dumps it with `pg_dump` and uploads `licenses-<UTC time>.sql.gz` to the
`licenses-db-backups` container of the snapshot storage account, where a dump is deleted after 90 days. Where it
uploads comes from the `dev-server` root's `licenses_db_backup_env` output, which is the keychain's
`licenses-db-backup.env`; the SAS in it can create a dump and can read or delete none, and
expires on 20 November 2031. `systemctl status kinotic-licenses-backup` shows the last run, and the script's header
has the restore command.

The deploy hook runs on every renewal too, which is all the certificate rotation there is.
`kinotic-dyndns.timer` reads the names to keep current from these certificates and the token
from the same ini, so it starts working with the first issuance; it rewrites the records of the
platform zone's names, the two API hosts, and leaves the app server's proxied records to the
`dev-server` root.

### Gitea

Each stack runs a Gitea container (vmid 113, stage's 213) at `.27` of its private network, which
hosts the repositories of the organizations that have not linked GitHub. Nothing outside the private
network reaches it, and it has no hostname, certificate or edge route: the management and system
servers administer it at `http://<.27>:3000`, and a person's Git client, a coding agent and a
deployment's sync workload clone and push through the management server's
`https://<api hostname>/git`, which forwards Git's requests to it for a token the system issued for
that repository alone. Gitea's own accounts and tokens never leave the servers. Gitea Actions and its package registry are switched off, one push carries at most
500 MiB, and the management server refuses the pushes of an organization whose repositories hold
`kinotic.managementApi.gitea.organizationStorageLimit` (1 GB) together. Gitea delivers each repository's
push webhook to the private address of the management server's first container, so a delivery
made while that container is being replaced fails. Its repositories and SQLite database are in
`/var/lib/kinotic/data/<prefix>gitea`, its `app.ini` in `/var/lib/kinotic/data/<prefix>gitea-config`.

Its administrator password is generated once per stack, after the Azure root's `gitea_backup_env` output exists
and before the stack's `terraform apply`: the management and system servers start only with the password in place.

```bash
./generate-gitea-secrets.sh production        # or stage
(cd ../azure/dev-server && terraform output -raw gitea_backup_env)   # production only → gitea-backup.env, with ../dev-server-secret-file.sh edit
./sync-secrets.sh production <host>
```

The management and system servers read the password from `gitea.yml` in their directories, the
Gitea container from `gitea.env`. Gitea keeps the administrator's password it was
created with, so rotating it means changing it in Gitea as well (`gitea admin user change-password`
inside the container) before syncing the new files.

Gitea is the only copy of those repositories, so production's is backed up every night (stage's holds
test repositories and is not): `kinotic-gitea-backup.timer` on the host runs
`host/kinotic-gitea-backup.sh`, which takes a `gitea dump` while it serves and uploads
`gitea-<UTC time>.tar.gz` to the `gitea-backups` container of production's snapshot storage account, where a dump is deleted after 30 days. The SAS
in `gitea-backup.env` can create a dump and can read or delete none, and expires on 10 December 2031.
`systemctl status kinotic-gitea-backup` shows the last run, and the script's header has the restore
steps. A host prepared before Gitea gets the timer by running `host/prepare-host.sh`'s Gitea block,
or by installing `kinotic-gitea-backup.sh` and its two units by hand.

## Applying

```hcl
# local.auto.tfvars (gitignored)
proxmox_host      = "192.168.1.10"       # root@pam's password is in the operator keychain (Operator secrets)
edge_ip           = "192.168.1.20/24"    # the address the router reserves for edge_mac; the interface takes it by DHCP
edge_mac          = "BC:24:11:00:00:01"
loki_ip           = "192.168.1.21/24"
tempo_ip          = "192.168.1.22/24"
mimir_ip          = "192.168.1.23/24"
# monitoring      = { grafana_ip = "192.168.1.24/24" }    # turns monitoring on, once its secrets are placed (Monitoring)
gateway           = "192.168.1.1"
dns_servers       = ["192.168.1.1"]
```

The provider verifies the API's TLS certificate, and the installer's is issued by the host's own
cluster CA, so before the first plan the operator's machine must trust that CA: copy
`/etc/pve/pve-root-ca.pem` from the host and add it as a trusted root, which an import alone does
not do:

```bash
scp root@192.168.1.10:/etc/pve/pve-root-ca.pem /tmp/pve-root-ca.pem
security add-trusted-cert -r trustRoot -k ~/Library/Keychains/login.keychain-db /tmp/pve-root-ca.pem
```

The host's certificate names the host by its hostname and address, so `proxmox_host` must be one of
those, or the check fails on the name even with the CA trusted. Installing a certificate the machine
already trusts on the host is the alternative. Until either is done, `-var proxmox_insecure=true` on
each command skips the check for that one run.

```bash
cd deployment/terraform/proxmox
terraform init
../with-dev-server-secrets.sh terraform apply
```

The apply creates the private network, pulls the images, creates every container stopped,
uploads the manifests, and runs the applier over them in startup order: the three
Elasticsearch nodes, then Loki, Tempo and Mimir, then the migration, which waits for
the cluster to be healthy, runs to completion, and is verified against the
`migration_history` index, then the three servers, which form one Ignite cluster over their
private addresses, then the edge.

The servers are on `https://api.kinotic.ai` (org), `https://system-api.kinotic.ai`
(system) and `https://apps-api.kinotic.io` with every application's
`https://<organizationId>--<applicationId>.apps-api.kinotic.io` (app) once the router
forwards 443 to the edge. The edge listens on 443 itself, because a consumer router forwards a
port only to the same port: an autodev hook the applier installs lowers the container's
unprivileged port floor, so HAProxy's own user binds it. It reads the SNI of each connection
and passes the connection through unopened to that server on the private network, where the
server terminates TLS with its own certificate; a connection naming no server's hostname is
closed. The router picks the target by device and reserves an address for it when the forward
is saved, so the edge's LAN interface takes its address by DHCP under a fixed MAC
(`edge_mac`), and `edge_ip` is the address the router reserved, which the nodes dial for every
server; the portal and the system console are on the sites Worker as soon as `deploy-ui.sh` has
uploaded them.

## After the first apply

1. **The GitHub App's webhook** → `https://api.kinotic.ai/api/github/webhook?key=<webhook key>`, the key
   derived from the App's webhook secret ([GitHub App](https://kinotic.ai/platform/configuration#github-app)).

2. **The nodes.** Each is Ubuntu 22.04 on its own machine with the kit from
   `deployment/vm-node` (its README: the two XFS `prjquota` partitions, then `setup-node.sh`,
   egress default-deny, `install-vm-manager.sh`, `verify-node.sh`). Its configuration is this
   root's output:

   ```bash
   # Every server by its certificate's name, at the edge on the LAN; dnsmasq reads /etc/hosts on start and reload only
   terraform output -json stacks | jq -r .production.hosts_entry | ssh kinotic@<node ip> 'sudo tee -a /etc/hosts >/dev/null && sudo systemctl reload dnsmasq'
   terraform output -json stacks | jq -r .production.vm_manager_env | ssh kinotic@<node ip> 'sudo tee /etc/kinotic/vm-manager.env >/dev/null'
   ```

   The migration runs with the `dev-server` profile, which seeds no identities, so
   `bootstrap-identities.sh` creates the first system user and a SYSTEM machine for each node,
   named as given. A node is its machine: the machine's id is the node's id and its name the
   node's name, which a rename under **Members → Machines** changes when the node's vm-manager next starts.
   Each machine's credentials go straight into its node's `vm-manager.secrets.env`, which starts
   its vm-manager; the system user's password goes to a temporary file whose path it prints.
   It refuses a cluster that already has that system user:

   ```bash
   ./bootstrap-identities.sh you@example.com kinotic@<node ip>=dev-node-1 kinotic@<worker ip>=dev-node-2
   ```

   That system user signs in to the console with its password and adds the Minds Ignited Entra
   registration under **Sign-in providers** (the Azure root's README lists its values), then
   connects it to their own account under **Profile**.

   Further operators and machines come from the system console's **Members** pages.

   The node appears `ONLINE` in the console with no health message. A first deployment lands
   on the first `ONLINE` node with room for it.

   A node can also be a VM on this host. Each entry in `workers` is one, by its hostname, and
   its `ip` is a free static address on the LAN:

   ```hcl
   workers = {
     dev-node-2 = { vm_id = 140, ip = "192.168.1.30/24", cores = 6, memory_mb = 12288 }
   }
   worker_ssh_keys = ["ssh-ed25519 AAAA... you@example.com"]
   vm_nodes        = ["kinotic@192.168.1.30"]   # so redeploy.sh keeps its vm-manager current
   ```

   The apply creates the VM from Ubuntu's cloud image with the host's CPU type, which gives the
   guest the `/dev/kvm` Cloud Hypervisor needs, and cloud-init creates the user `kinotic` with
   those keys and mounts two XFS disks with `prjquota`: `/var/lib/docker` (`docker_disk_gb`,
   100 by default) and `/var/lib/kinotic/workloads` (`workload_disk_gb`, 50). Then the kit, and
   the configuration above with the worker's node id:

   ```bash
   rsync -rlt ../../vm-node/ kinotic@<worker ip>:vm-node/
   ssh kinotic@<worker ip> 'cd vm-node && sudo ./setup-node.sh && sudo mkdir -p /etc/kinotic && sudo touch /etc/kinotic/egress-default-deny && sudo systemctl restart kinotic-node-firewall && sudo ./verify-node.sh && sudo ./install-vm-manager.sh'
   ```

3. **Snapshots.** The storage account key (`terraform output -raw snapshots_storage_account_key`
   in the Azure root) goes into each node's keystore, then the repository and a daily policy
   are registered once, from the host, which reaches the private network directly:

   ```bash
   # As the elasticsearch user, which owns the keystore and the tool refuses to change; pct exec
   # runs as root and starts in /root, and the image has no su or runuser
   for id in 101 102 103; do
     lxc-attach -n $id --uid 1000 --gid 0 -- bash -c 'cd /usr/share/elasticsearch && bin/elasticsearch-keystore add -x azure.client.default.account <<<"stkinoticdevsnapshots" && bin/elasticsearch-keystore add -x azure.client.default.key <<<"<key>"'
   done
   curl -X POST http://10.10.0.11:9200/_nodes/reload_secure_settings
   curl -X PUT http://10.10.0.11:9200/_snapshot/azure -H 'Content-Type: application/json' -d '{"type":"azure","settings":{"container":"elasticsearch-snapshots"}}'
   curl -X PUT http://10.10.0.11:9200/_slm/policy/daily -H 'Content-Type: application/json' -d '{"schedule":"0 30 2 * * ?","name":"<daily-{now/d}>","repository":"azure","config":{"indices":"*"},"retention":{"expire_after":"30d"}}'
   ```

   The keystore lives in each node's root filesystem, so this is repeated after a node's
   container is replaced.

## Monitoring

`monitoring.tf` runs Grafana (vmid 125) and its alerts, which the
[Development Server](https://kinotic.ai/platform/development-server#monitoring) page lists, and installs Alloy and
Proxmox's metric export on the host (`host/install-monitoring.sh`). It is off until `monitoring` is set.

1. In Teams, on the channel the alerts go to: **Workflows** → "Post to a channel when a webhook request is
   received", which gives the webhook's address.
2. Apply the `dev-server` Azure root, which creates the identity the alert email is sent as.
3. Store the secrets, and place them on the host before Grafana first starts:

   ```bash
   ./generate-monitoring-secrets.sh you@example.com        # prompts for the webhook's address
   ../dev-server-secret-file.sh get grafana.env | ssh root@<host> 'install -m 0600 /dev/stdin /etc/kinotic/secrets/grafana.env'
   ```

4. A host prepared earlier needs `kinotic-keepalive` as `host/prepare-host.sh` now writes it, for the alert on a
   container that stopped by itself.
5. Set `monitoring = { grafana_ip = "<a free address on the LAN>/24" }` in `local.auto.tfvars`, and apply.

Grafana is at `http://<grafana_ip>:3000`, as `admin` with the password in `grafana.env`. **Alerting → Contact
points → Test** sends a trial message to each address. The alerts and the dashboard are files, so a change made in
Grafana's pages does not last: edit `monitoring.tf` or `dashboards/server.json` and apply.

**Kinotic's look.** Grafana's own Teams type takes no logo, so the card is posted by a webhook contact point with
the payload in `grafana/teams-card.tmpl`. Teams names the sender and picks the exact red and green itself. For the
email, `grafana/start.sh` runs before Grafana at every start and rewrites the logo, colors and footer of the
installed version's own template, which Grafana calls internal and may change in any release. Both leave out the
raw values of the alert's queries, which the alert's summary puts in words. When a version's
template no longer holds something the script rewrites, the email is sent with Grafana's look and
`/var/log/kinotic/grafana.log` has a line starting `kinotic:` that names it.

**Upgrading Grafana.** A newer version changes the database, and an older one is not meant to read it, so copy it
with Grafana stopped before applying the new `grafana_version`:

```bash
ssh root@<host> 'rm -f /var/lib/kinotic/state/keepalive/125 && pct stop 125 && cp -a /var/lib/kinotic/data/grafana /var/lib/kinotic/data/grafana.before'
```

Then look for a `kinotic:` line in the log and send a test from **Contact points**. To go back, stop it the same way,
put the copy back in place of `data/grafana`, and apply the version before. The copy holds the webhook's address, so
delete it once the new version has proven itself.

**Upgrading Loki, Tempo or Mimir.** `loki_version`, `tempo_version` and `mimir_version` are shared by both stacks, so
target stage's containers first and check their logs, traces and metrics before production's. Applying a new version
deletes the old image from the host: for a quick way back, copy it from `/var/lib/vz/template/cache` and the store's
`data` directory, with the container stopped, first.

## Stage

Stage is a second stack beside production, on the same host and behind the same edge, which
follows develop so a change is tried before production's users get it. It has its own
Elasticsearch (one node, on `/es1/stage`), its own Loki, Tempo and Mimir, its own private network
(`kstage`, 10.10.1.0/24), its own Azure environment (the `dev-server` root's `stage` workspace) and
its own node, and it is sized small: about 6 GB in use for its containers, plus its node VM.

| | Production | Stage |
|---|---|---|
| Containers | as above, vmids 101 to 129 | `stage-` and the same names, vmids 201 to 223 |
| Hostnames | `api`, `system-api`, `portal`, `console` `.kinotic.ai`; `apps-api.kinotic.io` | `stage-api`, `stage-system-api`, `stage-portal`, `stage-console` `.kinotic.ai`; `apps-api.stage.kinotic.io` |
| Sites domain | `kinotic.io` | `stage.kinotic.io`, which serves no organization landing host |
| Secrets | `kinotic-servers.env`, `kinotic-server-*/` | `stage-kinotic-servers.env`, `stage-kinotic-server-*/` |
| License key server | yes | no |

### A release, and promoting it

`redeploy.sh stage` deploys develop's newest validated build. CI tags each build's images twice
on Docker Hub, with the moving `kinotic_version` and with `sha-<commit>`, and stage takes the
build's `sha-` tag. It also takes `kinotic-frontend` as this checkout has it, and the vm-manager
`vm_manager_version` resolves to on npm. Those three are stage's release, recorded in
`releases.auto.tfvars.json` (gitignored), which this root reads, so a new tag replaces exactly
the containers built from the old one.

A redeploy pulls and prepares the new images before it replaces the first container, because
terraform destroys a container before it pulls the image that replaces it. An image that cannot be
pulled or prepared stops the deploy with every container still running.

`redeploy.sh production` promotes stage's release: the same image tag, the portal and console
built from the same commit in a worktree of their own, and the same vm-manager on production's
nodes. It refuses a release whose UIs were built from uncommitted changes. Then the license key
server, which follows its own repository.

Each refuses a plan that would change the other stack; a change to `main.tf` is still a
`terraform apply` of its own.

### Setting it up

1. **The Azure side.** In `../azure/dev-server`, the `stage` workspace, then the `global` root's
   `apps_api_domains` and `management_api_domains`, which list stage's app server and management
   server for the shared Entra registration:

   ```bash
   cd ../azure/dev-server
   terraform workspace new stage
   TF_WORKSPACE=stage ../../with-dev-server-secrets.sh terraform apply
   cd ../global && terraform apply -target=azuread_application.kinotic_platform
   ```

2. **Its addresses.** Three free LAN addresses for its stores, and its node, in
   `stage.auto.tfvars`; the node is a VM in `workers` like any other:

   ```hcl
   # stage.auto.tfvars (gitignored)
   stage = {
     loki_ip  = "192.168.1.32/24"
     tempo_ip = "192.168.1.33/24"
     mimir_ip = "192.168.1.34/24"
     vm_nodes = ["kinotic@192.168.1.35"]
   }
   # local.auto.tfvars, in workers
   dev-node-3 = { vm_id = 141, ip = "192.168.1.35/24", cores = 2, memory_mb = 4096 }
   ```

3. **A GitHub App of its own**, whose webhook is `https://stage-api.kinotic.ai/api/github/webhook?key=<webhook key>`,
   installed on a test organization; a GitHub App has one webhook, so stage cannot share
   production's.

4. **Secrets and certificates.** `generate-secrets.sh stage` writes stage's files, which take the
   stage workspace's `secrets_env` and `turnstile_secret_key` and the stage GitHub App's id, slug,
   key and webhook secret; then `sync-secrets.sh stage`, and on the host, with `issue` as above:

   ```bash
   ./generate-secrets.sh stage
   (cd ../azure/dev-server && TF_WORKSPACE=stage terraform output -raw secrets_env) | ../dev-server-secret-file.sh put stage-kinotic-servers.env
   ../dev-server-secret-file.sh edit stage-kinotic-server-management/secrets.yml
   ../dev-server-secret-file.sh edit stage-kinotic-server-system/secrets.yml
   ./sync-secrets.sh stage
   # on the host
   issue stage-kinotic-server-management 221 stage-api.kinotic.ai
   issue stage-kinotic-server-system 222 stage-system-api.kinotic.ai
   issue stage-kinotic-server-app 223 apps-api.stage.kinotic.io '*.apps-api.stage.kinotic.io'
   ```

5. **The apply**, under the wrapper. It adds stage's network, containers and node, and gives the
   edge a third interface, on stage's network, and stage's routes, which restarts it for a few
   seconds. Then `redeploy.sh stage` deploys its first release.

6. **The node and the first system user**, as for production, from stage's outputs:

   ```bash
   terraform output -json stacks | jq -r .stage.hosts_entry | ssh kinotic@<node ip> 'sudo tee -a /etc/hosts >/dev/null && sudo systemctl reload dnsmasq'
   terraform output -json stacks | jq -r .stage.vm_manager_env | ssh kinotic@<node ip> 'sudo tee /etc/kinotic/vm-manager.env >/dev/null'
   STACK=stage ./bootstrap-identities.sh you@example.com kinotic@<node ip>=dev-node-3
   ```

   The system user then adds the Entra registration in stage's console, under **Sign-in
   providers**; its callback's id goes in the Azure root's `system_sign_in_provider_ids` under
   `stage`. Social sign-in at stage's apps needs stage's callback URLs on the Google and
   Microsoft clients, and their secrets in stage's key vault, `kv-kinotic-stage`.

## Day 2

- **A new build** goes to stage first, `../with-dev-server-secrets.sh ./redeploy.sh stage`, and
  to production once it has been tried there, `../with-dev-server-secrets.sh ./redeploy.sh production`
  (Stage, below). Each deploys only what changed, and `--dry-run` prints the decisions. A new
  Kinotic release replaces the stack's containers one at a time, in the order of the `rollout` in
  `terraform output stacks`: the migration, then each server followed by its second copy, each
  answering its health check before the next is replaced. The previous release's servers serve
  while the migration runs and until each is replaced, so a migration must work with them (the
  repository's `CLAUDE.md`, under migrations); one that cannot is deployed in a planned downtime
  window.
- **Second copies.** In production the management and app servers each run a second container,
  `kinotic-server-management-2` (vmid 128, `.28`) and `kinotic-server-app-2` (vmid 129, `.29`),
  from the same image, with the same secrets directory, certificate and environment; the system
  server runs one. The edge sends each connection to the copy holding the fewest and takes a copy
  out while it does not answer, so while one copy is replaced the other serves. Sessions are kept
  in the servers' Ignite cluster with a backup on another member, so they survive one container
  restarting at a time. It needs
  `az` signed in for the sites accounts and ssh to the host and the nodes; `vm_nodes` is a list of
  `user@host` in `local.auto.tfvars`, and stage's is in `stage`.
- **Logs.** Each container's stdout and stderr go to `/var/log/kinotic/<name>.log` on the
  host (16 MB, one rotation); the servers' logs are in Loki too, and the
  edge's log records each connection's client address and the server it went to.
- **A config or environment change** — `tempo.yml` in `deployment/docker-compose`, a value
  in `main.tf` — is a `terraform apply`, under `../with-dev-server-secrets.sh` like every apply
  here: the applier restarts only the containers whose manifest or files changed.
- **A newer image under the same tag** (a republished SNAPSHOT) is a replacement of the image
  and the containers built from it, which `redeploy.sh` does for the license key server; Kinotic's images move by tag instead. Every container's state is in host directories,
  so it comes back with its data. By hand, the image before the container:

  ```bash
  ../with-dev-server-secrets.sh terraform apply -replace='proxmox_oci_image.stack["kinotic-server-management"]' -target=terraform_data.relative_layer_paths
  ../with-dev-server-secrets.sh terraform apply -replace='proxmox_virtual_environment_container.fleet["kinotic-server-management"]'
  ```

  A container replaced this way keeps its vmid, so run the applier yourself afterwards:
  `ssh root@<host> python3 /var/lib/vz/snippets/kinotic-apply-container.py /var/lib/vz/snippets/kinotic-*.manifest.json`.
  To re-run the migration on the same image, `rm /var/lib/kinotic/state/120.ran` first (220 for stage's).
- **New secrets** are another `./sync-secrets.sh <stack>`, which re-applies that stack's servers.
- **Starting over** with an empty cluster, for a migration that edits `V1__init.sql`: remove the
  servers' and the Elasticsearch nodes' markers (`/var/lib/kinotic/state/keepalive/<vmid>`),
  stop them, empty `/es1/data`, `/es2/data` and `/es3/data`, and remove
  `/var/lib/kinotic/state/120.ran`. A `terraform apply -replace` of the servers' and the migration's
  images and containers, under the wrapper, then runs the migration against the empty cluster; then `bootstrap-identities.sh`
  (to keep the system user's password, read its `kinotic_identity_credential` `secretHash`
  before emptying the cluster and pass it as `ADMIN_SECRET_HASH`),
  and the snapshot repository and policy again, since they live in the cluster's state. Clear
  each node's old workloads first: stop `kinotic-vm-manager`, remove the containers labelled
  `ai.kinotic.managed-by=kinotic-vm-manager`, `/root/.kinotic/vm-state/cloud-hypervisor/*.json`
  and the contents of `/var/lib/kinotic/workloads`.
- **Stopping a container** for more than a minute: remove its marker first,
  `rm /var/lib/kinotic/state/keepalive/<vmid>`, or `kinotic-keepalive.timer` starts it
  again; the next apply or applier run puts the marker back.
- **The node kit** is idempotent: `ssh kinotic@<node ip> sudo /opt/kinotic/vm-node/verify-node.sh`
  after a reboot, `setup-node.sh` again to pick up a new Kata release.
- **`terraform destroy`** removes the containers, the images, and the private network. The
  host directories are not touched: a new apply mounts the same Elasticsearch data, the same
  store data, and the same secrets. The worker VMs go with it, their disks included; the nodes
  on machines of their own are not this root's and keep running.

## Moving from the single kinotic-server

A host built before the split runs one `kinotic-server` container, vmid 121, behind the
router's forward. The management server takes that vmid and the edge takes the forward:

1. **The router's forward.** In `local.auto.tfvars`, `server_ip` and `server_mac` become
   `edge_ip` and `edge_mac` with the same values. The router forwards 443 to that MAC, which is
   now the edge's, so the router needs no change.
2. **The secrets.** The master key stays, since every stored secret is named from it, and so
   does the JWT key set the CLI's tokens are signed with, which moves to the management server, where
   the CLI connects. The system and app servers get key sets of their own:

   ```bash
   cd dev-server-secrets     # the directory generate-secrets.sh wrote for kinotic-server
   mv kinotic-server.env kinotic-servers.env
   for server in kinotic-server-management kinotic-server-system kinotic-server-app; do
     mkdir -p $server/platform-secrets $server/certs
   done
   cp kinotic-server/secrets.yml kinotic-server-management/
   cp kinotic-server/secrets.yml kinotic-server-system/
   # The app server loads no GitHub module: its copy ends before the managementApi block
   awk '/^  managementApi:/ { exit } { print }' kinotic-server/secrets.yml > kinotic-server-app/secrets.yml
   mv kinotic-server/platform-secrets/jwt-signing-keys kinotic-server-management/platform-secrets/
   for server in kinotic-server-system kinotic-server-app; do
     printf '{"activeKeyId":"v1","keys":[{"id":"v1","key":"%s"}]}\n' "$(openssl rand -base64 32)" \
       > $server/platform-secrets/jwt-signing-keys
   done
   rm -r kinotic-server
   cd .. && ./sync-secrets.sh ./dev-server-secrets <host>
   ssh root@<host> rm -r /etc/kinotic/secrets/kinotic-server /etc/kinotic/secrets/kinotic-server.env
   ```
3. **The certificates.** On the host, `/opt/certbot/bin/certbot delete --cert-name api.kinotic.ai`,
   whose deploy hook installs into the old directory, then the three `issue` lines above.
4. **The Azure root** first, for the new names' records (its README), then `terraform apply`
   here. The apply replaces container 121 with the management server and creates the system server,
   the app server, and the edge; the nodes take the new `hosts_entry` and `vm_manager_env`,
   whose server is now the system server's name.
