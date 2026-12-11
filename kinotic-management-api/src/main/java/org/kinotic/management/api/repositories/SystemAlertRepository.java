package org.kinotic.management.api.repositories;

import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.exceptions.AlreadyExistsException;
import org.kinotic.domain.internal.api.repositories.AbstractRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.kinotic.management.api.model.alert.Alert;
import org.kinotic.management.api.model.alert.AlertType;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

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
     * Raises the system's alert of the given type about the subject. A problem that already has its
     * alert keeps it, with when it was first found and whether it was acknowledged, and takes the
     * new reason.
     *
     * @param subjectId the record the problem is with, or null when it is with no one record
     * @param reason    what went wrong
     */
    public Future<Void> raise(AlertType type, String subjectId, String reason) {
        Validate.notNull(type, "type cannot be null");
        String id = AlertRepository.alertId(type, subjectId);
        return findById(id)
                .compose(stored -> {
                    Future<Void> ret;
                    if (stored == null) {
                        // two raises of one problem can both find no alert; the second to write keeps the
                        // alert the first created, which a system user may have acknowledged since
                        ret = create(new Alert().setId(id)
                                                .setType(type)
                                                .setSubjectId(subjectId)
                                                .setReason(reason)
                                                .setCreated(new Date()))
                                .<Void>mapEmpty()
                                .recover(error -> error instanceof AlreadyExistsException
                                        ? takeReason(id, reason)
                                        : Future.failedFuture(error));
                    } else if (Objects.equals(stored.getReason(), reason)) {
                        ret = Future.succeededFuture();
                    } else {
                        ret = takeReason(id, reason);
                    }
                    return ret;
                });
    }

    private Future<Void> takeReason(String id, String reason) {
        Map<String, Object> changed = new HashMap<>();
        changed.put("reason", reason);
        return crudServiceTemplate.partialUpdate(indexName, id, changed, false);
    }

    /**
     * Deletes the system's alert of the given type about the subject, whose problem is gone. A
     * problem with no alert is not a failure.
     *
     * @param subjectId the record the problem was with, or null when it was with no one record
     */
    public Future<Void> clear(AlertType type, String subjectId) {
        Validate.notNull(type, "type cannot be null");
        return deleteById(AlertRepository.alertId(type, subjectId));
    }

}
