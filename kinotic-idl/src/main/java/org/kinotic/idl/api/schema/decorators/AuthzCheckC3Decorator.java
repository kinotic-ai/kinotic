package org.kinotic.idl.api.schema.decorators;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * The authorization check a function requires, resolved from its declaration and parameters: which object
 * is checked, which permission, and where in a request the object's identity is found. The gateway resolves
 * the templates against each request, and the model generator reads the permission into the model.
 */
@Getter
@Setter
@Accessors(chain = true)
public final class AuthzCheckC3Decorator extends C3Decorator {

    @JsonIgnore
    public static final String type = "AuthzCheck";

    /**
     * The type of the resource the check is made on: a literal such as {@code application}, or a template such
     * as {@code {entityDefinitionId}} when the type is an argument of the call.
     */
    private String resourceType;

    /**
     * The id of the resource the check is made on, as a template over the function's parameters and the
     * caller's scope, such as {@code {projectId}}, {@code {registration.id}} or {@code {@organizationId}}.
     */
    private String resourceId;

    /**
     * The tenant a request names beside the resource, as a template over the function's parameters, such as
     * {@code {tenantId}} or {@code {report.tenantId}}; null for a function taking none. A check on a type an application's own services declare is
     * made on this tenant when the request names it.
     */
    private String tenantId;

    /**
     * True for a function declaring a resource of another type than its service's own, which it is checked on
     * whatever its request names beside it.
     */
    private boolean resourceDeclared;

    /**
     * The type the permission is named for: the service's own type for a check on one of its resources, and
     * also the service's own type for a check made on the parent, where the permission reads as
     * "{@code <type>_<permission>} within this parent". A literal or a template like {@link #resourceType}.
     */
    private String permissionResource;

    /**
     * The short permission name, such as {@code can_edit}; its model name is
     * {@code <permissionResource>_<permission>}.
     */
    private String permission;

    /**
     * Short names of permissions on {@link #permissionResource} that this permission implies.
     */
    private List<String> implies = List.of();

    /**
     * The name of the resolver deciding the permission of each request, for a check whose permission depends on
     * the request; {@link #permission} is null then.
     */
    private String permissionResolver;

    /**
     * Every permission the {@link #permissionResolver} may require, each with the reason a request needs it;
     * empty for a check naming its {@link #permission}.
     */
    private List<AuthzPermissionChoice> possiblePermissions = List.of();

    /**
     * True for a function declared served with no check: the derivation drops the check of such a
     * function, so a stored definition carries none.
     */
    private boolean unchecked;

    /**
     * Whether the check must answer from the stored relationships rather than the engine's caches.
     */
    private boolean consistent;

    /**
     * True for a check on an {@code entity_definition} whose function acts on the rows of every tenant: a
     * participant of an application is refused it, and every other caller is checked on the definition itself.
     */
    private boolean acrossTenants;

    public AuthzCheckC3Decorator() {
        this.targets = List.of(DecoratorTarget.FUNCTION);
    }
}
