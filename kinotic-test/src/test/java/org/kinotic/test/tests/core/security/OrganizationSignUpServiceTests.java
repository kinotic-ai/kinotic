package org.kinotic.test.tests.core.security;

import org.junit.jupiter.api.Test;
import org.kinotic.domain.api.model.MetaAdClick;
import org.kinotic.domain.api.model.UtmTags;
import org.kinotic.domain.api.model.security.PendingSignUp;
import org.kinotic.domain.api.services.security.SignUpService;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Verifies that an email sign-up for a new organization keeps the campaign and ad it was started from until the
 * emailed link is followed.
 */
@SpringBootTest
public class OrganizationSignUpServiceTests extends KinoticTestBase {

    @Autowired
    private SignUpService signUps;

    @Test
    public void anEmailSignUpKeepsItsCampaignUntilTheLinkIsFollowed() throws Exception {
        String email = "founder-" + UUID.randomUUID() + "@example.test";
        UtmTags utmTags = new UtmTags().setSource("facebook").setCampaign("Broad").setContent("Ad A");
        MetaAdClick metaAdClick = new MetaAdClick().setAdId("777");

        // with email disabled the link is returned
        String link = await(signUps.initiateLocalSignUp(email, null, utmTags, metaAdClick));

        PendingSignUp pending = await(signUps.findPendingSignUp(link.substring(link.indexOf("token=") + "token=".length())));
        assertEquals(email, pending.getEmail());
        assertEquals("facebook", pending.getUtmTags().getSource());
        assertEquals("Broad", pending.getUtmTags().getCampaign());
        assertEquals("Ad A", pending.getUtmTags().getContent());
        assertEquals("777", pending.getMetaAdClick().getAdId());
    }
}
