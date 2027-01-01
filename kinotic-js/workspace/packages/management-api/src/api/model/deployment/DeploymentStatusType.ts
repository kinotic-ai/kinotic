/**
 * The lifecycle states a DeploymentStatus carries. One set serves every deployed thing the
 * platform records: a project's deployment, a microservice's VM, a UI's site and an
 * organization's storage. Each uses the states that apply to it.
 */
export enum DeploymentStatusType {
    /**
     * A project's deployment job is running.
     */
    DEPLOYING = 'DEPLOYING',
    /**
     * An organization's storage or a UI's site is being created.
     */
    PROVISIONING = 'PROVISIONING',
    /**
     * A project's last deployment succeeded and its workloads run.
     */
    RUNNING = 'RUNNING',
    /**
     * A microservice's VM is starting, or the process in it is, from the commit it was asked to run.
     */
    STARTING = 'STARTING',
    /**
     * A microservice ended or could not be started, and is started again: the failure message says
     * why it is not up.
     */
    RESTARTING = 'RESTARTING',
    /**
     * A microservice's process keeps ending. It is started again for as long as its VM runs, waiting longer
     * each time, and the failure message says why it ended.
     */
    CRASH_LOOPING = 'CRASH_LOOPING',
    /**
     * A microservice has no VM until its node takes workloads and has room for it, and is started
     * once it does.
     */
    WAITING_FOR_ROOM = 'WAITING_FOR_ROOM',
    /**
     * A microservice is up, running the artifact as of the commit the deployment was last
     * ensured for.
     */
    DEPLOYED = 'DEPLOYED',
    /**
     * An organization's storage, or a UI's site, is usable as of what the record says.
     */
    READY = 'READY',
    /**
     * The last deployed commit no longer contains the UI. Its site keeps serving until the
     * deployment is removed, and a commit that brings the UI back adopts it.
     */
    ORPHANED = 'ORPHANED',
    /**
     * The last attempt failed and nothing tries it again on its own; the status message says why.
     * A microservice stays failed until its next deployment or a restart.
     */
    FAILED = 'FAILED'
}
