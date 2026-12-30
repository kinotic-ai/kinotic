package org.kinotic.idl.api.utils;

import org.kinotic.idl.api.schema.FunctionDefinition;
import org.kinotic.idl.api.schema.decorators.AuthzCheckC3Decorator;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The naming rules shared by everything that reads or writes an authorization declaration: the derivation
 * that turns a function into its check, the generator that turns declarations into a model, and the gateway
 * that resolves a check against a request.
 */
public final class AuthzUtil {

    private static final Pattern TEMPLATE_REFERENCE = Pattern.compile("\\{([^{}]+)}");
    /** The name of the parameter, and of the property of an object, that holds the id of a tenant. */
    public static final String TENANT_ID = "tenantId";
    private static final Pattern IDENTIFIER = Pattern.compile("[a-z][a-z0-9_]*");

    private AuthzUtil() {
    }

    /**
     * The model name of a permission on a type: {@code project_can_edit} for {@code can_edit} on {@code project}.
     * The type prefix is what lets a role bundle permissions of several types and a binding on an ancestor
     * carry a descendant's permission.
     */
    public static String permissionName(String type, String permission) {
        return type + "_" + permission;
    }

    /**
     * The references a template makes, without their braces: {@code {registration.id}} yields
     * {@code registration.id}. A literal yields none.
     */
    public static List<String> templateReferences(String template) {
        List<String> ret = new ArrayList<>();
        if (template != null) {
            Matcher matcher = TEMPLATE_REFERENCE.matcher(template);
            while (matcher.find()) {
                ret.add(matcher.group(1));
            }
        }
        return ret;
    }

    /**
     * The parameter a template reference starts with: {@code registration} for {@code registration.id}, or null
     * for a reference to the caller's scope.
     */
    public static String referencedParameter(String reference) {
        String ret;
        if (reference.startsWith(AuthzConstants.SCOPE_REFERENCE_PREFIX)) {
            ret = null;
        } else {
            int dot = reference.indexOf('.');
            ret = dot == -1 ? reference : reference.substring(0, dot);
        }
        return ret;
    }

    /**
     * Whether a type or short permission name is one the model accepts: lowercase letters, digits and
     * underscores, starting with a letter.
     */
    public static boolean isIdentifier(String name) {
        return name != null && IDENTIFIER.matcher(name).matches();
    }

    /**
     * Whether a checked function is given the tenant to act in: in a parameter named {@code tenantId}, or in one
     * its check declares the tenant's id. A {@code tenantId} an object carries is a value of the object, not the
     * tenant to act in.
     *
     * @param function the function, with its derived check
     * @return true when a caller chooses the tenant; false for a function with no check or marked unchecked
     */
    public static boolean takesTenant(FunctionDefinition function) {
        AuthzCheckC3Decorator check = function.findDecorator(AuthzCheckC3Decorator.class);
        boolean ret = false;
        if (check != null && !check.isUnchecked()) {
            ret = function.getParameters() != null
                    && function.getParameters().stream().anyMatch(parameter -> TENANT_ID.equals(parameter.getName()));
            if (!ret && AuthzConstants.TENANT_TYPE.equals(check.getResourceType())) {
                ret = templateReferences(check.getResourceId()).stream()
                                                               .anyMatch(reference -> referencedParameter(reference) != null
                                                                       && !reference.endsWith("." + TENANT_ID));
            }
        }
        return ret;
    }

}
