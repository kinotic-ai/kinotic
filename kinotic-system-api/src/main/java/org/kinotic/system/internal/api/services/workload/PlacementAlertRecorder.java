package org.kinotic.system.internal.api.services.workload;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.management.api.model.alert.Alert;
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
        return systemAlertRepository.raise(new Alert().setType(AlertType.PLACEMENT_REFUSED)
                                                      .setSubjectId(nodeId)
                                                      .setReason(reason)
                                                      .setPlacementRequest(request));
    }

    /**
     * Clears the alert once the room its last refused workload asked for is there.
     *
     * @param nodeId the node whose alert to look at, or null for the alert about no node
     */
    public Future<Void> clearIfRoom(String nodeId) {
        return systemAlertRepository.find(AlertType.PLACEMENT_REFUSED, nodeId)
                .compose(alert -> {
                    Future<Void> ret;
                    if (alert == null) {
                        ret = Future.succeededFuture();
                    } else {
                        ret = hasRoom(nodeId, alert.getPlacementRequest())
                                .compose(room -> room
                                        ? systemAlertRepository.clear(AlertType.PLACEMENT_REFUSED, nodeId)
                                        : Future.<Void>succeededFuture());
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
