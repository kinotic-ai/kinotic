package org.kinotic.idl.internal.support;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * An enum whose JSON form is a key of its own rather than the constant name.
 */
public enum TestKeyedStatus {
    ACTIVE("active"),
    RETIRED("retired");

    private final String key;

    TestKeyedStatus(String key) {
        this.key = key;
    }

    @JsonValue
    public String key() {
        return key;
    }
}
