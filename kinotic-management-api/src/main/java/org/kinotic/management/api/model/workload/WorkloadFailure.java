package org.kinotic.management.api.model.workload;

/**
 * Why a {@link Workload}'s run failed.
 *
 * @param type    what sort of failure it was
 * @param message the error the node or the server met, in its own words, or null when the type says all there is
 */
public record WorkloadFailure(WorkloadFailureType type, String message) {

    /**
     * What a person reads about the failure: what sort it was, and the error when there is one.
     */
    public String describe() {
        return message == null ? type.getDescription() : type.getDescription() + ": " + message;
    }
}
