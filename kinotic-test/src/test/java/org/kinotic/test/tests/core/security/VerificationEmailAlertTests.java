package org.kinotic.test.tests.core.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kinotic.domain.api.config.KinoticDomainProperties;
import org.kinotic.domain.api.model.security.PendingSignUp;
import org.kinotic.domain.api.services.security.SignUpService;
import org.kinotic.domain.internal.api.repositories.PendingSignUpRepository;
import org.kinotic.management.api.model.alert.Alert;
import org.kinotic.management.api.model.alert.AlertType;
import org.kinotic.management.api.model.alert.VerificationEmailFailedAlert;
import org.kinotic.management.api.repositories.SystemAlertRepository;
import org.kinotic.system.api.services.SystemAlertService;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Verifies that an email/password sign-up whose verification email cannot be sent is answered all the same, raises
 * an alert of the system about the pending sign-up, and that the alert lasts until a resend from it sends the email,
 * the sign-up is completed, or a resend finds the sign-up gone. The test stack has no email endpoint, so a send made
 * with email enabled fails as an unreachable email service would.
 */
@SpringBootTest
public class VerificationEmailAlertTests extends KinoticTestBase {

    @Autowired
    private SignUpService signUpService;

    @Autowired
    private SystemAlertService systemAlerts;

    @Autowired
    private SystemAlertRepository systemAlertRepository;

    @Autowired
    private PendingSignUpRepository pendingSignUpRepository;

    @Autowired
    private KinoticDomainProperties domainProperties;

    @BeforeEach
    public void enableEmail() {
        domainProperties.getDomain().getEmail().setEnabled(true);
    }

    @AfterEach
    public void disableEmail() {
        domainProperties.getDomain().getEmail().setEnabled(false);
    }

    @Test
    public void failedSendRaisesAnAlertThatASuccessfulResendClears() throws Exception {
        String email = "signs-up-" + suffix() + "@example.test";
        assertNull(await(signUpService.initiateLocalSignUp(email, null)), "the sign-up is answered before its email is sent");

        PendingSignUp pending = await(pendingSignUpRepository.findByEmail(email));
        VerificationEmailFailedAlert alert = assertInstanceOf(VerificationEmailFailedAlert.class, awaitAlert(pending.getId()));
        assertEquals(email, alert.getEmail());
        assertNotNull(alert.getReason(), "the alert says why the send failed");

        assertNull(await(signUpService.initiateLocalSignUp(email, null)), "asking again sends the pending sign-up's link again");

        assertThrows(ExecutionException.class, () -> await(systemAlerts.resendVerificationEmail(alert.getId())),
                     "a resend that fails again reports it");
        assertNotNull(await(systemAlertRepository.find(AlertType.VERIFICATION_EMAIL_FAILED, pending.getId())),
                      "the alert lasts while the email is not sent");

        // with email disabled the send logs its link, which is a send that succeeds
        domainProperties.getDomain().getEmail().setEnabled(false);
        await(systemAlerts.resendVerificationEmail(alert.getId()));
        assertNull(await(systemAlertRepository.find(AlertType.VERIFICATION_EMAIL_FAILED, pending.getId())),
                   "a resend that sends the email clears the alert");
    }

    @Test
    public void completedSignUpClearsItsAlert() throws Exception {
        String email = "completes-" + suffix() + "@example.test";
        await(signUpService.initiateLocalSignUp(email, null));
        PendingSignUp pending = await(pendingSignUpRepository.findByEmail(email));
        assertNotNull(awaitAlert(pending.getId()));

        await(signUpService.completeLocalSignUp(pending.getVerificationToken(), "Completes", "Alert " + suffix(), null, "alert-password-1"));

        assertNull(await(systemAlertRepository.find(AlertType.VERIFICATION_EMAIL_FAILED, pending.getId())),
                   "a completed sign-up's email arrived, so its alert goes");
    }

    @Test
    public void resendOfAGoneSignUpClearsItsAlert() throws Exception {
        String email = "expires-" + suffix() + "@example.test";
        await(signUpService.initiateLocalSignUp(email, null));
        PendingSignUp pending = await(pendingSignUpRepository.findByEmail(email));
        Alert alert = awaitAlert(pending.getId());

        await(pendingSignUpRepository.deleteByIdSync(pending.getId()));

        ExecutionException failure = assertThrows(ExecutionException.class,
                                                  () -> await(systemAlerts.resendVerificationEmail(alert.getId())));
        assertInstanceOf(IllegalArgumentException.class, failure.getCause());
        assertNull(await(systemAlertRepository.find(AlertType.VERIFICATION_EMAIL_FAILED, pending.getId())),
                   "a sign-up no email can help has no alert");
    }

    // the send runs after the sign-up is answered, so its alert is waited for
    private Alert awaitAlert(String pendingSignUpId) throws Exception {
        long deadline = System.currentTimeMillis() + 10_000;
        Alert found = await(systemAlertRepository.find(AlertType.VERIFICATION_EMAIL_FAILED, pendingSignUpId));
        while (found == null && System.currentTimeMillis() < deadline) {
            Thread.sleep(100);
            found = await(systemAlertRepository.find(AlertType.VERIFICATION_EMAIL_FAILED, pendingSignUpId));
        }
        return found;
    }
}
