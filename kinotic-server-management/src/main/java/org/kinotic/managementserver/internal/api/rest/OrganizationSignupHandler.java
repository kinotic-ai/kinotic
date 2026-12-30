package org.kinotic.managementserver.internal.api.rest;

import org.kinotic.common.api.oidc.OidcErrorCodes;
import org.kinotic.common.api.oidc.OidcProviderType;
import io.vertx.core.Future;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.common.api.oidc.OAuth2Util;
import org.kinotic.domain.api.services.security.OidcConfigurationService;
import org.kinotic.management.api.config.KinoticManagementApiProperties;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.rest.support.*;
import org.kinotic.core.api.security.Participant;
import org.kinotic.domain.api.model.security.identity.OrganizationParticipantIdentity;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.model.security.OidcConfiguration;
import org.kinotic.domain.api.model.security.PendingSignUp;
import org.kinotic.domain.api.rest.support.OidcCallbacks;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.api.services.security.SignUpService;
import org.kinotic.core.api.service.SuppliesGatewayRoutes;
import org.kinotic.managementserver.internal.api.services.meta.AdAttribution;
import org.kinotic.managementserver.internal.api.services.TurnstileVerifier;
import org.kinotic.managementserver.internal.api.services.meta.MetaConversionsReporter;
import org.kinotic.managementserver.internal.api.services.OrganizationSignUpRecorder;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Organization sign-up routes — the sign-up counterpart to {@link OrganizationLoginHandler}.
 * Both email/password and social (OIDC) sign-up create a new {@link Organization} and its founder as its first user
 * ({@link OrganizationParticipantIdentity}); each handler method documents its own step.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrganizationSignupHandler implements SuppliesGatewayRoutes, OidcFlowCompleter {

    private final SignUpService signUpService;
    private final ParticipantIdentityService identityService;
    private final OrganizationLoginHandler organizationLoginHandler;
    private final OidcFlowOrchestrator oidcFlowOrchestrator;
    private final AuthEndpointSupport authEndpointSupport;
    private final KinoticManagementApiProperties managementApiProperties;
    private final TurnstileVerifier turnstileVerifier;
    private final MetaConversionsReporter metaConversionsReporter;
    private final OrganizationSignUpRecorder signUpRecorder;

    @Override
    public void mountRoutes(Router router) {
        // Email/password: the challenge, form submit, then completion after the user clicks the email link.
        router.get("/api/auth/org/signup").handler(this::handleLocalSignUpChallenge);
        router.post("/api/auth/org/signup").handler(this::handleLocalSignUp);
        router.post("/api/auth/org/signup/complete").handler(this::handleLocalComplete);
        // Social (OIDC): start → IdP → the registration's callback → org-naming form → complete.
        router.post("/api/auth/org/signup/social/start/:provider").handler(this::handleSocialStart);
        router.post("/api/auth/org/signup/social/complete").handler(this::handleSocialCompleteOrg);
    }

    /**
     * {@code GET /api/auth/org/signup} — what the page must present to sign up with an email: {@code turnstileSiteKey},
     * the Cloudflare Turnstile site whose token the {@code POST} requires, absent when the deployment requires none.
     */
    private void handleLocalSignUpChallenge(RoutingContext ctx) {
        ctx.response().putHeader("Content-Type", "application/json").end(turnstileVerifier.challenge().encode());
    }

    /**
     * {@code POST /api/auth/org/signup {email, turnstileToken, adAttribution}} — start email/password sign-up. Validates
     * the request, stores a pending sign-up with the campaign and ad {@code adAttribution} names, and emails a
     * verification link with the default verification email template.
     * The founder's name, the org name and the password are collected later, at {@link #handleLocalComplete}. When email
     * is disabled ({@code kinotic.domain.email.enabled} is {@code false}) the response carries the verification link as
     * {@code verificationUrl}, for the UI to open at once. {@code 400} for a Turnstile token that is missing or refused,
     * since the route is open to anyone and would otherwise send mail on demand.
     */
    private void handleLocalSignUp(RoutingContext ctx) {
        JsonObject body = authEndpointSupport.readJsonBody(ctx);
        String email = body.getString("email");
        if (email == null || email.isBlank()) {
            authEndpointSupport.respondError(ctx, 400, "Enter your email address.");
            return;
        }
        turnstileVerifier.verify(body.getString("turnstileToken"))
                         .onSuccess(human -> {
                             if (human) {
                                 startLocalSignUp(ctx, email, AdAttribution.fromRequestBody(body));
                             } else {
                                 authEndpointSupport.respondError(ctx, 400, "Finish the check that shows you are a person, then try again.");
                             }
                         })
                         .onFailure(err -> {
                             log.warn("Could not verify a sign-up's challenge: {}", err.getMessage());
                             authEndpointSupport.respondError(ctx, 500, "Could not verify the sign-up");
                         });
    }

    private void startLocalSignUp(RoutingContext ctx, String email, AdAttribution attribution) {
        signUpService.initiateLocalSignUp(email, null, attribution.utmTags(), attribution.metaAdClick())
                .onSuccess(verificationUrl -> ctx.response()
                        .setStatusCode(200)
                        .putHeader("Content-Type", "application/json")
                        .end((verificationUrl == null
                                ? new JsonObject().put("message", "Verification email sent. Please check your inbox.")
                                : new JsonObject().put("message", "Continue at the verification link.")
                                                  .put("verificationUrl", verificationUrl)).encode()))
                .onFailure(ex -> {
                    log.warn("Sign-up failed: {}", ex.getMessage());
                    authEndpointSupport.respondError(ctx, 400, ex.getMessage());
                });
    }

    /**
     * {@code POST /api/auth/org/signup/complete} — finish email/password sign-up. Called when the user has
     * clicked the verification link and submitted their name, an org name and a password; creates the organization,
     * its admin user, and the password credential, then establishes the browser session so the
     * user is logged in — same as the social completion at {@link #handleSocialCompleteOrg}. The new organization is
     * reported to Meta's Conversions API, from the request's {@code adAttribution}, when its rules allow, and its
     * sign-up is recorded as an {@code OrganizationSignUp}.
     */
    private void handleLocalComplete(RoutingContext ctx) {
        try {
            JsonObject body = ctx.body().asJsonObject();
            String token = body.getString("token");
            String displayName = body.getString("displayName");
            String orgName = body.getString("orgName");
            String orgDescription = body.getString("orgDescription");
            String password = body.getString("password");

            // completing deletes the pending sign-up, so the campaign it was started from is read first
            signUpService.findPendingSignUp(token)
                    .compose(pending -> signUpService.completeLocalSignUp(token, displayName, orgName, orgDescription, password)
                                                     .onSuccess(user -> {
                                                         authEndpointSupport.respondSuccess(ctx, user);
                                                         recordSignUp(ctx, body, user, pending);
                                                     }))
                    .onFailure(ex -> {
                        log.warn("Sign-up completion failed: {}", ex.getMessage());
                        ctx.response()
                           .setStatusCode(400)
                           .putHeader("Content-Type", "application/json")
                           .end(new JsonObject().put("error", ex.getMessage()).encode());
                    });
        } catch (Exception e) {
            log.error("Failed to parse sign-up completion request", e);
            ctx.response()
               .setStatusCode(400)
               .putHeader("Content-Type", "application/json")
               .end(new JsonObject().put("error", "Invalid request body").encode());
        }
    }

    /**
     * {@code POST /api/auth/org/signup/social/start/:provider} — start social (OIDC) sign-up by redirecting the
     * browser to the chosen Kinotic-curated social IdP, which returns to the registration's callback;
     * {@code 400} for an unknown or disabled provider.
     */
    private void handleSocialStart(RoutingContext ctx) {
        authEndpointSupport.handleSocialStart(ctx, config -> oidcFlowOrchestrator.startSignUp(
                ctx, config, OidcCallbacks.socialCallbackUrl(managementApiProperties.getManagementApi().getApiBaseUrl(), config.getId())));
    }

    @Override
    public OidcFlowPurpose purpose() {
        return OidcFlowPurpose.SIGN_UP;
    }

    @Override
    public void fail(RoutingContext ctx, PendingFlow flow, Throwable failure) {
        authEndpointSupport.redirectCallbackFailure(ctx, flow.origin(), failure);
    }

    /**
     * Turns a verified social identity into a {@link PendingSignUp} carrying it and redirects the browser to the
     * org-naming page of the UI the sign-up returns to, which posts back to {@link #handleSocialCompleteOrg}. The
     * organizations the identity already signs in to are offered to that page through
     * {@code GET /api/auth/org/login/choices}, so a person who meant to sign in can do so instead.
     */
    @Override
    public void complete(RoutingContext ctx, CallbackResult<OidcConfiguration> result) {
        OidcConfiguration config = result.config();
        Map<String, Object> claims = result.claims();

        String sub = OAuth2Util.stringClaim(claims, "sub");
        String email = OAuth2Util.stringClaim(claims, "email");
        String displayName = OAuth2Util.firstPresent(claims, "name", "preferred_username", "email");

        if (sub == null || email == null) {
            authEndpointSupport.redirectError(ctx, result.origin(), OidcErrorCodes.INVALID_TOKEN);
            return;
        }
        // the founder's user is created under the email, so the email is held to the proof its configuration needs
        if (!OidcConfigurationService.isEmailProven(claims, config)) {
            authEndpointSupport.redirectError(ctx, result.origin(), OidcErrorCodes.EMAIL_NOT_VERIFIED, config.getProvider());
            return;
        }

        PendingSignUp pending = new PendingSignUp();
        pending.setOidcSubject(sub);
        pending.setOidcConfigId(config.getId());
        pending.setEmail(email);
        pending.setDisplayName(displayName);
        Future<List<OrganizationParticipantIdentity>> existing = identityService.findOrganizationUsersByOidcIdentity(config.getId(), sub);
        signUpService.createOidcPending(pending)
              .compose(created -> offerExistingOrganizations(ctx, result.origin(), existing, created.getExpiresAt().getTime()).map(created))
              .onSuccess(created -> redirectToCompleteOrg(ctx, result.origin(), created.getVerificationToken(), config.getProvider()))
              .onFailure(ex -> {
                  log.warn("Signup resolution failed: {}", ex.getMessage());
                  authEndpointSupport.redirectError(ctx, result.origin(), OidcErrorCodes.SIGNUP_FAILED);
              });
    }

    /**
     * {@code POST /api/auth/org/signup/social/complete} — finish social sign-up. The user has named their org;
     * creates the organization and the founder as its first user, bound to the verified identity, from the pending
     * sign-up identified by the token. The new organization is reported to Meta's Conversions API, from the request's
     * {@code adAttribution}, when its rules allow, and its sign-up is recorded as an {@code OrganizationSignUp}.
     */
    private void handleSocialCompleteOrg(RoutingContext ctx) {
        JsonObject body = authEndpointSupport.readJsonBody(ctx);
        String token = body.getString("token");
        String orgName = body.getString("orgName");
        String orgDescription = body.getString("orgDescription");

        if (token == null || token.isBlank()) {
            authEndpointSupport.respondError(ctx, 400, "token is required");
            return;
        }
        if (orgName == null || orgName.isBlank()) {
            authEndpointSupport.respondError(ctx, 400, "orgName is required");
            return;
        }

        signUpService.completeOidcWithNewOrg(token, orgName, orgDescription)
              .onSuccess(founder -> {
                  OrganizationLoginHandler.endOffer(ctx);
                  authEndpointSupport.respondSuccess(ctx, founder);
                  // the pending sign-up starts at the provider's callback, so the campaign comes with this request
                  recordSignUp(ctx, body, founder, new PendingSignUp());
              })
              .onFailure(ex -> authEndpointSupport.respondError(ctx, 400, ex.getMessage()));
    }

    private void recordSignUp(RoutingContext ctx, JsonObject body, Participant founder, PendingSignUp pending) {
        if (founder instanceof OrganizationParticipant organizationFounder) {
            metaConversionsReporter.reportSignUp(ctx, body, organizationFounder);
            signUpRecorder.record(ctx, body, organizationFounder, pending);
        }
    }

    // the identity has just proven who it is, so the page it returns to may offer the organizations it signs in to,
    // as the landing page's sign-in does, for as long as the sign-up's token lasts; an offer is made even when there
    // are none, replacing one an earlier round-trip on this page left behind
    private Future<Void> offerExistingOrganizations(RoutingContext ctx, String origin, Future<List<OrganizationParticipantIdentity>> existing, long until) {
        return existing.map(users -> users.stream().filter(OrganizationParticipantIdentity::isEnabled).toList())
                       .compose(users -> organizationLoginHandler.offerChoices(ctx, origin, users, until))
                       // the offer only helps a person who meant to sign in, so a failed lookup leaves the sign-up to
                       // go on without one
                       .recover(err -> {
                           log.warn("Could not offer the organizations of the identity signing up: {}", err.getMessage());
                           return Future.succeededFuture();
                       });
    }

    /**
     * Sends the browser to the org-naming page of the UI at {@code origin} with the pending sign-up token and the
     * key of the {@code provider} the founder signed up with, or of this server's UI when {@code origin} is null.
     */
    private void redirectToCompleteOrg(RoutingContext ctx, String origin, String token, OidcProviderType provider) {
        authEndpointSupport.redirectToPage(ctx, origin, "/register?token=" + URLEncoder.encode(token, StandardCharsets.UTF_8)
                                                        + "&provider=" + URLEncoder.encode(provider.key(), StandardCharsets.UTF_8));
    }

}
