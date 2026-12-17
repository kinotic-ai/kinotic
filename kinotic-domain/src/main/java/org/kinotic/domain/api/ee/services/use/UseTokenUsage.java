package org.kinotic.domain.api.ee.services.use;

/**
 * The tokens answers of a model used, split into the types a provider prices apart, which add up to all of them.
 *
 * @param input      the tokens of the prompts that were neither read from the provider's cache nor written to it
 * @param cacheRead  the tokens of the prompts read from the provider's cache
 * @param cacheWrite the tokens of the prompts written to the provider's cache
 * @param output     the tokens the model generated
 */
public record UseTokenUsage(long input, long cacheRead, long cacheWrite, long output) {

    /**
     * @return the tokens used since {@code earlier}, a usage of the same turn read before this one
     */
    public UseTokenUsage since(UseTokenUsage earlier) {
        return new UseTokenUsage(input - earlier.input, cacheRead - earlier.cacheRead,
                                 cacheWrite - earlier.cacheWrite, output - earlier.output);
    }
}
