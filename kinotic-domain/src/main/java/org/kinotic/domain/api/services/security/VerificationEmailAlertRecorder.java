package org.kinotic.domain.api.services.security;

import io.vertx.core.Future;
import org.kinotic.domain.api.model.security.PendingSignUp;

/**
 * Keeps an alert of the system for each email/password sign-up whose verification email could not be sent, so a
 * system user can see it and send the email again with {@link SignUpService#resendVerificationEmail(String)}.
 * Implemented by the module that keeps the system's alerts; a server without that module keeps no such alerts.
 */
public interface VerificationEmailAlertRecorder {

    /**
     * Raises the alert of the pending sign-up, or gives its alert the new reason.
     *
     * @param pending the pending sign-up whose verification email could not be sent
     * @param reason  why the send failed
     * @return completes once the alert is stored
     */
    Future<Void> failed(PendingSignUp pending, String reason);

    /**
     * Clears the alert of the pending sign-up, whose verification email was sent or which needs none any more.
     * Completes whether or not the sign-up had an alert.
     *
     * @param pendingSignUpId the id of the pending sign-up
     * @return completes once no alert of the pending sign-up remains
     */
    Future<Void> resolved(String pendingSignUpId);
}
