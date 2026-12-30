package org.kinotic.system.internal.api.services.billing;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.Tasks;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Billing's periodic work as system jobs, where billing is on; an operator can run each ahead of its schedule.
 * {@code billing-usage-poll} records the usage of the current hour with {@link UsageMetering#poll(Instant)} every
 * ten minutes. {@code billing-settlement} settles, hourly, every hour of the past {@link #CATCH_UP} that ended at least
 * {@link UsageMetering#SETTLE_DELAY} ago, oldest first, which changes nothing for an hour already settled; a run fails
 * when any hour fails to settle, and the next run settles it again. {@code billing-payment-enforcement} deactivates,
 * hourly, the organizations whose grace period has run out and reactivates those that have paid, with
 * {@link DefaultBillingOperationsService#enforcePayment()}.
 */
@Slf4j
@Component
@ConditionalOnProperty(value = "kinotic.managementApi.billing.enabled", havingValue = "true")
@RequiredArgsConstructor
public class BillingJob {

    /** How far back a settlement settles hours, and so how long an hour that fails to settle is retried. */
    static final Duration CATCH_UP = Duration.ofDays(3);

    private static final Duration HOUR = Duration.ofHours(1);

    private final UsageMetering metering;
    private final DefaultBillingOperationsService operations;

    @Bean
    public JobDefinition billingUsagePoll() {
        return JobDefinition.create("Records what each organization uses this hour")
                            .name("billing-usage-poll")
                            .version("1")
                            .every(Duration.ofMinutes(10))
                            .task(Tasks.fromCallable("Record this hour's usage", () -> metering.poll(Instant.now())));
    }

    @Bean
    public JobDefinition billingSettlement() {
        return JobDefinition.create("Settles each organization's usage of the hours that ended in the past "
                                            + CATCH_UP.toDays() + " days, and reports it to Stripe")
                            .name("billing-settlement")
                            .version("1")
                            .every(HOUR)
                            .task(Tasks.fromCallable("Settle the hours that ended", () -> settleEnded(Instant.now())));
    }

    @Bean
    public JobDefinition billingPaymentEnforcement() {
        return JobDefinition.create("Deactivates the organizations whose payment is overdue past the grace period, and "
                                            + "reactivates those that have paid")
                            .name("billing-payment-enforcement")
                            .version("1")
                            .every(HOUR)
                            .task(Tasks.fromCallable("Enforce payment", operations::enforcePayment));
    }

    /** Completes with the number of hours settled, failing with the first failure once every hour has been tried. */
    private Future<Integer> settleEnded(Instant now) {
        List<Instant> hours = new ArrayList<>();
        for (Instant hour = now.truncatedTo(ChronoUnit.HOURS).minus(CATCH_UP);
             !hour.plus(HOUR).plus(UsageMetering.SETTLE_DELAY).isAfter(now);
             hour = hour.plus(HOUR)) {
            hours.add(hour);
        }
        return settle(hours, 0, null).map(hours.size());
    }

    // one hour at a time, so a backlog of hours puts no more load on Elasticsearch and Stripe than one does
    private Future<Void> settle(List<Instant> hours, int index, Throwable firstFailure) {
        Future<Void> ret;
        if (index < hours.size()) {
            Instant hour = hours.get(index);
            ret = Future.succeededFuture()
                        .compose(v -> metering.settle(Date.from(hour)))
                        .transform(settled -> {
                            Throwable failure = firstFailure;
                            if (settled.failed()) {
                                log.warn("Could not settle the usage of the hour starting {}", hour, settled.cause());
                                failure = failure != null ? failure : settled.cause();
                            }
                            return settle(hours, index + 1, failure);
                        });
        } else {
            ret = firstFailure != null ? Future.failedFuture(firstFailure) : Future.succeededFuture();
        }
        return ret;
    }
}
