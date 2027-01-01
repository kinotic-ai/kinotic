/**
 * What sort of failure ended a workload's run: one of the workload itself, its image or its VM's
 * creation, or one of its node.
 */
export enum WorkloadFailureType {
    /** The VM's process exited with a failure; the run's exit code says how. */
    EXITED = 'EXITED',
    /** The workload's image could not be pulled or resolved. */
    IMAGE_PULL = 'IMAGE_PULL',
    /** The node could not create or boot the VM: a spec it rejected, a mount or quota it could not apply. */
    START_REFUSED = 'START_REFUSED',
    /**
     * The run ended with its node: the host restarted, the VM vanished, the node was deregistered, or
     * the node no longer held the workload's secrets.
     */
    NODE_LOST = 'NODE_LOST'
}
