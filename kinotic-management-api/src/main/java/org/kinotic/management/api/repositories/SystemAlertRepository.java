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
import java.util.Objects;
import java.util.Optional;

/**
 * Stores the {@link Alert}s of the system, one document per problem keyed by its type and subject.
 */
@Component
public class SystemAlertRepository extends AbstractRepository<Alert> {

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
        return findById(alert.getId())
                .compose(stored -> {
                    Future<Void> ret;
                    if (stored == null) {
                        // two raises of one problem can both find no alert; the second to write keeps the
                        // alert the first created, which a system user may have acknowledged since
                        ret = create(alert)
                                .<Void>mapEmpty()
                                .recover(error -> error instanceof AlreadyExistsException
                                        ? takeOrCreate(alert, false)
                                        : Future.failedFuture(error));
                    } else if (Objects.equals(stored.getReason(), alert.getReason())) {
                        ret = Future.succeededFuture();
                    } else {
                        ret = takeOrCreate(alert, !placementRequestOf(stored).equals(placementRequestOf(alert)));
                    }
                    return ret;
                });
    }

    // The alert read a moment ago may have been cleared since, and the problem found now needs its alert
    private Future<Void> takeOrCreate(Alert alert, boolean unacknowledge) {
        Map<String, Object> changed = new HashMap<>();
        changed.put("reason", alert.getReason());
        placementRequestOf(alert).ifPresent(request -> changed.put("placementRequest", request));
        if (unacknowledge) {
            changed.put("acknowledged", false);
        }
        return crudServiceTemplate.partialUpdate(indexName, alert.getId(), changed, false)
                                  .recover(error -> CrudServiceTemplate.isMissingDocument(error)
                                          ? create(alert).<Void>mapEmpty()
                                                         // raised again by another caller in between
                                                         .recover(again -> again instanceof AlreadyExistsException
                                                                 ? Future.succeededFuture()
                                                                 : Future.failedFuture(again))
                                          : Future.failedFuture(error));
    }

    private static Optional<PlacementRequest> placementRequestOf(Alert alert) {
        return alert instanceof PlacementRefusedAlert refused
                ? Optional.ofNullable(refused.getPlacementRequest())
                : Optional.empty();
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
