#!/usr/bin/env bash
# Installs what sends the host's metrics to Mimir, and brings an installed one up to date: Alloy, with the
# config file terraform uploaded, and Proxmox's own export of each container's and VM's metrics.
# monitoring.tf runs it on the host after its files change.
#
#   install-monitoring.sh <alloy config> <Mimir address> <Mimir port> <tenant>
set -euo pipefail

ALLOY_VERSION=1.22.1
ALLOY_SHA256=f4425bb3e5b8b90e572d53dc1c2c7c7695e2158588b3fff27021f08e10115977
config="$1" mimir_address="$2" mimir_port="$3" tenant="$4"

# kinotic-keepalive writes the restarts it makes here, and Alloy reads them
install -d -m 0755 /var/lib/kinotic/state/metrics

if [ "$(dpkg-query -W -f '${Version}' alloy 2>/dev/null)" != "$ALLOY_VERSION-1" ]; then
  package=$(mktemp --suffix=.deb)
  trap 'rm -f "$package"' EXIT
  curl -fsSL -o "$package" "https://github.com/grafana/alloy/releases/download/v$ALLOY_VERSION/alloy-$ALLOY_VERSION-1.amd64.deb"
  echo "$ALLOY_SHA256  $package" | sha256sum -c --quiet
  # keeps the config file below across an upgrade
  DEBIAN_FRONTEND=noninteractive dpkg --force-confold -i "$package" >/dev/null
fi
install -m 0644 "$config" /etc/alloy/config.alloy
# Alloy reports its usage to Grafana Labs unless told not to
sed -i 's/^CUSTOM_ARGS=.*/CUSTOM_ARGS="--disable-reporting"/' /etc/default/alloy
grep -qx 'CUSTOM_ARGS="--disable-reporting"' /etc/default/alloy
systemctl enable alloy >/dev/null 2>&1
systemctl restart alloy

metric_server=(--server "$mimir_address" --port "$mimir_port" --otel-protocol http --otel-path /otlp/v1/metrics
  --otel-headers "$(printf '{"X-Scope-OrgID":"%s"}' "$tenant" | base64 -w0)")
if pvesh get /cluster/metrics/server/mimir >/dev/null 2>&1; then
  pvesh set /cluster/metrics/server/mimir "${metric_server[@]}"
else
  pvesh create /cluster/metrics/server/mimir --type opentelemetry "${metric_server[@]}"
fi

sleep 5
systemctl is-active --quiet alloy || { journalctl -u alloy -n 20 --no-pager >&2; exit 1; }
echo "monitoring: Alloy $ALLOY_VERSION runs, and Proxmox exports to $mimir_address:$mimir_port"
