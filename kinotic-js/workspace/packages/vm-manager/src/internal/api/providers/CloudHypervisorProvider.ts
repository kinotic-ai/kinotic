import Docker from 'dockerode'
import type { ContainerCreateOptions, ContainerInspectInfo, NetworkInspectInfo } from 'dockerode'
import { chmodSync, mkdirSync, readdirSync, readFileSync, rmSync, statfsSync, writeFileSync } from 'node:fs'
import { join, resolve } from 'node:path'
import type { IVmProvider } from '@/internal/api/providers/IVmProvider'
import { ProcessReportWatcher } from '@/internal/api/ProcessReportWatcher'
import { Util } from '@/internal/api/Util'
import { MountQuotaManager } from '@/internal/api/storage/MountQuotaManager'
import { VolumeMountManager } from '@/internal/api/storage/VolumeMountManager'
import { EgressPolicyManager } from '@/internal/api/EgressPolicyManager'
import type { TelemetryTarget } from '@/internal/api/model/TelemetryTarget'
import type { OtlpEndpoint } from '@/internal/api/model/OtlpEndpoint'
import { AlloyManager } from '@/internal/api/telemetry/AlloyManager'
import { LogFormat } from '@/internal/api/model/LogFormat'
import { VmProviderType } from '@kinotic-ai/system-api'
import { Workload, WorkloadFailureType, WorkloadStatus, NetworkMode, PortProtocol } from '@kinotic-ai/management-api'
import { ImagePullError } from '@/internal/api/ImagePullError'

/**
 * The Docker runtime that boots each container as a Cloud Hypervisor micro VM. Registered in
 * the node's daemon.json by the provisioning that makes a node a CLOUD_HYPERVISOR node, so it
 * is the same name on every such node rather than a per-environment setting.
 */
export const KATA_CLH_RUNTIME = 'kata-clh'

/** Carries the workload id on its container, which is how {@link CloudHypervisorProvider#recover} finds it. */
const WORKLOAD_LABEL = 'ai.kinotic.workload'

/** Distinguishes this node's workload containers from anything else running on the daemon. */
const MANAGED_BY_LABEL = 'ai.kinotic.managed-by'
const MANAGED_BY = 'kinotic-vm-manager'

/** Where a detached workload's guest reports what its process is doing, on a mount of its own. */
const GUEST_REPORT_DIR = '/run/kinotic'
const REPORT_FILE = 'process.json'

/** Where a workload's guest finds its secrets, on a mount of its own that lives in the node's memory. */
const GUEST_SECRETS_DIR = '/run/kinotic-secrets'
const SECRETS_FILE = 'secrets.json'

// The smallest cap a mount can carry; a report is a few hundred bytes
const REPORT_DIR_LIMIT_MB = 1

// Grace period before the guest is killed, matching the boxlite provider's stop behaviour
const STOP_TIMEOUT_SECONDS = 10

/**
 * A container of this provider's, running or not: kept from start until destroy, so the log
 * file of a run that has ended stays shippable.
 */
export interface ActiveContainer {
    /** Docker's id for the container, which is also the micro VM's identity on the node. */
    containerId: string
    /** Host path of the json-file the daemon captures the workload's stdout and stderr to. */
    logPath: string
}

/**
 * VM provider that runs each workload as a Cloud Hypervisor micro VM, driving the Docker
 * Engine API with the Kata runtime. Workload state is persisted under the given state
 * directory so a restarted vm-manager can {@link recover} the VMs of a previous process.
 *
 * Requires a node provisioned for it: the {@link KATA_CLH_RUNTIME} runtime registered with
 * the daemon, and a data root on XFS with project quotas so a workload's rootfs and its
 * writable mounts can both be capped.
 */
export class CloudHypervisorProvider implements IVmProvider {

    readonly type: VmProviderType = VmProviderType.CLOUD_HYPERVISOR

    private readonly workloads: Map<string, Workload> = new Map()
    // Workloads whose start() has not returned: STARTING here means the boot is in progress,
    // where a STARTING record recover() loads means a boot a crash cut short
    private readonly starting: Set<string> = new Set()
    private readonly containers: Map<string, ActiveContainer> = new Map()
    // Settles once a running container's exit has been recorded; what awaitExit waits on
    private readonly exitWatches: Map<string, Promise<void>> = new Map()
    private readonly stateDir: string
    private readonly docker: Docker
    private readonly workloadDataDir: string
    // Base of the directories, one per workload, that hold the copy of its secrets a guest is given
    private readonly guestSecretsDir: string
    private readonly quotas = new MountQuotaManager()
    private readonly mounts: VolumeMountManager
    private readonly processReports = new ProcessReportWatcher(workload => this.persist(workload))
    private readonly egress: EgressPolicyManager
    private readonly resolver: string | null
    private readonly onStatusChanged: ((workload: Workload) => void) | null
    // Null on a node that ships nothing, where a workload's election issues nothing
    private readonly alloyManager: AlloyManager | null
    // The host's address on the workload bridge, read from the daemon on first use
    private bridgeGateway: string | null = null

    constructor(stateDir: string,
                docker: Docker,
                workloadDataDir: string,
                guestSecretsDir: string,
                egress: EgressPolicyManager = new EgressPolicyManager(),
                resolver: string | null = null,
                onStatusChanged: ((workload: Workload) => void) | null = null,
                alloyManager: AlloyManager | null = null) {
        this.stateDir = stateDir
        this.docker = docker
        this.workloadDataDir = resolve(workloadDataDir)
        this.guestSecretsDir = guestSecretsDir
        this.egress = egress
        this.resolver = resolver
        this.onStatusChanged = onStatusChanged
        this.alloyManager = alloyManager
        mkdirSync(stateDir, { recursive: true })
        mkdirSync(this.workloadDataDir, { recursive: true })
        this.mounts = new VolumeMountManager(this.workloadDataDir, this.quotas)
    }

    /**
     * Builds the Docker create options for a workload. Entrypoint and cmd follow Kubernetes
     * semantics: a declared entrypoint runs exactly as given, suppressing the image CMD unless
     * the workload declares its own. The environment is the guest's finished one, but for where a
     * detached workload reports what its process is doing and where the guest finds its secrets.
     *
     * @param secretsDir the host directory holding the guest's copy of its secrets, or null for a
     *        workload that has none
     */
    private buildCreateOptions(workload: Workload, networkMode: NetworkMode, environment: Record<string, string>,
                               secretsDir: string | null): ContainerCreateOptions {
        const logPolicy = workload.logPolicy ?? { maxSizeMb: 10, maxFiles: 3 }

        const exposedPorts: Record<string, Record<string, never>> = {}
        const portBindings: Record<string, Array<{ HostIp?: string, HostPort?: string }>> = {}
        for (const { hostPort, guestPort, protocol, hostIp } of workload.portMappings) {
            const port = `${guestPort}/${(protocol ?? PortProtocol.TCP).toLowerCase()}`
            exposedPorts[port] = {}
            portBindings[port] = [{
                ...(hostIp !== undefined ? { HostIp: hostIp } : {}),
                ...(hostPort !== undefined ? { HostPort: String(hostPort) } : {}),
            }]
        }

        return {
            name: workload.id!,
            Image: workload.image,
            Labels: { [WORKLOAD_LABEL]: workload.id!, [MANAGED_BY_LABEL]: MANAGED_BY },
            Env: Object.entries({
                ...environment,
                ...(this.reports(workload) ? { KINOTIC_STATUS_FILE: `${GUEST_REPORT_DIR}/${REPORT_FILE}` } : {}),
                ...(secretsDir !== null ? { KINOTIC_SECRETS_FILE: `${GUEST_SECRETS_DIR}/${SECRETS_FILE}` } : {}),
            }).map(([key, value]) => `${key}=${value}`),
            ...(workload.entrypoint.length > 0
                ? { Entrypoint: workload.entrypoint, Cmd: workload.cmd }
                : workload.cmd.length > 0 ? { Cmd: workload.cmd } : {}),
            ExposedPorts: exposedPorts,
            HostConfig: {
                Runtime: KATA_CLH_RUNTIME,
                Memory: workload.memoryMb * 1024 * 1024,
                // A fraction of a core is a CPU quota on the container's cgroup, which Kata
                // sizes the guest's vCPUs from
                NanoCpus: Math.round(workload.cpus * 1_000_000_000),
                // Needs overlay2 on an XFS filesystem mounted with pquota, which the node's
                // provisioning supplies; without it the daemon refuses the container outright
                ...(workload.diskSizeMb > 0 ? { StorageOpt: { size: `${workload.diskSizeMb}m` } } : {}),
                Binds: [
                    ...this.withReportMount(workload).volumeMounts.map(({ hostPath, guestPath, readOnly }) =>
                        `${hostPath}:${guestPath}:${readOnly ? 'ro' : 'rw'}`),
                    // writable, so the guest can delete the copy once it has read it
                    ...(secretsDir !== null ? [`${secretsDir}:${GUEST_SECRETS_DIR}:rw`] : []),
                ],
                LogConfig: {
                    Type: 'json-file',
                    Config: {
                        'max-size': `${logPolicy.maxSizeMb}m`,
                        // Docker counts the current file among its max-file, the policy counts
                        // only the rotated ones kept beside it
                        'max-file': String(logPolicy.maxFiles + 1),
                    },
                },
                NetworkMode: networkMode === NetworkMode.DISABLED ? 'none' : 'bridge',
                // Pinned so the resolver the egress rules permit is the one the guest is given,
                // rather than whatever the daemon happened to inject — and, on a node whose
                // resolver feeds the egress ipsets, the one whose answers a hostname in the
                // policy is enforced against
                ...(this.resolver !== null ? { Dns: [this.resolver] } : {}),
                PortBindings: portBindings,
                // The vm-manager owns restarts, so the daemon must not resurrect a workload
                // behind its back and leave the server's record stale
                RestartPolicy: { Name: 'no' },
            },
        }
    }

    async checkNodeHealth(): Promise<string[]> {
        const problems: string[] = []
        let dataRoot: string | null = null
        try {
            dataRoot = (await this.docker.info()).DockerRootDir
        } catch (error) {
            problems.push(`the container runtime is not answering: ${(error as Error).message}`)
        }
        if (dataRoot !== null && !this.quotas.supports(dataRoot)) {
            problems.push(`${dataRoot} is not on a filesystem with project quotas, `
                          + 'so a workload can write past the disk size it was given')
        }
        if (!this.egress.blocksCloudMetadata()) {
            problems.push('the node firewall does not block the cloud metadata endpoint, '
                          + "so a workload can read this host's credentials")
        }
        if (!this.mounts.enforcesQuotas()) {
            problems.push(`${this.workloadDataDir} is not on a filesystem with project quotas, `
                          + 'so a workload can write past the size limit of a writable mount')
        }
        if (!this.egress.restoreResolver()) {
            problems.push(`dnsmasq is not listening on ${this.resolver} and could not be started again, `
                          + 'so no workload allowed a hostname can start')
        }
        return problems
    }

    async totalDiskMb(): Promise<number> {
        // Every container's rootfs comes out of the daemon's data root, wherever the node
        // put it — commonly a filesystem of its own, sized differently from the host's
        const stats = statfsSync((await this.docker.info()).DockerRootDir)
        return Math.floor((stats.blocks * stats.bsize) / (1024 * 1024))
    }

    async recover(): Promise<void> {
        const hostRebooted = Util.hostRebootedSince(this.stateDir)
        for (const file of readdirSync(this.stateDir)) {
            if (!file.endsWith('.json')) {
                continue
            }
            let workload: Workload
            try {
                workload = JSON.parse(readFileSync(join(this.stateDir, file), 'utf-8'))
            } catch (error) {
                console.error(`Skipping unreadable workload state file ${file}:`, error)
                continue
            }
            this.workloads.set(workload.id!, workload)
            await this.recoverContainer(workload, hostRebooted)
        }
        // recorded only once every workload was recovered, so a recovery cut short is done again
        // as after a reboot
        Util.recordHostBoot(this.stateDir)
        this.egress.reconcile(new Set(this.containers.keys()))
        this.alloyManager?.reconcileEndpoints(new Set(this.workloads.keys()))
    }

    async start(workload: Workload, secrets: Record<string, string>): Promise<Workload> {
        const id = workload.id ?? crypto.randomUUID()
        workload.id = id
        workload.status = WorkloadStatus.STARTING
        workload.created = new Date().toISOString()
        workload.updated = new Date().toISOString()
        workload.exitCode = null
        workload.failure = null
        workload.process = null

        this.workloads.set(id, workload)
        // STARTING is persisted first so a crash mid-boot is visible to recover()
        this.persist(workload)

        this.starting.add(id)
        try {
            // A report left by a previous run of this workload is not this run's
            rmSync(this.reportDir(id), { recursive: true, force: true })
            this.mounts.prepare(this.withReportMount(workload))
            // A node provisioned for this provider carries project quotas, so a cap it cannot
            // enforce is a node fault rather than a limit of what it can do
            this.mounts.requireEnforceableQuotas(workload)
            this.mounts.applyQuotas(this.withReportMount(workload))
            try {
                await this.ensureImage(workload.image)
            } catch (error) {
                throw new ImagePullError(error)
            }
            // A container left by a previous run of this workload would collide on the name
            await this.removeContainer(id)

            const otlp = await this.issueEndpoint(workload)
            this.requireEnforcement(workload, otlp !== null)
            this.prepareEgressPolicy(workload)
            // The receiver is bound to the gateway, which is also where the guest reaches it
            const container = await this.docker.createContainer(
                this.buildCreateOptions(workload,
                                        this.networkModeOf(workload, otlp !== null),
                                        AlloyManager.guestEnvironment(workload, {}, otlp?.listenAddress ?? '', otlp),
                                        this.writeGuestSecrets(id, secrets)))
            await container.start()

            const info = await container.inspect()
            this.applyEgressPolicy(workload, info)
            this.containers.set(id, { containerId: info.Id, logPath: info.LogPath })

            workload.status = WorkloadStatus.RUNNING
            this.exitWatches.set(id, this.watchExit(workload))
            this.watchReport(workload)
        } catch (error) {
            workload.status = WorkloadStatus.FAILED
            workload.failure = Util.startFailure(error)
            this.containers.delete(id)
            rmSync(this.guestSecretsDirOf(id), { recursive: true, force: true })
            // a step after container.start() can fail with the guest already up; when this removal
            // fails too, stop() stops the guest that is left
            await this.removeContainer(id).catch(removeError =>
                console.error(`Failed to remove the container of workload ${id} after its start failed:`, removeError))
            throw error
        } finally {
            this.starting.delete(id)
            workload.updated = new Date().toISOString()
            this.persist(workload)
        }

        return workload
    }

    async awaitExit(workloadId: string): Promise<Workload> {
        const workload = this.requireWorkload(workloadId)
        await (this.exitWatches.get(workloadId) ?? this.watchExit(workload))
        return workload
    }

    async stop(workloadId: string): Promise<void> {
        const workload = this.requireWorkload(workloadId)
        // a run that has ended keeps its outcome, so stopping it again succeeds and changes nothing
        if (workload.status === WorkloadStatus.STOPPED) {
            return
        }
        if (workload.status === WorkloadStatus.FAILED) {
            await this.stopLeftoverGuest(workloadId)
            return
        }

        workload.status = WorkloadStatus.STOPPING
        workload.updated = new Date().toISOString()
        this.persist(workload)

        const container = this.docker.getContainer(workloadId)
        try {
            await container.stop({ t: STOP_TIMEOUT_SECONDS })
        } catch (error) {
            // docker answers 304 for a container whose guest exited before the stop reached it
            if ((error as { statusCode?: number }).statusCode !== 304) {
                throw error
            }
        }
        workload.exitCode = (await container.inspect()).State.ExitCode
        this.egress.release(workloadId)

        workload.status = WorkloadStatus.STOPPED
        workload.updated = new Date().toISOString()
        this.persist(workload)
    }

    async destroy(workloadId: string): Promise<void> {
        const workload = this.workloads.get(workloadId)
        if (!workload) {
            return
        }

        await this.removeContainer(workloadId)
        this.processReports.unwatch(workloadId)
        this.mounts.releaseQuotas(this.withReportMount(workload))
        rmSync(this.reportDir(workloadId), { recursive: true, force: true })
        rmSync(this.guestSecretsDirOf(workloadId), { recursive: true, force: true })
        this.egress.release(workloadId)
        this.alloyManager?.releaseEndpoint(workloadId)

        this.containers.delete(workloadId)
        this.exitWatches.delete(workloadId)
        rmSync(this.stateFile(workloadId), { force: true })
        this.workloads.delete(workloadId)
    }

    async getWorkload(workloadId: string): Promise<Workload> {
        const workload = this.requireWorkload(workloadId)
        await this.syncStatus(workload)
        return workload
    }

    async listWorkloads(): Promise<Workload[]> {
        const workloads = Array.from(this.workloads.values())
        for (const workload of workloads) {
            await this.syncStatus(workload)
        }
        return workloads
    }

    async listTelemetryTargets(): Promise<TelemetryTarget[]> {
        return Array.from(this.containers.entries()).map(([workloadId, container]) => {
            const workload = this.workloads.get(workloadId)!
            return {
                workloadId,
                vmId: container.containerId,
                logPath: container.logPath,
                format: LogFormat.DOCKER_JSON,
                otlp: this.alloyManager?.endpointOf(workloadId) ?? null,
                organizationId: workload.organizationId,
                applicationId: workload.applicationId,
            }
        })
    }

    // Reconciles a persisted workload with the actual container state, reattaching when it is
    // still running
    private async recoverContainer(workload: Workload, hostRebooted: boolean): Promise<void> {
        const id = workload.id!
        let info: Docker.ContainerInspectInfo | null = null
        try {
            info = await this.docker.getContainer(id).inspect()
            this.containers.set(id, { containerId: info.Id, logPath: info.LogPath })
        } catch {
            // Removed or never created — nothing on the node to attach to
        }
        if (workload.status !== WorkloadStatus.STARTING &&
            workload.status !== WorkloadStatus.RUNNING &&
            workload.status !== WorkloadStatus.STOPPING) {
            return
        }
        try {
            if (info === null) {
                throw new Error('container not found')
            }
            if (info.State.Running) {
                workload.status = WorkloadStatus.RUNNING
                this.exitWatches.set(id, this.watchExit(workload))
                this.watchReport(workload)
                console.log(`Reattached to running workload ${id} (container ${info.Id.slice(0, 12)})`)
            } else if (hostRebooted && workload.status !== WorkloadStatus.STOPPING) {
                // the guest ended with the host, not on its own, so the code docker gives it is not the guest's
                workload.status = WorkloadStatus.FAILED
                workload.exitCode = null
                workload.failure = { type: WorkloadFailureType.NODE_LOST, message: 'The host restarted' }
            } else {
                workload.status = this.exitedStatus(workload, info)
                workload.exitCode = info.State.ExitCode
                workload.failure = Util.exitFailure(workload.status)
            }
        } catch (error) {
            console.error(`Failed to reattach workload ${id}:`, error)
            workload.status = WorkloadStatus.FAILED
            workload.failure = { type: WorkloadFailureType.NODE_LOST, message: `The VM could not be reattached: ${(error as Error).message}` }
        }
        workload.updated = new Date().toISOString()
        this.persist(workload)
    }

    // Refreshes a workload the vm-manager believes is live, so a guest that died on its own
    // is reported rather than waiting for an operation against it
    private async syncStatus(workload: Workload): Promise<void> {
        // A start in flight settles the status itself; before it has booted the guest, a box
        // that is not running would read as a guest that exited
        if ((workload.status !== WorkloadStatus.RUNNING && workload.status !== WorkloadStatus.STARTING)
            || this.starting.has(workload.id!)) {
            return
        }
        let status: WorkloadStatus
        let exitCode: number | null = workload.exitCode
        let gone = false
        try {
            const info = await this.docker.getContainer(workload.id!).inspect()
            if (info.State.Running) {
                status = WorkloadStatus.RUNNING
            } else {
                status = this.exitedStatus(workload, info)
                exitCode = info.State.ExitCode
            }
        } catch {
            // The container is gone while the workload record says it should be live
            status = WorkloadStatus.FAILED
            gone = true
        }
        // destroy() can tear the workload down while inspect is in flight; persisting here
        // would resurrect the state file it removed
        if (!this.workloads.has(workload.id!)) {
            return
        }
        if (status !== workload.status || exitCode !== workload.exitCode) {
            workload.status = status
            workload.exitCode = exitCode
            workload.failure = gone
                    ? { type: WorkloadFailureType.NODE_LOST, message: 'The container is gone' }
                    : Util.exitFailure(status)
            workload.updated = new Date().toISOString()
            this.egress.release(workload.id!)
            this.persist(workload)
        }
    }

    // Pushes the run's end the moment the guest exits, instead of leaving it for the next
    // heartbeat's listWorkloads() sweep to notice. syncStatus() no-ops for exits another
    // operation (stop, destroy) is already handling. The returned promise settles once the
    // exit is recorded, which is what a non-detached start awaits.
    private watchExit(workload: Workload): Promise<void> {
        return this.docker.getContainer(workload.id!).wait()
            .then(() => this.syncStatus(workload))
            .catch(() => {
                // The container was removed or the daemon restarted — the heartbeat sweep reconciles
            })
    }

    // A guest that ended while no operation was in flight stopped cleanly only if it said so;
    // anything else — including the 137 a memory limit produces — is a failure
    private exitedStatus(workload: Workload, info: ContainerInspectInfo): WorkloadStatus {
        let ret: WorkloadStatus
        if (workload.status === WorkloadStatus.STOPPING) {
            ret = WorkloadStatus.STOPPED
        } else if (info.State.ExitCode === 0) {
            ret = WorkloadStatus.STOPPED
        } else {
            ret = WorkloadStatus.FAILED
        }
        return ret
    }

    /**
     * Pulls the image when its reference floats, or when the daemon does not have it yet. A
     * pinned image the daemon holds is not pulled again, which keeps a node able to run
     * images built on it and keeps a restart off the network.
     */
    private async ensureImage(image: string): Promise<void> {
        const local = await this.docker.listImages({ filters: { reference: [image] } })
        if (local.length > 0 && !Util.mustPullBeforeStart(image)) {
            return
        }
        const stream = await this.docker.pull(image)
        await new Promise<void>((resolve, reject) => {
            this.docker.modem.followProgress(stream, (error: Error | null) =>
                error ? reject(error) : resolve())
        })
    }

    /**
     * Refuses a workload whose network grants this node cannot honour: a node that does not deny
     * by default would write egress rules permitting access nothing was withholding, and would
     * leave an OTLP receiver behind the floor that shields the host from every guest.
     */
    private requireEnforcement(workload: Workload, holdsEndpoint: boolean): void {
        const allowedHosts = workload.network?.allowedHosts ?? []
        const publicHosts = workload.network?.publicHosts ?? []
        const grants = [
            ...(allowedHosts.length > 0 ? [`${allowedHosts.length} allowedHosts`] : []),
            ...(publicHosts.length > 0 ? [`${publicHosts.length} publicHosts`] : []),
            ...(holdsEndpoint ? ['an OTLP endpoint'] : []),
        ]
        if (grants.length > 0 && !this.egress.enforces()) {
            throw new Error(`Workload ${workload.id} needs ${grants.join(' and ')}, but this node does not `
                            + 'deny workload egress by default, so it cannot grant them')
        }
    }

    /**
     * The network the workload's container is created with. On a node that does not deny by
     * default, a network-enabled workload whose policy grants nothing is created with no network
     * at all: the bridge would hand it unrestricted egress with no firewall to withhold the rest,
     * so its deny-all policy is honoured by keeping it off the bridge instead. Requires
     * {@link requireEnforcement} to have passed.
     */
    private networkModeOf(workload: Workload, holdsEndpoint: boolean): NetworkMode {
        // A workload deserialized from the wire or a persisted state file may predate the
        // network field, whose absence means the policy the model defaults to
        let ret = workload.network?.mode ?? NetworkMode.ENABLED
        const grantsNothing = (workload.network?.allowedHosts ?? []).length === 0
            && (workload.network?.publicHosts ?? []).length === 0
            && !holdsEndpoint
        if (ret === NetworkMode.ENABLED && grantsNothing && !this.egress.enforces()) {
            ret = NetworkMode.DISABLED
        }
        return ret
    }

    /**
     * Readies the resolver for the workload's allowed names before its micro VM boots, so the
     * guest's first lookup is answered by an instance that fills the sets; the rules themselves
     * need the guest's address and follow in {@link applyEgressPolicy}.
     */
    private prepareEgressPolicy(workload: Workload): void {
        if (this.egress.enforces()) {
            this.egress.prepare(workload.id!, workload.network?.allowedHosts ?? [], workload.network?.publicHosts ?? [])
        }
    }

    /**
     * Restricts what the workload's micro VM may reach: its allowed destinations, and the node's
     * OTLP receiver when it holds an endpoint. Requires {@link requireEnforcement} to have passed.
     */
    private applyEgressPolicy(workload: Workload, info: ContainerInspectInfo): void {
        // A workload with no network has no address and nothing to restrict
        const address = info.NetworkSettings?.Networks?.bridge?.IPAddress
        if (this.egress.enforces() && address) {
            const endpoint = this.alloyManager?.endpointOf(workload.id!) ?? null
            this.egress.apply(workload.id!,
                              address,
                              workload.network?.allowedHosts ?? [],
                              workload.network?.publicHosts ?? [],
                              endpoint !== null ? { address: endpoint.listenAddress, port: endpoint.port } : null)
        }
    }

    /**
     * The endpoint issued to the workload when it elects telemetry on a node that ships it. The
     * receiver binds to the bridge gateway: the one host address a guest can reach, and one
     * nothing off the node can.
     */
    private async issueEndpoint(workload: Workload): Promise<OtlpEndpoint | null> {
        let ret: OtlpEndpoint | null = null
        if ((workload.telemetry ?? false) && (this.alloyManager?.issuesEndpoints() ?? false)) {
            ret = this.alloyManager!.issueEndpoint(workload, await this.gateway())
        }
        return ret
    }

    // The bridge's gateway is the host's address on it, fixed for the daemon's life
    private async gateway(): Promise<string> {
        if (this.bridgeGateway === null) {
            const bridge: NetworkInspectInfo = await this.docker.getNetwork('bridge').inspect()
            const gateway = bridge.IPAM?.Config?.find(config => config.Gateway)?.Gateway
            if (!gateway) {
                throw new Error('The docker bridge network has no IPv4 gateway, so a guest cannot reach this node')
            }
            this.bridgeGateway = gateway
        }
        return this.bridgeGateway
    }

    // Removing a container that is not there is the state the caller wanted
    private async removeContainer(workloadId: string): Promise<void> {
        try {
            await this.docker.getContainer(workloadId).remove({ force: true, v: true })
        } catch (error) {
            if ((error as { statusCode?: number }).statusCode !== 404) {
                throw error
            }
        }
    }

    // A failed run keeps its outcome; only a guest its start could not remove is still up
    private async stopLeftoverGuest(workloadId: string): Promise<void> {
        try {
            await this.docker.getContainer(workloadId).stop({ t: STOP_TIMEOUT_SECONDS })
        } catch (error) {
            // 404: the run left no container; 304: its guest is not running
            const statusCode = (error as { statusCode?: number }).statusCode
            if (statusCode !== 404 && statusCode !== 304) {
                throw error
            }
        }
    }

    // A foreground run's outcome is its exit, so only a detached workload has more to report
    private reports(workload: Workload): boolean {
        return workload.detached ?? true
    }

    private reportDir(workloadId: string): string {
        return join(this.workloadDataDir, 'process-reports', workloadId)
    }

    // The workload with the mount its guest reports through, beside the ones it declares
    private withReportMount(workload: Workload): Workload {
        return this.reports(workload)
            ? {
                ...workload,
                volumeMounts: [...workload.volumeMounts,
                               { hostPath: this.reportDir(workload.id!), guestPath: GUEST_REPORT_DIR, readOnly: false, sizeLimitMb: REPORT_DIR_LIMIT_MB }],
            }
            : workload
    }

    private guestSecretsDirOf(workloadId: string): string {
        return join(this.guestSecretsDir, workloadId)
    }

    /**
     * Writes the copy of the secrets that this start's guest is given, replacing the one an earlier
     * start left, in a directory of its own in the node's memory.
     *
     * @return the directory to mount into the guest, or null when there are no secrets
     */
    private writeGuestSecrets(workloadId: string, secrets: Record<string, string>): string | null {
        const dir = this.guestSecretsDirOf(workloadId)
        rmSync(dir, { recursive: true, force: true })
        let ret: string | null = null
        if (Object.keys(secrets).length > 0) {
            mkdirSync(this.guestSecretsDir, { recursive: true, mode: 0o700 })
            // mkdir leaves the mode of a directory that already existed as it was
            chmodSync(this.guestSecretsDir, 0o700)
            Util.requireMemoryBacked(this.guestSecretsDir)
            // Readable by any user, so a guest that does not run as root can read its secrets; on the
            // host the directory above, which only root can enter, is what keeps them from everyone else
            mkdirSync(dir, { mode: 0o755 })
            writeFileSync(join(dir, SECRETS_FILE), JSON.stringify(secrets), { mode: 0o644 })
            ret = dir
        }
        return ret
    }

    private watchReport(workload: Workload): void {
        if (this.reports(workload)) {
            this.processReports.watch(workload, join(this.reportDir(workload.id!), REPORT_FILE))
        }
    }

    private requireWorkload(workloadId: string): Workload {
        const workload = this.workloads.get(workloadId)
        if (!workload) {
            throw new Error(`Workload not found: ${workloadId}`)
        }
        return workload
    }

    // Every status transition funnels through here, so the listener sees them all
    private persist(workload: Workload): void {
        Util.writeJsonAtomically(this.stateFile(workload.id!), workload)
        this.onStatusChanged?.(workload)
    }

    private stateFile(workloadId: string): string {
        return join(this.stateDir, `${workloadId}.json`)
    }
}
