import type { Watched } from '@/api/model/reconcile/Watched'
import { WatchedState } from '@/api/model/reconcile/WatchedState'
import { WorkloadStatus } from '@/api/model/workload/WorkloadStatus'
import type { WorkloadFailure } from '@/api/model/workload/WorkloadFailure'
import type { WorkloadProcess } from '@/api/model/workload/WorkloadProcess'
import type { VolumeMount } from '@/api/model/workload/VolumeMount'
import type { PortMapping } from '@/api/model/workload/PortMapping'
import { NetworkPolicy } from '@/api/model/workload/NetworkPolicy'
import { LogPolicy } from '@/api/model/workload/LogPolicy'

/**
 * Represents a workload to be managed by the VM manager.
 * A workload defines the configuration for a micro VM instance.
 */
export class Workload implements Watched {

    /**
     * Unique identifier for this workload.
     */
    public id: string | null = null

    /**
     * Human-readable name for the workload.
     */
    public name: string

    /**
     * Optional description of the workload.
     */
    public description?: string

    /**
     * The id of the node this workload is deployed to, assigned by the orchestrator
     * during deployment, or set by the caller before deploying to pin the workload to a
     * specific node. Null until the workload has been placed.
     */
    public nodeId: string | null = null

    /**
     * The Organization this workload runs on behalf of, and which may view its logs.
     * Null for system workloads.
     */
    public organizationId: string | null = null

    /**
     * The Application this workload runs on behalf of, or null if none.
     * When set, organizationId must also be set.
     */
    public applicationId: string | null = null

    /**
     * The image or rootfs to use for the VM.
     */
    public image: string

    /**
     * CPU allotted to the VM, in cores; a fraction is a share of one core, enforced as a CPU
     * quota on the VM.
     */
    public cpus: number = 1

    /**
     * Memory allocated to the VM in megabytes.
     */
    public memoryMb: number = 512

    /**
     * Disk size allocated to the VM in megabytes.
     */
    public diskSizeMb: number = 1024

    /**
     * The network access granted to this workload's VM.
     */
    public network: NetworkPolicy = new NetworkPolicy()

    /**
     * How much of this workload's log output the node keeps.
     */
    public logPolicy: LogPolicy = new LogPolicy()

    /**
     * When true the node gives the VM an OTLP endpoint of its own, named in the guest
     * environment through the standard OTEL_EXPORTER_OTLP_* variables, and ships the traces
     * and metrics the workload exports there to the organization's tenant. Only a workload
     * whose runtime exports over OTLP from that environment produces any. A workload with
     * network.mode DISABLED has no way to reach the endpoint and is refused.
     */
    public telemetry: boolean = false

    /**
     * When true the workload runs until it is stopped: its VM survives restarts of the vm-manager
     * process, and whenever the VM ends its node starts it again, after a wait that grows with each
     * failure in a row, and the workload ends only when it is stopped, its node is lost, or its node no
     * longer holds its secrets. When false the workload runs once in the foreground: it ends with its
     * VM, STOPPED or FAILED with the exit code set, and a deploy of it completes only then.
     */
    public detached: boolean = true

    /**
     * Current status of the workload.
     */
    public status: WorkloadStatus = WorkloadStatus.PENDING

    /**
     * The exit status of the workload's process once it has exited, null while it runs and for a
     * run that ended without its process exiting. A workload killed by a signal reports 128 plus
     * the signal number, so 137 is a SIGKILL — which is what a workload that exceeded its memory
     * limit receives, with no chance to shut down first.
     */
    public exitCode: number | null = null

    /**
     * How the run failed, as its node or the server recorded it, or null for a run that has not failed.
     */
    public failure: WorkloadFailure | null = null

    /**
     * What the process in the VM is doing, or null for a run whose guest has reported nothing of it.
     */
    public process: WorkloadProcess | null = null

    /**
     * When {@link process} last changed, or null while there is none.
     */
    public processUpdated: string | null = null

    /**
     * How many times the node has started the VM again after it ended; zero for the first run.
     */
    public restartCount: number = 0

    /**
     * When the node starts the VM again, while the workload is RESTARTING; null otherwise.
     */
    public restartAt: string | null = null

    /**
     * Why the workload's run failed, as the workload reported it before it exited, or null when
     * it reported none.
     */
    public failureReason: string | null = null

    /**
     * What the platform keeps on this workload beside the node's own report: what it inferred, such
     * as the node falling silent while the run was live, and the deployment the workload belongs to.
     */
    public state: WatchedState = new WatchedState()

    /**
     * Optional environment variables to pass to the VM. Persisted verbatim on the workload
     * record — put values that must not be readable there in secrets instead.
     */
    public environment: Record<string, string> = {}

    /**
     * Optional secret values the guest is given, by name, at every start of its VM. A deploy hands
     * the values to the workload's node, which keeps them in memory for as long as the workload is
     * assigned to it; the persisted workload record holds a masked value for every entry, so reading
     * a workload back returns the names and never the values.
     *
     * The guest of a Cloud Hypervisor node reads them from the file its KINOTIC_SECRETS_FILE variable
     * names, a JSON object of name to value held in memory; the guest of a Boxlite node is passed
     * them as environment variables, which override environment on a duplicate name.
     */
    public secrets: Record<string, string> = {}

    /**
     * Port mappings that expose guest ports on the host.
     */
    public portMappings: PortMapping[] = []

    /**
     * Volume mounts that expose host directories inside the guest VM.
     */
    public volumeMounts: VolumeMount[] = []

    /**
     * Overrides the image entrypoint. Empty keeps the image default.
     */
    public entrypoint: string[] = []

    /**
     * Overrides the image command (CMD). Empty keeps the image default, unless
     * entrypoint is declared — then the image CMD is dropped so the entrypoint
     * runs exactly as given.
     */
    public cmd: string[] = []

    /**
     * The date and time the workload was created.
     */
    public created: string | null = null

    /**
     * The date and time the workload's run reached its current status.
     */
    public updated: string | null = null

    constructor(name: string, image: string) {
        this.name = name
        this.image = image
    }
}
