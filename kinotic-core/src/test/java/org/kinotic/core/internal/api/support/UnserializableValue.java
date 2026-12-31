package org.kinotic.core.internal.api.support;

import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;

/**
 * A reply value whose serialization fails with the given failure, which reading its only property throws.
 */
@RequiredArgsConstructor
public class UnserializableValue {

    private final Throwable failure;

    @SneakyThrows
    public String getValue() {
        throw failure;
    }

}
