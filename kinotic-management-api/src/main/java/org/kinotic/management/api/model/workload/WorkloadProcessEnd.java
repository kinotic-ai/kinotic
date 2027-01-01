package org.kinotic.management.api.model.workload;

/**
 * How the process a {@link Workload}'s VM exists to run ended, as the software in the guest reports it.
 *
 * @param type     what ended it
 * @param exitCode the code it ended with, 128 plus the signal number for a signal
 * @param message  the last error it printed, or its last line when it printed none, or null when it printed nothing
 */
public record WorkloadProcessEnd(WorkloadProcessEndType type, int exitCode, String message) {

    /**
     * What a person reads about the end: what ended the process, its code, and its last error when there is one.
     */
    public String describe() {
        String ret = type.getDescription() + " (exit code " + exitCode + ")";
        return message == null ? ret : ret + ": " + message;
    }
}
