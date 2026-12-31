package org.kinotic.domain.api.ee.services.use;

import org.kinotic.domain.api.ee.exceptions.UseUnavailableException;
import org.kinotic.domain.api.ee.model.use.UseTokenUsage;
import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.domain.api.config.KinoticDomainProperties;
import org.kinotic.domain.api.config.UseBuildProperties;
import org.kinotic.domain.api.ee.repositories.UseBuildSpendRepository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.IsoFields;

/**
 * Holds what Kin's builds cost against the installation's weekly build budget. Each organization may spend its
 * weekly guarantee whatever the others spend. Beyond it, an organization builds while all organizations together
 * have spent less than the budget has released, a seventh on each day of the week, and the organization itself
 * less than a quarter of the week's budget.
 */
@Component
@RequiredArgsConstructor
public class UseBuildBudgetService {

    private static final BigDecimal MICRO_DOLLARS = BigDecimal.valueOf(1_000_000);
    private static final BigDecimal TOKENS_PRICED = BigDecimal.valueOf(1_000_000);
    private static final int DAYS_OF_WEEK = 7;
    // the most of a week's budget one organization may spend
    private static final BigDecimal ORGANIZATION_SHARE = new BigDecimal("0.25");

    private final UseBuildSpendRepository spendRepository;
    private final KinoticDomainProperties properties;

    /**
     * @return a future that fails with {@link UseUnavailableException} when the organization has no budget left to
     * start a build with this week
     */
    public Future<Void> requireBudget(String organizationId) {
        UseBuildProperties build = properties.getDomain().getUse().getBuild();
        Future<Void> ret;
        if (build.getWeeklyBudget() == null) {
            ret = Future.succeededFuture();
        } else {
            LocalDate today = LocalDate.now(ZoneOffset.UTC);
            String week = week(today);
            long budget = microDollars(build.getWeeklyBudget());
            long released = budget * today.getDayOfWeek().getValue() / DAYS_OF_WEEK;
            ret = Future.all(spendRepository.findSpend(organizationId, week), spendRepository.findSystemSpend(week))
                        .map(spent -> {
                            long organization = spent.<Long>resultAt(0);
                            long system = spent.<Long>resultAt(1);
                            boolean withinGuarantee = organization < microDollars(build.getOrganizationWeeklyGuarantee());
                            boolean withinPool = system < released
                                                 && organization < microDollars(build.getWeeklyBudget().multiply(ORGANIZATION_SHARE));
                            if (!withinGuarantee && !withinPool) {
                                throw new UseUnavailableException("The building Kin does for free is used up for now. "
                                                                  + "More is released each day, and all of it again on Monday. "
                                                                  + "Until then the application can be built with a coding "
                                                                  + "agent of the organization's own.");
                            }
                            return null;
                        });
        }
        return ret;
    }

    /**
     * Adds what a build used to the organization's spend of this week, at the installation's prices for the model
     * that builds.
     */
    public Future<Void> recordSpend(String organizationId, UseTokenUsage usage) {
        long cost = costOf(usage);
        return cost > 0
                ? spendRepository.addSpend(organizationId, week(LocalDate.now(ZoneOffset.UTC)), cost)
                : Future.succeededFuture();
    }

    /**
     * @return what the usage costs at the installation's prices for the model that builds, in millionths of a dollar
     */
    public long costOf(UseTokenUsage usage) {
        UseBuildProperties build = properties.getDomain().getUse().getBuild();
        return microDollars(build.getInputTokenPrice().multiply(BigDecimal.valueOf(usage.input()))
                                 .add(build.getCacheReadTokenPrice().multiply(BigDecimal.valueOf(usage.cacheRead())))
                                 .add(build.getCacheWriteTokenPrice().multiply(BigDecimal.valueOf(usage.cacheWrite())))
                                 .add(build.getOutputTokenPrice().multiply(BigDecimal.valueOf(usage.output())))
                                 .divide(TOKENS_PRICED));
    }

    /**
     * @return what the organization's builds cost so far this week, in millionths of a dollar
     */
    public Future<Long> findSpendThisWeek(String organizationId) {
        return spendRepository.findSpend(organizationId, week(LocalDate.now(ZoneOffset.UTC)));
    }

    private static String week(LocalDate day) {
        return "%d-W%02d".formatted(day.get(IsoFields.WEEK_BASED_YEAR), day.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR));
    }

    private static long microDollars(BigDecimal dollars) {
        return dollars.multiply(MICRO_DOLLARS).longValue();
    }
}
