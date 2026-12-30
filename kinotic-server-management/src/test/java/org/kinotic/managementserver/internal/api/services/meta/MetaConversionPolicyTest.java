package org.kinotic.managementserver.internal.api.services.meta;

import io.vertx.core.json.JsonObject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.kinotic.managementserver.internal.api.services.meta.MetaConversionPolicy.Decision.SEND;
import static org.kinotic.managementserver.internal.api.services.meta.MetaConversionPolicy.Decision.SEND_LIMITED;
import static org.kinotic.managementserver.internal.api.services.meta.MetaConversionPolicy.Decision.SKIP;

/**
 * Covers {@link MetaConversionPolicy#decide} and {@link AdAttribution#fromRequestBody}: which sign-ups are reported to
 * Meta.
 */
class MetaConversionPolicyTest {

    private static AdAttribution visitor(boolean marketing, boolean gpc, String country, String region) {
        return new AdAttribution(null, null, marketing, false, gpc, country, region, null, null, null);
    }

    private static AdAttribution optedOutVisitor(boolean marketing, boolean gpc, String country, String region) {
        return new AdAttribution(null, null, marketing, true, gpc, country, region, null, null, null);
    }

    @Test
    void aSignUpIsReportedInLimitedDataUseWithoutMarketingWhereverTheVisitorIs() {
        assertEquals(SEND_LIMITED, MetaConversionPolicy.decide(visitor(false, false, "US", "NM")));
        assertEquals(SEND_LIMITED, MetaConversionPolicy.decide(visitor(false, false, "US", "CA")));
        assertEquals(SEND_LIMITED, MetaConversionPolicy.decide(visitor(false, false, "US", "PA")));
        assertEquals(SEND_LIMITED, MetaConversionPolicy.decide(visitor(false, false, "DE", null)));
        assertEquals(SEND_LIMITED, MetaConversionPolicy.decide(visitor(false, false, null, null)));
        assertEquals(SEND_LIMITED, MetaConversionPolicy.decide(visitor(false, false, "US", null)));
    }

    @Test
    void marketingWithoutGlobalPrivacyControlIsReportedInFullAnywhere() {
        assertEquals(SEND, MetaConversionPolicy.decide(visitor(true, false, "US", "NM")));
        assertEquals(SEND, MetaConversionPolicy.decide(visitor(true, false, "US", "CA")));
        assertEquals(SEND, MetaConversionPolicy.decide(visitor(true, false, "US", "PA")));
        assertEquals(SEND, MetaConversionPolicy.decide(visitor(true, false, "DE", null)));
        assertEquals(SEND, MetaConversionPolicy.decide(visitor(true, false, null, null)));
    }

    @Test
    void globalPrivacyControlOutsideTheOptInStatesTurnsOnLimitedDataUse() {
        assertEquals(SEND_LIMITED, MetaConversionPolicy.decide(visitor(true, true, "US", "NM")));
        assertEquals(SEND_LIMITED, MetaConversionPolicy.decide(visitor(false, true, "US", "TX")));
        assertEquals(SEND_LIMITED, MetaConversionPolicy.decide(visitor(true, true, "DE", null)));
        assertEquals(SEND_LIMITED, MetaConversionPolicy.decide(visitor(true, true, null, null)));
        assertEquals(SEND_LIMITED, MetaConversionPolicy.decide(visitor(true, true, "US", null)));
    }

    @Test
    void anOptInStateWithGlobalPrivacyControlIsNotReported() {
        for (String state : new String[]{"CA", "PA"}) {
            assertEquals(SKIP, MetaConversionPolicy.decide(visitor(true, true, "US", state)));
            assertEquals(SKIP, MetaConversionPolicy.decide(visitor(false, true, "US", state)));
        }
    }

    @Test
    void anOptInStateWithTheSharingOptOutIsNotReported() {
        for (String state : new String[]{"CA", "PA"}) {
            assertEquals(SKIP, MetaConversionPolicy.decide(optedOutVisitor(false, false, "US", state)));
            assertEquals(SKIP, MetaConversionPolicy.decide(optedOutVisitor(true, false, "US", state)));
            assertEquals(SKIP, MetaConversionPolicy.decide(optedOutVisitor(false, true, "US", state)));
        }
    }

    @Test
    void theSharingOptOutOutsideTheOptInStatesIsReportedAsBefore() {
        assertEquals(SEND_LIMITED, MetaConversionPolicy.decide(optedOutVisitor(false, false, "US", "NM")));
        assertEquals(SEND_LIMITED, MetaConversionPolicy.decide(optedOutVisitor(false, false, "DE", null)));
        assertEquals(SEND_LIMITED, MetaConversionPolicy.decide(optedOutVisitor(false, false, null, null)));
        assertEquals(SEND_LIMITED, MetaConversionPolicy.decide(optedOutVisitor(true, true, "US", "TX")));
        assertEquals(SEND, MetaConversionPolicy.decide(optedOutVisitor(true, false, "US", "TX")));
        // a region that is not a US state: CA in another country is not California
        assertEquals(SEND_LIMITED, MetaConversionPolicy.decide(optedOutVisitor(false, false, "CA", "CA")));
        assertEquals(SEND_LIMITED, MetaConversionPolicy.decide(optedOutVisitor(false, false, "US", null)));
    }

    @Test
    void theSharingOptOutIsReadFromTheRequestOnlyWhenTrue() {
        assertEquals(true, AdAttribution.fromRequestBody(new JsonObject().put("adAttribution",
                new JsonObject().put("sharingOptOut", true))).sharingOptOut());
        assertEquals(false, AdAttribution.fromRequestBody(new JsonObject().put("adAttribution",
                new JsonObject().put("sharingOptOut", "true"))).sharingOptOut());
        // a portal that does not send the field yet
        assertEquals(false, AdAttribution.fromRequestBody(new JsonObject().put("adAttribution",
                new JsonObject().put("marketing", false))).sharingOptOut());
        assertEquals(false, AdAttribution.NONE.sharingOptOut());

        AdAttribution california = AdAttribution.fromRequestBody(new JsonObject().put("adAttribution", new JsonObject()
                .put("sharingOptOut", true).put("country", "US").put("region", "CA")));
        assertEquals(SKIP, MetaConversionPolicy.decide(california));
    }

    @Test
    void aRequestWithoutAttributionIsReportedInLimitedDataUse() {
        assertEquals(AdAttribution.NONE, AdAttribution.fromRequestBody(new JsonObject()));
        assertEquals(AdAttribution.NONE, AdAttribution.fromRequestBody(new JsonObject().put("adAttribution", "nope")));
        assertEquals(SEND_LIMITED, MetaConversionPolicy.decide(AdAttribution.NONE));
    }

    @Test
    void unusableValuesFromTheBrowserAreDropped() {
        JsonObject body = new JsonObject().put("adAttribution", new JsonObject()
                .put("fbc", "fb.1.1554763741205.IwAR2F4-dbP0l7Mn1IawQQGCINEz7PYXQvwjNwB_qa2ofrHyiLjcbCRxTDMgk")
                .put("fbp", "not a cookie")
                .put("marketing", "true")
                .put("globalPrivacyControl", true)
                .put("country", "us")
                .put("region", "California!")
                .put("clientIp", "example.com"));

        AdAttribution attribution = AdAttribution.fromRequestBody(body);

        assertEquals("fb.1.1554763741205.IwAR2F4-dbP0l7Mn1IawQQGCINEz7PYXQvwjNwB_qa2ofrHyiLjcbCRxTDMgk", attribution.fbc());
        assertNull(attribution.fbp());
        assertEquals(false, attribution.marketing());
        assertEquals(true, attribution.globalPrivacyControl());
        assertEquals("US", attribution.country());
        assertNull(attribution.region());
        assertNull(attribution.clientIp());
    }

    @Test
    void ipAddressesAreKept() {
        assertEquals("203.0.113.7", AdAttribution.fromRequestBody(new JsonObject().put("adAttribution",
                new JsonObject().put("clientIp", "203.0.113.7"))).clientIp());
        assertEquals("2001:db8::1", AdAttribution.fromRequestBody(new JsonObject().put("adAttribution",
                new JsonObject().put("clientIp", "2001:db8::1"))).clientIp());
        assertNull(AdAttribution.fromRequestBody(new JsonObject().put("adAttribution",
                new JsonObject().put("clientIp", "999.1.1.1"))).clientIp());
    }
}
