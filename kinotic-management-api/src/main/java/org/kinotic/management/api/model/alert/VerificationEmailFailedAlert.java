package org.kinotic.management.api.model.alert;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * The verification email of a person signing up with an email and a password could not be sent. Raised for the
 * system about the pending sign-up, and kept until its email is sent, the sign-up is completed, or a resend finds it
 * expired; a system user resends the email with {@code SystemAlertService.resendVerificationEmail}.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public final class VerificationEmailFailedAlert extends Alert {

    /**
     * The address the verification email could not be sent to.
     */
    private String email;

    @Override
    public AlertType getType() {
        return AlertType.VERIFICATION_EMAIL_FAILED;
    }

}
