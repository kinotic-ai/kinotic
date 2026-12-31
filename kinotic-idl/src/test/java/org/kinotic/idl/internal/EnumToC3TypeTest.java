package org.kinotic.idl.internal;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.kinotic.idl.api.schema.EnumC3Type;
import org.kinotic.idl.internal.directory.jdk.EnumToC3Type;
import org.kinotic.idl.internal.support.TestKeyedStatus;
import org.kinotic.idl.internal.support.TestStatus;
import org.springframework.core.ResolvableType;

import java.util.List;

/**
 * Verifies an enum's schema lists the values its JSON carries: the constant names, or what a {@code @JsonValue}
 * accessor gives for each constant.
 */
public class EnumToC3TypeTest {

    private final EnumToC3Type converter = new EnumToC3Type();

    @Test
    public void anEnumListsItsConstantNames() {
        EnumC3Type type = (EnumC3Type) converter.convert(ResolvableType.forClass(TestStatus.class), null);
        Assertions.assertEquals(List.of("ACTIVE", "RETIRED"), type.getValues());
    }

    @Test
    public void anEnumWithAJsonValueListsWhatItWrites() {
        EnumC3Type type = (EnumC3Type) converter.convert(ResolvableType.forClass(TestKeyedStatus.class), null);
        Assertions.assertEquals(List.of("active", "retired"), type.getValues());
    }
}
