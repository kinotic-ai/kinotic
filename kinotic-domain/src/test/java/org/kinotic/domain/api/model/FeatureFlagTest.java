package org.kinotic.domain.api.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Verifies the ids of feature flags: each scope's slots are positional, so flags of different scopes never share an
 * id, even when a name holds the separator, and a tenant's flag names its application.
 */
public class FeatureFlagTest {

    @Test
    public void eachScopeFillsItsOwnSlots() {
        assertEquals("system:::kinotic.cloud", FeatureFlag.idOf("system", null, null, "kinotic.cloud"));
        assertEquals("acme:::beta", FeatureFlag.idOf("acme", null, null, "beta"));
        assertEquals("acme:shop::checkout.newFlow", FeatureFlag.idOf("acme", "shop", null, "checkout.newFlow"));
        assertEquals("acme:shop:globex:checkout.newFlow", FeatureFlag.idOf("acme", "shop", "globex", "checkout.newFlow"));
    }

    @Test
    public void aNameHoldingTheSeparatorStaysInItsScope() {
        assertNotEquals(FeatureFlag.idOf("acme", null, null, "shop::x"), FeatureFlag.idOf("acme", "shop", null, "x"));
        assertNotEquals(FeatureFlag.idOf("acme", "shop", null, "globex:x"), FeatureFlag.idOf("acme", "shop", "globex", "x"));
    }

    @Test
    public void aTenantsFlagNamesItsApplication() {
        assertThrows(IllegalArgumentException.class, () -> FeatureFlag.idOf("acme", null, "globex", "x"));
    }
}
