package org.kinotic.idl.internal.directory.jdk;

import com.fasterxml.jackson.annotation.JsonValue;
import org.apache.commons.lang3.Validate;
import org.apache.commons.lang3.reflect.MethodUtils;
import org.kinotic.idl.api.schema.EnumC3Type;
import org.kinotic.idl.api.schema.C3Type;
import org.kinotic.idl.api.directory.ConversionContext;
import org.kinotic.idl.api.directory.GenericTypeConverter;
import org.springframework.core.ResolvableType;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;

import java.lang.reflect.Method;

/**
 * Created by Navíd Mitchell 🤪 on 4/13/23.
 */
@Component
public class EnumToC3Type implements GenericTypeConverter {

    @Override
    public boolean supports(ResolvableType resolvableType) {
        // a predicate, not an exact-class match: a concrete enum's raw class is never java.lang.Enum,
        // and this must claim enums before the PojoToC3Type catch-all introspects them as beans
        Class<?> rawClass = resolvableType.getRawClass();
        return rawClass != null && rawClass.isEnum();
    }

    @Override
    public C3Type convert(ResolvableType resolvableType,
                          ConversionContext conversionContext) {

        Class<?> rawClass = resolvableType.getRawClass();
        Assert.notNull(rawClass, "Raw class could not be found for ResolvableType");

        EnumC3Type ret = new EnumC3Type();
        ret.setNamespace(rawClass.getPackage().getName());
        ret.setName(rawClass.getSimpleName());

        @SuppressWarnings("unchecked")
        Class<? extends Enum<?>> enumType = (Class<? extends Enum<?>>) resolvableType.resolve();

        Validate.notNull(enumType, "Enum type cannot be resolved");

        // the values are what Jackson writes and reads, which a @JsonValue accessor replaces the constant names with
        Method jsonValue = MethodUtils.getMethodsListWithAnnotation(enumType, JsonValue.class, true, true)
                                      .stream()
                                      .filter(method -> method.getParameterCount() == 0
                                              && method.getAnnotation(JsonValue.class).value())
                                      .findFirst()
                                      .orElse(null);
        for (Enum<?> enumConstant : enumType.getEnumConstants()) {
            String value;
            if (jsonValue != null) {
                try {
                    value = String.valueOf(jsonValue.invoke(enumConstant));
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException("Could not read the @JsonValue of " + enumConstant, e);
                }
            } else {
                value = enumConstant.name();
            }
            ret.addValue(value);
        }

        return ret;
    }

}

