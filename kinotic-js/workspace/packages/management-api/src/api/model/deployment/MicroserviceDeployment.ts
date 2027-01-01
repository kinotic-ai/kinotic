import type { Reconcilable } from '@/api/model/reconcile/Reconcilable'
import { ReconcileState } from '@/api/model/reconcile/ReconcileState'
import type { DeploymentState } from '@/api/model/deployment/DeploymentState'

/**
 * The standing deployment of one microservice artifact of a Project: the VM running it, the
 * machine identity that VM connects as, and what the deployment should be beside what it is.
 * One row per microservice a deployment has ensured; a row outlives the artifact until the
 * deployment is removed.
 */
export class MicroserviceDeployment implements Reconcilable<DeploymentState> {

    /**
     * Unique id of the deployment.
     */
    public id: string | null = null

    public organizationId!: string

    public applicationId!: string

    /**
     * The id of the project the microservice belongs to.
     */
    public projectId!: string

    /**
     * The microservice's identity: the MicroserviceArtifact name it was deployed from. Unique
     * among the project's microservice deployments.
     */
    public name!: string

    /**
     * The id of the workload running the microservice, or null while none has been created.
     */
    public workloadId: string | null = null

    /**
     * The id of the machine identity the microservice's workload authenticates as. Its secret
     * is issued once, with the workload it belongs to.
     */
    public machineIdentityId: string | null = null

    /**
     * The module the workload was started with, relative to the checkout root: the artifact's
     * directory joined with its entry. A commit that moves the entry point replaces the
     * workload.
     */
    public entryPoint: string | null = null

    /**
     * The destinations beyond the app server the workload was started allowed to reach, as the
     * microservice declared them. A commit that changes them replaces the workload.
     */
    public allowedHosts: string[] = []

    /**
     * Why the microservice is not running as it should, or null when it is up or starting: how its
     * process or its VM last ended, why its VM could not be started, in the words of the node or the
     * server that met it, or what it waits for.
     */
    public failureMessage: string | null = null

    /**
     * When a VM that failed is started again, as an ISO-8601 timestamp, or null while none is waiting.
     * A VM that failed on its own account waits ten seconds, doubling with each failure in a row to
     * five minutes; one its node lost waits at most thirty seconds. A new deployment or a restart starts
     * it at once. A process that ends inside a VM that stays up is started again at once, then after
     * ten seconds, doubling with each end in a row to five minutes, with no time named here.
     */
    public restartAt: string | null = null

    /**
     * What the deployment should be, the commit its project's last deployment asked it to run,
     * beside what it is, the phase it is in and the commit it serves, with what the platform keeps
     * on every watched record: that the node running it cannot be reached, and the project
     * deployment it belongs to.
     */
    public state: ReconcileState<DeploymentState> = new ReconcileState()

    public created: string | null = null

    public updated: string | null = null

}
