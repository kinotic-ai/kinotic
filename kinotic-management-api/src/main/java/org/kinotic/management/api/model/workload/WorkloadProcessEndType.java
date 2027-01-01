package org.kinotic.management.api.model.workload;

import lombok.Getter;

/**
 * What ended the process a {@link Workload}'s VM exists to run, as well as the software in the guest can
 * tell.
 */
public enum WorkloadProcessEndType {

    /** The process ended by itself, with an error nobody caught or by exiting. */
    EXITED("The process ended"),

    /** The process's code could not be loaded: its entry file or a module is missing, or one does not parse. */
    NOT_LOADED("The process's code could not be loaded"),

    /** The process needed more memory than its VM has. */
    OUT_OF_MEMORY("The process ran out of memory"),

    /** A signal ended the process. */
    KILLED("The process was killed");

    /**
     * What happened, for a person reading the run's state.
     */
    @Getter
    private final String description;

    WorkloadProcessEndType(String description) {
        this.description = description;
    }
}
