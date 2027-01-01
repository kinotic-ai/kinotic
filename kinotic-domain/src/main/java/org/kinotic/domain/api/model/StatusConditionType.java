package org.kinotic.domain.api.model;

/**
 * What a watcher can infer about a record without its authority confirming it. Each value documents
 * who sets it and who clears it.
 */
public enum StatusConditionType {

    /**
     * The node hosting the record has not answered: its heartbeat is overdue, or a call to it could
     * not be delivered and may or may not have executed. What the record says of its run is the last
     * the node reported, not what the node is doing now. Set by the orchestrator; cleared by the
     * node's next report of the record.
     */
    NODE_UNREACHABLE,

    /**
     * The node has been unreachable for so long that the system stopped waiting for it: the runs left
     * open on it are recorded failed and its projects are deployed on other nodes. Set on a node, beside
     * NODE_UNREACHABLE, by its worker; cleared when the node is heard again. On a project's deployment, it
     * says that a workload of the last deployment run was cut off by its node, which restarted or stopped
     * answering: set by that run, and cleared by the deployment's worker when it starts the next one,
     * which it does once a node takes the project's workloads.
     */
    NODE_LOST,

    /**
     * No node could take a workload the record needs: its node has no room for it or is not taking
     * workloads. On a project's deployment, set by the deployment run that was refused and cleared by
     * the deployment's worker when it starts the next one, which it does once there is room. On a
     * microservice's deployment, set and cleared by its worker, which tries the start again.
     */
    NO_ROOM,

    /**
     * The server node running the record's execution left the cluster while it ran, so no node
     * will ever report its end: what the record says of the execution is the last that node wrote.
     * Set by the cluster membership watch on every node, which ends the execution as failed with it;
     * never cleared, since the execution does not resume.
     */
    SERVER_NODE_LEFT
}
