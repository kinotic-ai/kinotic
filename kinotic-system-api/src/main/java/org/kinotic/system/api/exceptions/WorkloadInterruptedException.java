package org.kinotic.system.api.exceptions;

/**
 * A foreground workload was cut off by its node, which restarted, lost the VM or stopped answering, so
 * its run says nothing of the workload itself. The same workload may be run again.
 */
public class WorkloadInterruptedException extends IllegalStateException {

    public WorkloadInterruptedException(String message) {
        super(message);
    }
}
