package org.kinotic.system.internal.api.services.deployment;

import org.kinotic.management.api.model.alert.PlacementRequest;

/**
 * How large the VMs of a project deployment are. The same in every environment: what differs
 * between a development node and a production one is how many of them fit, which the node's
 * capacity ledger decides.
 */
public final class ProjectWorkloadSizes {

    /**
     * CPU of the sync VM, in cores; a share of one core. It compiles the project's entity sources
     * and builds the UIs, so a deployment takes longer on a smaller share.
     */
    public static final double SYNC_CPUS = 0.5;

    /**
     * Memory of the sync VM in megabytes. It compiles the project's entity sources during
     * {@code kinotic sync}, which needs more headroom than serving does.
     */
    public static final int SYNC_MEMORY_MB = 1024;

    /**
     * Size of the sync VM's root filesystem in megabytes, enforced by the node's filesystem
     * quota. The package manager's cache lives there, outside the checkout mount.
     */
    public static final int SYNC_DISK_SIZE_MB = 2048;

    /**
     * Size limit applied to the project checkout mount (clone plus node_modules), enforced by
     * the node's filesystem quota.
     */
    public static final int SYNC_MOUNT_LIMIT_MB = 4096;

    /**
     * CPU of each runtime VM, in cores; a share of one core. The site publish and removal VMs
     * are sized the same way.
     */
    public static final double RUNTIME_CPUS = 0.5;

    /**
     * Memory of each runtime VM in megabytes.
     */
    public static final int RUNTIME_MEMORY_MB = 512;

    /**
     * Size of each runtime VM's root filesystem in megabytes, enforced by the node's filesystem
     * quota. The checkout is a read-only mount, so the root holds only what the microservice
     * writes.
     */
    public static final int RUNTIME_DISK_SIZE_MB = 512;

    /**
     * How many deployments at a time every node keeps room for. A deployment runs its VMs beside the
     * project's running microservices, on the project's own node, so a node filled with microservices
     * could deploy none of its projects again.
     */
    private static final int DEPLOYMENTS_KEPT_ROOM_FOR = 2;

    /**
     * @return the room every node keeps for deployments, which nothing new on it takes
     */
    public static PlacementRequest keptForDeployments() {
        return new PlacementRequest().setCpus(DEPLOYMENTS_KEPT_ROOM_FOR * SYNC_CPUS)
                                     .setMemoryMb(DEPLOYMENTS_KEPT_ROOM_FOR * SYNC_MEMORY_MB)
                                     .setDiskMb(DEPLOYMENTS_KEPT_ROOM_FOR * SYNC_DISK_SIZE_MB);
    }

    /**
     * @param microservices how many microservices the project is known to run, none before its first build
     * @return the room a node needs to be given a project it does not have: the sync VM's and every
     *         microservice's, beside the room it keeps
     */
    public static PlacementRequest newProjectRoom(int microservices) {
        PlacementRequest kept = keptForDeployments();
        return new PlacementRequest().setCpus(kept.getCpus() + SYNC_CPUS + microservices * RUNTIME_CPUS)
                                     .setMemoryMb(kept.getMemoryMb() + SYNC_MEMORY_MB + microservices * RUNTIME_MEMORY_MB)
                                     .setDiskMb(kept.getDiskMb() + SYNC_DISK_SIZE_MB + microservices * RUNTIME_DISK_SIZE_MB);
    }

    /**
     * @return the room the sync VM needs, the most any VM of a deployment asks for
     */
    public static PlacementRequest syncRoom() {
        return new PlacementRequest().setCpus(SYNC_CPUS).setMemoryMb(SYNC_MEMORY_MB).setDiskMb(SYNC_DISK_SIZE_MB);
    }

    private ProjectWorkloadSizes() {
    }
}
