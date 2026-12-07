package org.kinotic.test.tests.core.security;

import org.junit.jupiter.api.Test;
import org.kinotic.domain.api.model.security.AuthType;
import org.kinotic.domain.api.model.security.PendingSignUp;
import org.kinotic.domain.api.services.security.SignUpService;
import org.kinotic.domain.internal.api.repositories.PendingSignUpRepository;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Date;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Verifies the count of unfinished GitHub sign-ups: each GitHub identity that left an expired sign-up counts once,
 * however many it left, and an identity that founded an organization on a later try, a sign-up still in progress and
 * an email/password sign-up stay out of it.
 */
@SpringBootTest
public class OrganizationSignUpServiceTests extends KinoticTestBase {

    // the system's GitHub registration, seeded by V1__init.sql
    private static final String GITHUB = "github-platform";
    private static final long HOUR_MS = 60 * 60 * 1000L;

    @Autowired
    private SignUpService signUps;

    @Autowired
    private PendingSignUpRepository pendingSignUps;

    @Test
    public void countsEachPersonWhoLeftAGitHubSignUpUnfinished() throws Exception {
        long before = await(signUps.countUnfinishedGitHubSignUps());

        String startedTwice = subject();
        await(pendingSignUps.saveSync(expired(oidcPending(startedTwice))));
        await(pendingSignUps.saveSync(expired(oidcPending(startedTwice))));

        String finishedLater = subject();
        await(pendingSignUps.saveSync(expired(oidcPending(finishedLater))));
        PendingSignUp retry = await(signUps.createOidcPending(oidcPending(finishedLater)));
        await(signUps.completeOidcWithNewOrg(retry.getVerificationToken(), "Sign-up tests " + suffix(), null));

        await(signUps.createOidcPending(oidcPending(subject())));

        await(pendingSignUps.saveSync(expired(new PendingSignUp().setEmail("zq-signup-" + suffix() + "@example.test")
                                                                 .setAuthType(AuthType.PASSWORD))));

        assertEquals(before + 1, await(signUps.countUnfinishedGitHubSignUps()));
    }

    private static String subject() {
        return "signup-test-" + suffix();
    }

    private static PendingSignUp oidcPending(String subject) {
        return new PendingSignUp().setAuthType(AuthType.OIDC)
                                  .setOidcConfigId(GITHUB)
                                  .setOidcSubject(subject)
                                  .setEmail(subject + "@example.test")
                                  .setDisplayName("Sign-up Tester");
    }

    // a sign-up that went past its expiry an hour ago, as one left unfinished does
    private static PendingSignUp expired(PendingSignUp pending) {
        Date created = new Date(System.currentTimeMillis() - 2 * HOUR_MS);
        return pending.setId(UUID.randomUUID().toString())
                      .setVerificationToken(UUID.randomUUID().toString())
                      .setCreated(created)
                      .setExpiresAt(new Date(created.getTime() + HOUR_MS));
    }
}
