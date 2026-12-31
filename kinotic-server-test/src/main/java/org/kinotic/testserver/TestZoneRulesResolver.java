package org.kinotic.testserver;

import org.kinotic.core.api.event.ZoneRules;
import org.kinotic.core.api.event.ZoneRulesResolver;
import org.kinotic.core.api.security.Participant;
import org.kinotic.core.api.utils.ZoneUtil;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * The zone rules of the test server's {@link TestParticipant}s, shaped like Kinotic OS's: an organization's member
 * sends to {@link #MANAGEMENT_API_ZONE}, {@link #APP_API_ZONE} and its own {@code app.<organizationId>} zones, and
 * subscribes within those app zones; a system participant sends to every zone and subscribes in none.
 */
@Component
public class TestZoneRulesResolver implements ZoneRulesResolver {

    /** The zone {@link ITestService} is published in. */
    public static final String MANAGEMENT_API_ZONE = "management-api";

    public static final String APP_API_ZONE = "app-api";

    @Override
    public ZoneRules resolve(Participant participant) {
        if (!(participant instanceof TestParticipant testParticipant)) {
            throw new IllegalArgumentException("Unknown participant type " + participant.getClass().getName());
        }
        String organizationId = testParticipant.getOrganizationId();
        ZoneRules ret;
        if (organizationId == null) {
            ret = ZoneRules.sendingToAnyZone(Set.of());
        } else {
            // the organization id becomes a zone label, so it must be a single label
            ZoneUtil.validateLabel(organizationId);
            String appsZone = "app." + organizationId;
            ret = ZoneRules.of(Set.of(MANAGEMENT_API_ZONE, APP_API_ZONE, appsZone), Set.of(appsZone));
        }
        return ret;
    }
}
