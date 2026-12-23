import type { Watched } from '@/api/model/reconcile/Watched'
import { WatchedState } from '@/api/model/reconcile/WatchedState'
import { WorkloadStatus } from '@/api/model/workload/WorkloadStatus'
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
     * When true the VM runs detached from the vm-manager process and survives its restarts,
     * and the call that starts its run completes as soon as it is running.
     * When false the workload runs in the foreground: it ends when the vm-manager exits,
     * and calls that start its run complete only once the run has ended — STOPPED or
     * FAILED, with the exit code set.
     */
    public detached: boolean = true

    /**
     * Current status of the workload.
     */
    public status: WorkloadStatus = WorkloadStatus.PENDING

    /**
     * The exit status of the workload's process once it has stopped, null while it has not.
     * A workload killed by a signal reports 128 plus the signal number, so 137 is a SIGKILL —
     * which is what a workload that exceeded its memory limit receives, with no chance to
     * shut down first. FAILED alone does not distinguish that from code that threw.
     */
    public exitCode: number | null = null

    /**
     * Why the workload's run failed: what the workload reported before it exited, or why its node
     * could not start it. Null when neither is known.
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
     * Optional secret environment variables to pass to the VM, delivered to the guest
     * exactly like environment and overriding it on a duplicate key. The persisted workload
     * record holds a masked value for every entry — reading a workload back returns the keys
     * but never the values, which only the node receives.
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
     * The date and time the workload was last updated.
     */
    public updated: string | null = null

    constructor(name: string, image: string) {
        this.name = name
        this.image = image
    }
}
