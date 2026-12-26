package org.kinotic.managementserver.internal.api.services;

import io.vertx.core.Future;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.RoutingContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.domain.api.model.DeviceType;
import org.kinotic.domain.api.model.FeatureFlag;
import org.kinotic.domain.api.model.OrganizationSignUp;
import org.kinotic.domain.api.model.security.PendingSignUp;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.repositories.OrganizationSignUpRepository;
import org.kinotic.domain.api.services.FeatureFlagService;
import org.kinotic.managementserver.internal.api.services.meta.AdAttribution;
import org.springframework.stereotype.Component;

import java.util.Date;

/**
 * Records the {@link OrganizationSignUp} of a sign-up that created an organization, while the system's
 * {@link FeatureFlag#KINOTIC_CLOUD} flag is on: the country, region, UTM tags and Meta click and ad ids
 * the request's {@code adAttribution} carries, whatever the visitor's cookie choices, and the device its {@code User-Agent} names. Recording never holds up or fails a sign-up: it runs after the sign-up has
 * succeeded, and a failure is only logged.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrganizationSignUpRecorder {

    private final FeatureFlagService featureFlagService;
    private final OrganizationSignUpRepository signUpRepository;

    /**
     * Records the sign-up that created {@code founder}'s organization. Returns at once; never throws.
     *
     * @param ctx     the request that completed the sign-up
     * @param body    the request's JSON body
     * @param founder the organization's first user, just created
     * @param pending the sign-up as it was started, whose campaign and ad are recorded when the request names none
     */
    public void record(RoutingContext ctx, JsonObject body, OrganizationParticipant founder, PendingSignUp pending) {
        try {
            AdAttribution attribution = AdAttribution.fromRequestBody(body);
            // an emailed link can open in a browser that knows nothing of the campaign
            boolean named = attribution.utmTags() != null || attribution.metaAdClick() != null;
            OrganizationSignUp signUp = new OrganizationSignUp().setId(founder.getOrganizationId())
                                                                .setCreated(new Date())
                                                                .setCountry(attribution.country())
                                                                .setRegion(attribution.region())
                                                                .setDeviceType(DeviceType.fromUserAgent(ctx.request().getHeader("User-Agent")))
                                                                .setUtmTags(named ? attribution.utmTags() : pending.getUtmTags())
                                                                .setMetaAdClick(named ? attribution.metaAdClick() : pending.getMetaAdClick());
            featureFlagService.isEnabled(ParticipantScope.SYSTEM, FeatureFlag.KINOTIC_CLOUD)
                              .compose(cloud -> cloud ? signUpRepository.create(signUp).mapEmpty() : Future.<Void>succeededFuture())
                              .onFailure(err -> log.warn("Could not record the sign-up of organization {}: {}",
                                                         founder.getOrganizationId(), err.getMessage()));
        } catch (Exception e) {
            log.warn("Could not record the sign-up of organization {}: {}", founder.getOrganizationId(), e.getMessage());
        }
    }
}
