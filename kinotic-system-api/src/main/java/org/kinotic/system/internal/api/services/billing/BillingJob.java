package org.kinotic.system.internal.api.services.billing;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.Tasks;
import org.kinotic.system.internal.api.model.BillingSettlement;
import org.kinotic.system.internal.api.repositories.BillingSettlementRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/**
 * Billing's periodic work as system jobs, where billing is on; an operator can run each ahead of its schedule.
 * {@code billing-usage-poll} records the usage of the current hour with {@link UsageMetering#poll(Instant)} every
 * ten minutes. {@code billing-settlement} settles, hourly, each hour that ended at least
 * {@link UsageMetering#SETTLE_DELAY} ago and is not yet settled, oldest first, going back at most {@link #CATCH_UP};
 * a run that fails to settle an hour stops there, and the next run settles that hour before the ones after it. {@code billing-payment-enforcement} deactivates,
 * hourly, the organizations whose grace period has run out and reactivates those that have paid, with
 * {@link DefaultBillingOperationsService#enforcePayment()}.
 */
@Slf4j
@Component
@ConditionalOnProperty(value = "kinotic.managementApi.billing.enabled", havingValue = "true")
@RequiredArgsConstructor
public class BillingJob {

    /** How far back settlement catches up on hours not yet settled, within the 35 days Stripe accepts usage from. */
    static final Duration CATCH_UP = Duration.ofDays(30);

    private static final Duration HOUR = Duration.ofHours(1);

    private final UsageMetering metering;
    private final DefaultBillingOperationsService operations;
    private final BillingSettlementRepository settlementRepository;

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
        return JobDefinition.create("Settles each organization's usage of the hours that ended since the last settled one, "
                                            + "and reports it to Stripe")
                            .name("billing-settlement")
                            .version("2")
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

    /** Completes with the number of hours settled. */
    private Future<Integer> settleEnded(Instant now) {
        return settlementRepository.findById(BillingSettlementRepository.ID).compose(settlement -> {
            Instant oldest = now.truncatedTo(ChronoUnit.HOURS).minus(CATCH_UP);
            Instant next = settlement != null ? settlement.getNextToSettle().toInstant() : oldest;
            if (next.isBefore(oldest)) {
                // Stripe refuses usage reported this far back, and the subscription periods that say who was billed are gone
                log.error("The hours from {} to {} were never settled and go unbilled", next, oldest);
                next = oldest;
            }
            return settleFrom(next, now, 0);
        });
    }

    // one hour at a time and oldest first, so a backlog puts no more load on Elasticsearch and Stripe than one hour does;
    // an hour that fails ends the run with the mark on it, so the next run settles it before any hour after it
    private Future<Integer> settleFrom(Instant hour, Instant now, int settled) {
        Future<Integer> ret;
        if (hour.plus(HOUR).plus(UsageMetering.SETTLE_DELAY).isAfter(now)) {
            ret = Future.succeededFuture(settled);
        } else {
            Instant next = hour.plus(HOUR);
            ret = Future.succeededFuture()
                        .compose(v -> metering.settle(Date.from(hour)))
                        .compose(v -> settlementRepository.save(new BillingSettlement().setId(BillingSettlementRepository.ID)
                                                                                       .setNextToSettle(Date.from(next))
                                                                                       .setUpdated(new Date())))
                        .compose(v -> settleFrom(next, now, settled + 1));
        }
        return ret;
    }
}
