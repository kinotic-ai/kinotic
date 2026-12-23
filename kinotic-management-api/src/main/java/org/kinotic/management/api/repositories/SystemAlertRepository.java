package org.kinotic.management.api.repositories;

import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.exceptions.AlreadyExistsException;
import org.kinotic.domain.internal.api.repositories.AbstractRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.kinotic.management.api.model.alert.Alert;
import org.kinotic.management.api.model.alert.AlertType;
import org.kinotic.management.api.model.alert.PlacementRefusedAlert;
import org.kinotic.management.api.model.alert.PlacementRequest;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * Stores the {@link Alert}s of the system, one document per problem keyed by its type and subject.
 */
@Component
public class SystemAlertRepository extends AbstractRepository<Alert> {

    private static final String SAME_REQUEST = """
            def stored = ctx._source.placementRequest;
            def asked = params.placementRequest;
            boolean same = stored == null
                    ? asked == null
                    : asked != null && stored.cpus == asked.cpus && stored.memoryMb == asked.memoryMb && stored.diskMb == asked.diskMb;
            """;
    private static final String TAKE = SAME_REQUEST + """
            if (same && ctx._source.reason == params.reason) {
                ctx.op = 'noop';
            } else {
                ctx._source.reason = params.reason;
                if (!same) {
                    ctx._source.placementRequest = asked;
                    ctx._source.acknowledged = false;
                }
            }
            """;
    private static final String CLEAR_IF_SAME = SAME_REQUEST + "ctx.op = same ? 'delete' : 'noop';";

    public SystemAlertRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_system_alert", Alert.class, crudServiceTemplate);
    }

    /**
     * Counts the system's alerts no system user has acknowledged.
     */
    public Future<Long> countUnacknowledged() {
        return count(b -> b.query(termFilter("acknowledged", false)));
    }

    /**
     * Marks an alert as acknowledged, waiting for it to be visible in search results. Fails when the
     * alert does not exist.
     */
    public Future<Void> acknowledge(String id) {
        Validate.notBlank(id, "id cannot be blank");
        return crudServiceTemplate.partialUpdateSync(indexName, id, Map.of("acknowledged", true), false);
    }

    /**
     * @param subjectId the record the problem is with, or null when it is with no one record
     * @return the system's alert of the given type about the subject, or null when it has none
     */
    public Future<Alert> find(AlertType type, String subjectId) {
        Validate.notNull(type, "type cannot be null");
        return findById(AlertRepository.alertId(type, subjectId));
    }

    /**
     * Raises the system's alert of the given type about the given subject. A problem that already has
     * its alert keeps it, with when it was first found, and takes the new reason and placement request.
     * It keeps whether it was acknowledged too, unless the placement request differs from the stored
     * one, which leaves it unacknowledged.
     *
     * @param alert the alert, with its type, its reason and, when the problem is with one record, its subject
     */
    public Future<Void> raise(Alert alert) {
        Validate.notNull(alert, "alert cannot be null");
        Validate.notNull(alert.getType(), "type cannot be null");
        alert.setId(AlertRepository.alertId(alert.getType(), alert.getSubjectId()));
        alert.setCreated(new Date());
        return take(alert)
                .recover(error -> CrudServiceTemplate.isMissingDocument(error)
                        ? create(alert).<Void>mapEmpty()
                                       // raised by another caller in between, whose alert takes this one's
                                       .recover(raced -> raced instanceof AlreadyExistsException
                                               ? take(alert)
                                               : Future.failedFuture(raced))
                        : Future.failedFuture(error));
    }

    // One shard operation compares the stored request and writes, so an acknowledgement made between a
    // read and a write cannot be carried over to other room
    private Future<Void> take(Alert alert) {
        Map<String, Object> params = new HashMap<>();
        params.put("reason", alert.getReason());
        params.put("placementRequest", placementRequestOf(alert));
        return crudServiceTemplate.scriptedUpdate(indexName, alert.getId(), TAKE, params, null).mapEmpty();
    }

    private static Map<String, Object> placementRequestOf(Alert alert) {
        return alert instanceof PlacementRefusedAlert refused && refused.getPlacementRequest() != null
                ? asParam(refused.getPlacementRequest())
                : null;
    }

    private static Map<String, Object> asParam(PlacementRequest request) {
        return Map.of("cpus", request.getCpus(), "memoryMb", request.getMemoryMb(), "diskMb", request.getDiskMb());
    }

    /**
     * Deletes the system's {@link AlertType#PLACEMENT_REFUSED} alert about the subject when the room it
     * holds is the given request.
     *
     * @param subjectId the node the alert is about, or null for the alert about no node
     * @param request   the room the alert is expected to hold
     * @return true when the subject has no such alert left, and false when its alert holds other room
     */
    public Future<Boolean> clearPlacementRefused(String subjectId, PlacementRequest request) {
        Validate.notNull(request, "request cannot be null");
        return crudServiceTemplate.scriptedUpdate(indexName, AlertRepository.alertId(AlertType.PLACEMENT_REFUSED, subjectId),
                                                  CLEAR_IF_SAME, Map.of("placementRequest", asParam(request)), null)
                                  .recover(error -> CrudServiceTemplate.isMissingDocument(error)
                                          ? Future.succeededFuture(true)
                                          : Future.failedFuture(error));
    }

    /**
     * Deletes the system's alert of the given type about the subject, whose problem is gone. Completes
     * whether or not the problem had an alert.
     *
     * @param subjectId the record the problem was with, or null when it was with no one record
     */
    public Future<Void> clear(AlertType type, String subjectId) {
        Validate.notNull(type, "type cannot be null");
        return deleteById(AlertRepository.alertId(type, subjectId));
    }

}
