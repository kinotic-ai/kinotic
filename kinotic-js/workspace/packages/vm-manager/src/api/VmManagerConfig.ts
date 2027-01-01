import os from 'node:os'
import path from 'node:path'
import { VmProviderType } from '@kinotic-ai/system-api'

/**
 * Resolves KINOTIC_VM_PROVIDER, defaulting to the provider that runs anywhere a developer
 * works. An unrecognised name throws rather than falling back, so a node configured for a
 * provider it cannot spell never silently registers running something else.
 */
function parseProviderType(value: string | undefined): VmProviderType {
    let ret: VmProviderType
    if (!value) {
        ret = VmProviderType.BOXLITE
    } else if ((Object.values(VmProviderType) as string[]).includes(value)) {
        ret = value as VmProviderType
    } else {
        throw new Error(`KINOTIC_VM_PROVIDER must be one of `
                        + `${Object.values(VmProviderType).join(', ')} but was '${value}'`)
    }
    return ret
}

/**
 * Typed view of the vm-manager's process configuration. Every environment variable the
 * vm-manager reads is resolved here, so all env var usage is traceable from this class.
 * Server and credential settings are not among them: Kinotic.connect() resolves those
 * itself from the standard KINOTIC_SERVER_ and KINOTIC_CLIENT_ (or KINOTIC_TOKEN) variables.
 */
export class VmManagerConfig {

    /** KINOTIC_VM_PROVIDER — the provider every workload on this node runs on. */
    readonly providerType: VmProviderType = parseProviderType(process.env.KINOTIC_VM_PROVIDER)

    /** KINOTIC_HEARTBEAT_INTERVAL_MS — period of the node heartbeat sent to the orchestrator. */
    readonly heartbeatIntervalMs: number = Number(process.env.KINOTIC_HEARTBEAT_INTERVAL_MS ?? '30000')

    /**
     * KINOTIC_WORKLOAD_DNS — resolver given to each workload and permitted on port 53. A
     * property of the node's network rather than of any workload, which is why it is not
     * carried on NetworkPolicy: a workload cannot know what resolver its node was given. On a
     * node provisioned for CLOUD_HYPERVISOR it is the bridge address the node's dnsmasq
     * listens on, whose answers are what a hostname in an allowlist is enforced against.
     */
    readonly workloadDns: string | undefined = process.env.KINOTIC_WORKLOAD_DNS

    /** KINOTIC_LOKI_URL — Loki HTTP API workload logs are shipped to; unset disables log shipping. */
    readonly lokiUrl: string | undefined = process.env.KINOTIC_LOKI_URL

    /**
     * KINOTIC_TEMPO_URL — base URL of the OTLP/HTTP endpoint workload traces are shipped to,
     * Tempo's own or a collector in front of it; unset disables trace shipping.
     */
    readonly tempoUrl: string | undefined = process.env.KINOTIC_TEMPO_URL

    /**
     * KINOTIC_MIMIR_URL — base URL of the OTLP/HTTP endpoint workload metrics are shipped to,
     * Mimir's own ({@code http://mimir:9009/otlp}) or a collector in front of it; unset
     * disables metric shipping.
     */
    readonly mimirUrl: string | undefined = process.env.KINOTIC_MIMIR_URL

    /**
     * KINOTIC_WORKLOAD_DATA_DIR — base directory every workload volume mount on this node
     * must live under. Mounts are bound with the vm-manager's authority, so this boundary is
     * what keeps a workload spec from mounting an arbitrary host directory. Reported to the
     * server at registration so deployment flows compose host paths under it. A node wanting
     * workload checkouts on a data volume, or on the filesystem whose quotas enforce a
     * mount's sizeLimitMb, sets this to a path there.
     */
    readonly workloadDataDir: string = process.env.KINOTIC_WORKLOAD_DATA_DIR
                                       ?? path.join(os.homedir(), '.kinotic', 'workloads')

    /** KINOTIC_VM_LOGS_DIR — base directory holding each workload's log dir mounted into its guest. */
    readonly vmLogsDir: string = process.env.KINOTIC_VM_LOGS_DIR ?? path.join(os.homedir(), '.kinotic', 'vm-logs')

    /** BOXLITE_HOME — boxlite's store for box records and guest rootfs disks. */
    readonly boxliteHome: string = process.env.BOXLITE_HOME ?? path.join(os.homedir(), '.boxlite')

    /**
     * KINOTIC_STOP_WORKLOADS_ON_SHUTDOWN — when "true", the node stops and destroys every workload it runs as it shuts
     * down, as a node `kinotic local` starts does; otherwise its workloads keep running and the next vm-manager
     * process reattaches to them.
     */
    readonly stopWorkloadsOnShutdown: boolean = process.env.KINOTIC_STOP_WORKLOADS_ON_SHUTDOWN === 'true'

    /** Workload state persisted for recovery across vm-manager restarts. Fixed location, not per-environment. */
    readonly vmStateDir: string = path.join(os.homedir(), '.kinotic', 'vm-state')

    /**
     * Where a Cloud Hypervisor node keeps the secrets of the workloads assigned to it, and the copy
     * each VM is given: under /run, which lives in memory. Fixed location, not per-environment.
     */
    readonly workloadSecretsDir: string = '/run/kinotic/workload-secrets'

    /** Alloy's generated config, WAL, and downloaded binaries. Fixed location, not per-environment. */
    readonly alloyDataDir: string = path.join(os.homedir(), '.kinotic', 'alloy')
}
