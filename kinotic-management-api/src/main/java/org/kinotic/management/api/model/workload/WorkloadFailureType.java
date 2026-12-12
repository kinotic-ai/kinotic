package org.kinotic.management.api.model.workload;

import lombok.Getter;

/**
 * What sort of failure ended a {@link Workload}'s run: one of the workload itself, its image or its
 * VM's creation, or one of its node or of the call that started it.
 */
public enum WorkloadFailureType {

    /** The VM's process exited with a failure; the run's exit code says how. */
    EXITED("The VM's process exited with a failure"),

    /** The workload's image could not be pulled or resolved. */
    IMAGE_PULL("The image could not be pulled"),

    /** The node could not create or boot the VM: a spec it rejected, a mount or quota it could not apply. */
    START_REFUSED("The node could not start the VM"),

    /** The run ended with its node: the host restarted, or the node was deregistered. */
    NODE_LOST("The VM ended with its node"),

    /** The node never answered the start and does not hold the VM. */
    UNANSWERED("The node never answered the start");

    /**
     * A sentence saying what happened, for a person reading the run's state.
     */
    @Getter
    private final String description;

    WorkloadFailureType(String description) {
        this.description = description;
    }
}
