package org.kinotic.system.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.idl.api.annotations.AuthzCheck;
import org.kinotic.idl.api.annotations.AuthzResource;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.kinotic.management.api.model.alert.Alert;

/**
 * The alerts of the system: what needs a system user's attention, each kept while the problem it
 * reports lasts. Reading and counting them needs {@code can_read_alerts} of the system, and acknowledging one
 * {@code can_manage_alerts}.
 */
@Publish
@AuthzResource(resourceType = AuthzConstants.SYSTEM_TYPE, resourceId = AuthzConstants.SYSTEM_OBJECT_ID)
public interface SystemAlertService {

    /**
     * Lists the system's alerts.
     *
     * @param pageable the page to return, sorted as it asks, e.g. by {@code created} descending for
     *                 the newest first
     * @return a future emitting a page of the alerts
     */
    @AuthzCheck(permission = AuthzConstants.CAN_READ_ALERTS)
    Future<Page<Alert>> findAll(Pageable pageable);

    /**
     * Counts the system's alerts no system user has acknowledged.
     *
     * @return a future emitting the count
     */
    @AuthzCheck(permission = AuthzConstants.CAN_READ_ALERTS)
    Future<Long> countUnacknowledged();

    /**
     * Marks one of the system's alerts as seen. The alert stays while the problem it reports lasts.
     *
     * @param alertId an alert of the system
     * @return a future completing once the alert is acknowledged
     */
    @AuthzCheck(permission = AuthzConstants.CAN_MANAGE_ALERTS)
    Future<Void> acknowledge(String alertId);

}
