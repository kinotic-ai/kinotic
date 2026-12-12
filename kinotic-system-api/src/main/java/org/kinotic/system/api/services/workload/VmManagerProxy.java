package org.kinotic.system.api.services.workload;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Proxy;
import org.kinotic.core.api.annotations.Scope;


/**
 * Proxy interface for the VmManager instance running on a specific node, which keeps the node's VMs
 * in line with the workloads assigned to it.
 * <p>
 * Each method takes a {@code @Scope String nodeId} parameter that routes the RPC call
 * to the VmManager instance registered with that node's scope. The scope parameter is
 * automatically stripped before the call is dispatched to the remote service.
 */
@Proxy(namespace = "kinotic-ai.vm-manager", name = "VmManager")
public interface VmManagerProxy {

    /**
     * Asks the node to bring its VMs in line with the workloads assigned to it now rather than at its
     * next heartbeat: it starts what is assigned and not running, and stops what is asked to stop or
     * no longer assigned. The node reads its workloads through
     * {@link VmNodeOrchestrationService#findAssignedWorkloads()} and reports on them, so a call that
     * is lost changes only when that happens.
     * @param nodeId the id of the node to route to
     * @return a future that will complete once the node has taken the request
     */
    Future<Void> reconcile(@Scope String nodeId);

}
