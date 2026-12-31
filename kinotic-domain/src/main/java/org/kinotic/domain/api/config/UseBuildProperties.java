package org.kinotic.domain.api.config;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * What the installation spends on Kin building applications in the portal, under {@code kinotic.domain.use.build}.
 * The prices are those of the model of the LLM configuration that builds, in US dollars per million tokens.
 */
@Getter
@Setter
public class UseBuildProperties {

    /**
     * The US dollars all organizations together may spend on builds in one week, from Monday in UTC. A seventh of
     * it is released each day, and what a day leaves unspent stays available for the rest of the week. Null sets
     * no budget, which suits an installation whose organizations pay for their own builds.
     */
    @Positive
    private BigDecimal weeklyBudget;

    /**
     * The US dollars of builds each organization may spend in one week whatever the others spend. Beyond it an
     * organization draws on what the weekly budget has released and nobody spent, up to a quarter of that budget.
     */
    @PositiveOrZero
    private BigDecimal organizationWeeklyGuarantee = BigDecimal.ZERO;

    /** The price of a million prompt tokens neither read from the provider's cache nor written to it. */
    @PositiveOrZero
    private BigDecimal inputTokenPrice = BigDecimal.ZERO;

    /** The price of a million prompt tokens read from the provider's cache. */
    @PositiveOrZero
    private BigDecimal cacheReadTokenPrice = BigDecimal.ZERO;

    /** The price of a million prompt tokens written to the provider's cache. */
    @PositiveOrZero
    private BigDecimal cacheWriteTokenPrice = BigDecimal.ZERO;

    /** The price of a million generated tokens. */
    @PositiveOrZero
    private BigDecimal outputTokenPrice = BigDecimal.ZERO;

}
