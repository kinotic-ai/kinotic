package org.kinotic.system.api.exceptions;

/**
 * No node could take a workload now: the node it is tied to has no room for it or is not taking
 * workloads, or no node had the room. The same workload may be placed later.
 */
public class PlacementRefusedException extends IllegalStateException {

    public PlacementRefusedException(String message) {
        super(message);
    }
}
