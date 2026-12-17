package org.kinotic.management.internal.api.services.security;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.domain.api.model.security.PendingSignUp;
import org.kinotic.domain.api.services.security.VerificationEmailAlertRecorder;
import org.kinotic.management.api.model.alert.AlertType;
import org.kinotic.management.api.model.alert.VerificationEmailFailedAlert;
import org.kinotic.management.api.repositories.SystemAlertRepository;
import org.springframework.stereotype.Component;

/**
 * Keeps the system's {@link VerificationEmailFailedAlert}s, one about each pending sign-up whose verification email
 * could not be sent.
 */
@Component
@RequiredArgsConstructor
public class DefaultVerificationEmailAlertRecorder implements VerificationEmailAlertRecorder {

    private final SystemAlertRepository systemAlertRepository;

    @Override
    public Future<Void> failed(PendingSignUp pending, String reason) {
        return systemAlertRepository.raise(new VerificationEmailFailedAlert().setEmail(pending.getEmail())
                                                                             .setSubjectId(pending.getId())
                                                                             .setReason(reason));
    }

    @Override
    public Future<Void> resolved(String pendingSignUpId) {
        return systemAlertRepository.clear(AlertType.VERIFICATION_EMAIL_FAILED, pendingSignUpId);
    }
}
