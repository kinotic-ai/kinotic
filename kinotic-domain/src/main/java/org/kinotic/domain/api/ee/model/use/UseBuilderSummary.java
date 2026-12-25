package org.kinotic.domain.api.ee.model.use;

/**
 * How many people built applications with Kin, and how many of them came back to it.
 *
 * @param builders          the number of people with a recorded turn
 * @param returningBuilders the number of those people who took a turn in a later session than their first
 */
public record UseBuilderSummary(long builders, long returningBuilders) {
}
