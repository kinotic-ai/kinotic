package org.kinotic.managementserver.internal.api.rest;

import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.handler.BodyHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.core.api.service.SuppliesGatewayRoutes;
import org.kinotic.management.api.services.billing.BillingOperationsProxy;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * {@code POST /api/billing/stripe/webhook}: Stripe's webhook endpoint for billing organizations, where billing is on.
 * Each delivery is handed to the system server, which verifies it against the endpoint's signing secret: a delivery
 * that does not verify is answered 400, and one whose handling fails 500, so that Stripe redelivers it.
 */
@Slf4j
@Component
@ConditionalOnProperty(value = "kinotic.managementApi.billing.enabled", havingValue = "true")
@RequiredArgsConstructor
public class StripeWebhookHandler implements SuppliesGatewayRoutes {

    /** The route Stripe delivers to, registered on the endpoint in the Stripe Dashboard. */
    public static final String PATH = "/api/billing/stripe/webhook";

    private static final String SIGNATURE_HEADER = "Stripe-Signature";
    // an event with its object runs well past the gateway's default body limit
    private static final long MAX_EVENT_BYTES = 1024 * 1024;

    private final BillingOperationsProxy billingOperations;

    @Override
    public void mountRoutes(Router router) {
        // ahead of the gateway's own /api/* handlers, so this route reads the body with its own limit and Stripe's
        // server-to-server call creates no browser session
        router.post(PATH)
              .order(-1)
              .handler(BodyHandler.create(false).setBodyLimit(MAX_EVENT_BYTES))
              .handler(this::deliver);
    }

    private void deliver(RoutingContext ctx) {
        String payload = ctx.body().asString();
        String signature = ctx.request().getHeader(SIGNATURE_HEADER);
        if (payload == null || signature == null) {
            ctx.response().setStatusCode(400).end();
            return;
        }
        billingOperations.deliverWebhookEvent(payload, signature)
                         .onSuccess(verified -> ctx.response().setStatusCode(verified ? 200 : 400).end())
                         .onFailure(t -> {
                             log.error("Handling a Stripe webhook delivery failed", t);
                             ctx.response().setStatusCode(500).end();
                         });
    }
}
