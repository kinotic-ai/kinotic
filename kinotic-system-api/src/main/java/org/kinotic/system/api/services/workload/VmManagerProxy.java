package org.kinotic.system.api.services.workload;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Proxy;
import org.kinotic.core.api.annotations.Scope;

import java.util.Map;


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

    /**
     * Hands the node the secrets of a workload about to be assigned to it. The node keeps them in
     * memory until the workload is no longer assigned to it, and gives them to the guest at every
     * start of the workload's VM.
     * @param nodeId the id of the node to route to
     * @param workloadId the id of the workload the secrets belong to
     * @param secrets the secret values by name
     * @return a future that will complete once the node holds the secrets
     */
    Future<Void> holdSecrets(@Scope String nodeId, String workloadId, Map<String, String> secrets);

}
