package org.kinotic.system.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.management.api.model.alert.Alert;
import org.kinotic.management.api.model.alert.AlertType;

/**
 * The alerts of the system: what needs a system user's attention, each kept while the problem it
 * reports lasts.
 */
@Publish
public interface SystemAlertService {

    /**
     * Lists the system's alerts.
     *
     * @param pageable the page to return, sorted as it asks, e.g. by {@code created} descending for
     *                 the newest first
     * @return a future emitting a page of the alerts
     */
    Future<Page<Alert>> findAll(Pageable pageable);

    /**
     * Counts the system's alerts no system user has acknowledged.
     *
     * @return a future emitting the count
     */
    Future<Long> countUnacknowledged();

    /**
     * Marks one of the system's alerts as seen. The alert stays while the problem it reports lasts.
     *
     * @param alertId an alert of the system
     * @return a future completing once the alert is acknowledged
     */
    Future<Void> acknowledge(String alertId);

    /**
     * Sends the verification email of the sign-up a {@link AlertType#VERIFICATION_EMAIL_FAILED} alert is about
     * again, clearing the alert once it is sent. A send that fails again keeps the alert, with the new failure as
     * its reason.
     *
     * @param alertId a {@link AlertType#VERIFICATION_EMAIL_FAILED} alert of the system
     * @return a future completing once the email is sent, or failing with why it was not: the send failed again,
     *         or the sign-up was completed or has expired, which clears the alert
     */
    Future<Void> resendVerificationEmail(String alertId);

}
