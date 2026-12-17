package org.kinotic.system.internal.api.services.workload;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.management.api.model.alert.PlacementRefusedAlert;
import org.kinotic.management.api.model.alert.AlertType;
import org.kinotic.management.api.model.alert.PlacementRequest;
import org.kinotic.management.api.repositories.SystemAlertRepository;
import org.kinotic.system.internal.api.repositories.VmNodeRepository;
import org.springframework.stereotype.Component;

/**
 * Keeps the system's {@link AlertType#PLACEMENT_REFUSED} alerts: one about each worker node that refused a
 * workload tied to it, and one about no node when a workload free to go anywhere found no room. An alert
 * lasts until the room its last refused workload asked for is there.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PlacementAlertRecorder {

    private final SystemAlertRepository systemAlertRepository;
    private final VmNodeRepository vmNodeRepository;

    /**
     * Raises the alert of a refused placement.
     *
     * @param nodeId  the node that refused the workload, or null when no node had the room
     * @param request the room the workload asked for
     * @param reason  what was refused and why
     */
    public Future<Void> refused(String nodeId, PlacementRequest request, String reason) {
        return systemAlertRepository.raise(new PlacementRefusedAlert().setPlacementRequest(request)
                                                                      .setSubjectId(nodeId)
                                                                      .setReason(reason));
    }

    /**
     * Looks, in the background, at the alert about the node and the alert about no node, clearing each
     * whose room is there. Called when a node's room or its readiness to take workloads may have changed.
     */
    public void roomChanged(String nodeId) {
        clearIfRoom(nodeId).onFailure(error -> log.warn("Could not look at the placement alert of node {}", nodeId, error));
        clearIfRoom(null).onFailure(error -> log.warn("Could not look at the placement alert of the cluster", error));
    }

    // nodeId is the node whose alert to look at, or null for the alert about no node
    private Future<Void> clearIfRoom(String nodeId) {
        return systemAlertRepository.find(AlertType.PLACEMENT_REFUSED, nodeId)
                .compose(alert -> {
                    Future<Void> ret;
                    if (alert instanceof PlacementRefusedAlert refused) {
                        PlacementRequest request = refused.getPlacementRequest();
                        ret = hasRoom(nodeId, request)
                                .compose(room -> room
                                        ? systemAlertRepository.clearPlacementRefused(nodeId, request)
                                        : Future.succeededFuture(true))
                                // a refusal raised since the read holds other room, which is looked at in turn
                                .compose(settled -> settled ? Future.<Void>succeededFuture() : clearIfRoom(nodeId));
                    } else {
                        ret = Future.succeededFuture();
                    }
                    return ret;
                });
    }

    /**
     * Clears the alert about a node that is no longer registered.
     */
    public Future<Void> clearForRemovedNode(String nodeId) {
        return systemAlertRepository.clear(AlertType.PLACEMENT_REFUSED, nodeId);
    }

    private Future<Boolean> hasRoom(String nodeId, PlacementRequest request) {
        Future<Boolean> ret;
        if (nodeId == null) {
            ret = vmNodeRepository.findAvailableNode(request.getCpus(), request.getMemoryMb(), request.getDiskMb())
                                  .map(node -> node != null);
        } else {
            ret = vmNodeRepository.findById(nodeId)
                                  .map(node -> node != null
                                          && node.getState().isReconciled()
                                          && node.getFreeCpus() >= request.getCpus()
                                          && node.getFreeMemoryMb() >= request.getMemoryMb()
                                          && node.getFreeDiskMb() >= request.getDiskMb());
        }
        return ret;
    }

}
