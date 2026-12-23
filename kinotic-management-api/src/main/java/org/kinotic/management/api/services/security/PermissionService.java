package org.kinotic.management.api.services.security;

import io.vertx.core.Future;
import org.kinotic.authz.api.model.AccessExplanation;
import org.kinotic.authz.api.model.Grant;
import org.kinotic.authz.api.model.Resource;
import org.kinotic.authz.api.model.RoleDefinition;
import org.kinotic.authz.api.model.Subject;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.idl.api.annotations.AuthzCheck;
import org.kinotic.idl.api.annotations.AuthzResource;
import org.kinotic.idl.api.annotations.AuthzUnchecked;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.security.Group;
import org.kinotic.domain.api.model.security.identity.OrganizationParticipantIdentity;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Access control for the caller's organization, used by the console: the roles a member can be granted, the
 * groups a grant can be made to, and the grants made on the organization and on everything inside it. Every
 * function derives the organization from the authenticated participant, so only organization members may call,
 * and a role, a group, a user or a resource named must belong to that organization.
 */
@Publish
@AuthzResource(resourceType = AuthzConstants.ORGANIZATION_TYPE, resourceId = "{@organizationId}")
public interface PermissionService {

    /**
     * The permissions a role may bundle, by resource type: the model names of the permissions of the
     * organization's tree, such as {@code project_can_edit} under {@code project}.
     */
    @AuthzCheck(permission = AuthzConstants.CAN_READ_ACCESS)
    Future<Map<String, Set<String>>> findPermissions();

    /**
     * Every role a grant can name: the built-in roles homed in the organization's tree, then the organization's
     * custom roles, each with the permissions it bundles and the types it may be granted on.
     */
    @AuthzCheck(permission = AuthzConstants.CAN_READ_ACCESS)
    Future<List<RoleDefinition>> findRoles();

    /**
     * Creates or updates a custom role: its name, its description and the permissions it bundles, which take
     * effect on every grant of the role at once. A new role is homed at its {@code resourceType}, one of the
     * organization's tree, and its id starts with it; the home of a saved role does not change. A role that loses
     * a permission ends the connections of the machines it is granted to. Fails for a built-in role, for a
     * permission outside the role's home and the types inside it, and for an id that names no role of the
     * organization.
     *
     * @param role the role, with a null id for a new one
     * @return the role as saved
     */
    @AuthzCheck(permission = AuthzConstants.CAN_MANAGE_ACCESS, consistent = true)
    Future<RoleDefinition> saveRole(RoleDefinition role);

    /**
     * Deletes a custom role. Fails for a built-in role and while a grant holds the role, since a grant is revoked
     * where it was made.
     *
     * @param roleId the role
     */
    @AuthzCheck(permission = AuthzConstants.CAN_MANAGE_ACCESS, consistent = true)
    Future<Void> deleteRole(String roleId);

    /**
     * Lists the organization's groups.
     *
     * @param pageable the page to return
     */
    @AuthzCheck(permission = AuthzConstants.CAN_READ_ACCESS)
    Future<Page<Group>> findGroups(Pageable pageable);

    /**
     * Creates or updates a group's name and description. A new group starts with no members.
     *
     * @param group the group, with a null id for a new one
     * @return the group as saved
     */
    @AuthzCheck(permission = AuthzConstants.CAN_MANAGE_ACCESS, consistent = true)
    Future<Group> saveGroup(Group group);

    /**
     * Deletes a group with its membership. Fails while a grant holds the group, since a grant is revoked where it
     * was made.
     *
     * @param groupId the group
     */
    @AuthzCheck(permission = AuthzConstants.CAN_MANAGE_ACCESS, consistent = true)
    Future<Void> deleteGroup(String groupId);

    /**
     * The members of a group, whole: a group of an organization's members is read at once.
     *
     * @param groupId the group
     */
    @AuthzCheck(permission = AuthzConstants.CAN_READ_ACCESS)
    Future<List<OrganizationParticipantIdentity>> findGroupMembers(String groupId);

    /**
     * Adds a member of the organization to a group. A user already in the group is left as it is.
     *
     * @param groupId the group
     * @param userId  the member's identity id
     */
    @AuthzCheck(permission = AuthzConstants.CAN_MANAGE_ACCESS, consistent = true)
    Future<Void> addGroupMember(String groupId, String userId);

    /**
     * Removes a user from a group. A user not in the group is left as it is.
     *
     * @param groupId the group
     * @param userId  the user's identity id
     */
    @AuthzCheck(permission = AuthzConstants.CAN_MANAGE_ACCESS, consistent = true)
    Future<Void> removeGroupMember(String groupId, String userId);

    /**
     * Grants a role to a user or a group on the organization, or on an application, a project or an entity
     * definition inside it. The subject holds every permission the role bundles on the resource and on
     * everything inside it. Fails for a role whose home is above the resource's type, such as
     * {@code organization.admin} on a project.
     *
     * @param subject  who holds the grant
     * @param roleId   the role granted, a built-in role's id or a custom role's
     * @param resource where the grant is made
     * @return the grant
     */
    @AuthzCheck(permission = AuthzConstants.CAN_MANAGE_ACCESS, consistent = true)
    Future<Grant> grant(Subject subject, String roleId, Resource resource);

    /**
     * Revokes a grant where it was made. The organization keeps at least one administrator who can sign in, so its
     * last grant of {@code organization.admin} held by an enabled organization user who is no longer pending is refused.
     * A grant revoked from a machine ends the machine's connections, so the zones it hosts services in are read
     * again from the grants it still holds when it reconnects.
     *
     * @param resource where the grant was made
     * @param grantId  the grant
     */
    @AuthzCheck(permission = AuthzConstants.CAN_MANAGE_ACCESS, consistent = true)
    Future<Void> revoke(Resource resource, String grantId);

    /**
     * The groups a member of the organization is in.
     *
     * @param userId the member
     * @return the ids of the groups
     */
    @AuthzCheck(permission = AuthzConstants.CAN_READ_ACCESS)
    Future<List<String>> findUserGroups(String userId);

    /**
     * The grants made to a subject itself, on whichever resource each was made: the roles a member or a machine
     * was given directly, or the roles a group's members hold, each naming the organization, the application, the
     * project or whatever else it was made on. What a member holds through a group is listed for that group.
     *
     * @param subject a member or a machine of the organization, or one of its groups
     */
    @AuthzCheck(permission = AuthzConstants.CAN_READ_ACCESS)
    Future<List<Grant>> findSubjectGrants(Subject subject);

    /**
     * The grants that reach a resource: those made on it, then those made on each of its ancestors up to the
     * organization, each naming the resource it was made on. The grants a deployment made to the machines its
     * workloads run as are the deployment's own and are left out.
     *
     * @param resource the resource
     */
    @AuthzCheck(permission = AuthzConstants.CAN_READ_ACCESS)
    Future<List<Grant>> findGrants(Resource resource);

    /**
     * The resources of a type the caller holds a permission on, through any grant that reaches them; none for a
     * delegate whose type's ceiling excludes the permission.
     *
     * @param type       the resource type
     * @param permission the permission's short name, such as {@code can_read}
     * @return the ids of the resources
     */
    @AuthzUnchecked
    Future<List<String>> listAccessible(String type, String permission);

    /**
     * Whether a subject holds a permission on a resource, and the grants it holds the permission through.
     *
     * @param subject    the user or group
     * @param permission the permission's short name, such as {@code can_edit}
     * @param resource   the resource
     */
    @AuthzCheck(permission = AuthzConstants.CAN_READ_ACCESS)
    Future<AccessExplanation> explain(Subject subject, String permission, Resource resource);
}
