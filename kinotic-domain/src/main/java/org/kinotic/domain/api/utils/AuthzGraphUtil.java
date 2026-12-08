package org.kinotic.domain.api.utils;

import org.apache.commons.lang3.EnumUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Validate;
import org.kinotic.authz.api.model.AccessExplanation;
import org.kinotic.authz.api.model.AuthzNameUtil;
import org.kinotic.authz.api.model.Grant;
import org.kinotic.authz.api.model.RelationshipTuple;
import org.kinotic.authz.api.model.Resource;
import org.kinotic.authz.api.model.Subject;
import org.kinotic.core.api.security.Participant;
import org.kinotic.domain.api.model.security.DelegateType;
import org.kinotic.domain.api.model.security.identity.ApplicationParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.MachineType;
import org.kinotic.idl.api.utils.AuthzConstants;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The names the domain's participants, resources and grants carry in the authorization stores, and the tuples that
 * place them there.
 */
public final class AuthzGraphUtil {

    // The authorization types whose ids are unique only within an organization, qualified by it in the stores
    private static final Set<String> ORGANIZATION_LOCAL_TYPES = Set.of(AuthzConstants.APPLICATION_TYPE, AuthzConstants.PROJECT_TYPE);

    /**
     * Whether a participant may exercise a permission its grants give it: a delegate may only within the ceiling of
     * its {@link DelegateType}, and a delegate naming no known type may exercise none; any other participant may.
     *
     * @param participant the participant making a call
     * @param type        the resource type the permission is about, such as {@code project}
     * @param permission  the permission's short name, such as {@code can_edit}
     * @return true when the participant may exercise the permission
     */
    public static boolean withinDelegateCeiling(Participant participant, String type, String permission) {
        Map<String, String> metadata = participant.getMetadata() != null ? participant.getMetadata() : Map.of();
        boolean ret = true;
        if (metadata.containsKey(DomainUtil.ON_BEHALF_OF_METADATA_KEY)) {
            DelegateType delegateType = EnumUtils.getEnum(DelegateType.class, metadata.get(DomainUtil.DELEGATE_TYPE_METADATA_KEY));
            ret = delegateType != null && delegateType.permits(type, permission);
        }
        return ret;
    }

    /**
     * The user a participant acts as in the authorization stores, in {@code user:id} form: a delegate acts as its
     * owner would, and any other participant as itself. An organization's user belongs to that organization alone,
     * so a grant made in one organization never applies in another.
     *
     * @param participant the participant making a call
     * @return the user whose grants answer for it
     */
    public static String authzUser(Participant participant) {
        Map<String, String> metadata = participant.getMetadata() != null ? participant.getMetadata() : Map.of();
        String owner = metadata.get(DomainUtil.ON_BEHALF_OF_METADATA_KEY);
        return authzUser(owner != null ? owner : participant.getId());
    }

    /**
     * The user an identity is in the authorization stores, {@code user:<identityId>}.
     *
     * @param identityId the identity
     * @return the identity's user
     */
    public static String authzUser(String identityId) {
        Validate.notBlank(identityId, "identityId cannot be blank");
        return AuthzNameUtil.object(AuthzConstants.USER_TYPE, identityId);
    }

    /**
     * The tuple making an organization's user a member of one of the organization's groups, which a grant to the
     * group reaches.
     *
     * @param organizationUserId the organization's user
     * @param groupId            the group
     * @return the membership tuple
     */
    public static RelationshipTuple groupMember(String organizationUserId, String groupId) {
        return new RelationshipTuple(authzUser(organizationUserId),
                                     AuthzConstants.MEMBER_RELATION,
                                     AuthzNameUtil.object(AuthzConstants.GROUP_TYPE, groupId));
    }

    /**
     * The id an object of the type has in the authorization stores. An application's and a project's id is unique
     * only within its organization, so theirs is qualified as {@code <organizationId>.<id>}; every other type's id
     * is unique on its own and kept as it is.
     *
     * @param type           the object's type
     * @param organizationId the organization the object belongs to; required for an application or a project
     * @param id             the object's id as its organization knows it
     * @return the object's id in the stores
     * @throws IllegalArgumentException when an application or a project is named without an organization
     */
    public static String authzId(String type, String organizationId, String id) {
        Validate.notBlank(id, "id cannot be blank");
        String ret = id;
        if (ORGANIZATION_LOCAL_TYPES.contains(type)) {
            Validate.isTrue(StringUtils.isNotBlank(organizationId), "an organization is required to name the %s %s", type, id);
            ret = organizationId + "." + id;
        }
        return ret;
    }

    /**
     * The id an organization knows an object of the type by, given its id in the authorization stores: the
     * inverse of {@link #authzId}.
     *
     * @param type    the object's type
     * @param authzId the object's id in the stores
     * @return the object's id within its organization
     */
    public static String localId(String type, String authzId) {
        // an organization id holds no '.', so the first one ends it
        return ORGANIZATION_LOCAL_TYPES.contains(type) ? authzId.substring(authzId.indexOf('.') + 1) : authzId;
    }

    /**
     * The id an application has in the authorization stores, which also names the application's own store.
     *
     * @param organizationId the application's organization
     * @param applicationId  the application's id within it
     * @return {@code <organizationId>.<applicationId>}
     */
    public static String authzApplicationId(String organizationId, String applicationId) {
        return authzId(AuthzConstants.APPLICATION_TYPE, organizationId, applicationId);
    }

    /**
     * The application object of the authorization stores, {@code application:<organizationId>.<applicationId>}.
     *
     * @param organizationId the application's organization
     * @param applicationId  the application's id within it
     * @return the object
     */
    public static String authzApplication(String organizationId, String applicationId) {
        return AuthzNameUtil.object(AuthzConstants.APPLICATION_TYPE, authzApplicationId(organizationId, applicationId));
    }

    /**
     * The tuple naming an object's parent, which a grant made on the parent reaches the object through:
     * {@code <parent> <parent type> <child>}.
     *
     * @param parent the parent object, in {@code type:id} form
     * @param child  the child object, in {@code type:id} form
     * @return the containment tuple
     */
    public static RelationshipTuple containment(String parent, String child) {
        return new RelationshipTuple(parent, AuthzNameUtil.typeOf(parent), child);
    }

    /**
     * The tuple placing an organization on the system, in the system's store.
     *
     * @param organizationId the organization
     * @return the containment tuple
     */
    public static RelationshipTuple organizationContainment(String organizationId) {
        return containment(AuthzNameUtil.SYSTEM_OBJECT, AuthzNameUtil.object(AuthzConstants.ORGANIZATION_TYPE, organizationId));
    }

    /**
     * The tuple placing a tenant under its application, in the application's own store.
     *
     * @param organizationId the application's organization
     * @param applicationId  the application's id within it
     * @param tenantId       the tenant's id within the application
     * @return the containment tuple
     */
    public static RelationshipTuple tenantContainment(String organizationId, String applicationId, String tenantId) {
        return containment(authzApplication(organizationId, applicationId), AuthzNameUtil.object(AuthzConstants.TENANT_TYPE, tenantId));
    }

    /**
     * The tuples an application's user holds in its application's own store: the user is an end user of the
     * application, which a grant to every end user of it reaches, and its tenant is placed under the application
     * with the user as a member.
     *
     * @param user an application's user
     * @return the tuples
     */
    public static List<RelationshipTuple> applicationUserTuples(ApplicationParticipantIdentity user) {
        String me = authzUser(user.getId());
        String application = authzApplication(user.getOrganizationId(), user.getApplicationId());
        String tenant = AuthzNameUtil.object(AuthzConstants.TENANT_TYPE, user.getTenantId());
        return List.of(new RelationshipTuple(me, AuthzConstants.END_USER_RELATION, application),
                       tenantContainment(user.getOrganizationId(), user.getApplicationId(), user.getTenantId()),
                       new RelationshipTuple(me, AuthzConstants.MEMBER_RELATION, tenant));
    }

    /**
     * The roles the machine of a project's deployment workload holds in the system's store, each with the object it
     * is granted on. Both machine types edit the project. A {@link MachineType#PROJECT_SYNC} machine edits the
     * application's entity definitions; a {@link MachineType#APP_RUNTIME} machine is the application's runtime,
     * which registers its services, and administers its entity definitions, which reaches their rows.
     *
     * @param machineType    the type of the workload's machine
     * @param organizationId the project's organization
     * @param applicationId  the project's application
     * @param projectId      the project
     * @return each role's id with the object it is granted on, in {@code type:id} form
     */
    public static Map<String, String> deployMachineGrants(MachineType machineType, String organizationId, String applicationId, String projectId) {
        String application = authzApplication(organizationId, applicationId);
        Map<String, String> ret = new LinkedHashMap<>();
        ret.put(AuthzNameUtil.roleId(AuthzConstants.PROJECT_TYPE, AuthzConstants.EDITOR),
                authzObject(organizationId, new Resource(AuthzConstants.PROJECT_TYPE, projectId)));
        if (machineType == MachineType.APP_RUNTIME) {
            ret.put(AuthzConstants.APPLICATION_RUNTIME_ROLE, application);
            ret.put(AuthzNameUtil.roleId(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.ADMIN), application);
        } else {
            ret.put(AuthzNameUtil.roleId(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.EDITOR), application);
        }
        return ret;
    }

    /**
     * The two edges of a definition within a tenant, the object a tenant's user is checked on for the definition's
     * rows: the definition's, and the tenant's. A store holds them only for an object granted on, so a check on
     * it is given the edges.
     *
     * @param definitionId the definition's id
     * @param tenantId     the tenant's id within its application
     * @return the edges to give the check
     */
    public static List<RelationshipTuple> tenantDefinitionEdges(String definitionId, String tenantId) {
        String object = AuthzNameUtil.object(AuthzConstants.TENANT_DEFINITION_TYPE, AuthzNameUtil.tenantDefinitionId(definitionId, tenantId));
        return List.of(new RelationshipTuple(AuthzNameUtil.object(AuthzConstants.ENTITY_DEFINITION_TYPE, definitionId), AuthzConstants.DEFINITION_RELATION, object),
                       new RelationshipTuple(AuthzNameUtil.object(AuthzConstants.TENANT_TYPE, tenantId), AuthzConstants.TENANT_TYPE, object));
    }

    /**
     * The object a resource named as its organization knows it is in the authorization stores, in {@code type:id}
     * form.
     *
     * @param organizationId the organization the resource belongs to
     * @param resource       the resource
     * @return the object
     */
    public static String authzObject(String organizationId, Resource resource) {
        return AuthzNameUtil.object(resource.type(), authzId(resource.type(), organizationId, resource.id()));
    }

    /**
     * Who a grant to a subject named as its organization knows it is made to in the authorization stores, as
     * {@link AuthzNameUtil#userset} names it: an application's end users by the application's id in the stores.
     *
     * @param organizationId the organization the subject belongs to
     * @param subject        the subject
     * @return the user or the userset
     */
    public static String authzSubject(String organizationId, Subject subject) {
        String type = subject.type().getObjectType();
        return AuthzNameUtil.userset(new Subject(subject.type(), authzId(type, organizationId, subject.id())));
    }

    /**
     * A grant read from the authorization stores, named as the resource's organization knows it: its resource and
     * its subject each by the local id.
     *
     * @param grant the grant as the stores hold it
     * @return the grant with local ids
     */
    public static Grant localGrant(Grant grant) {
        Resource resource = grant.resource();
        Subject subject = grant.subject();
        return new Grant(grant.id(), grant.roleId(),
                         new Subject(subject.type(), localId(subject.type().getObjectType(), subject.id())),
                         new Resource(resource.type(), localId(resource.type(), resource.id())));
    }

    /**
     * An access explanation read from the authorization stores, its grants named as {@link #localGrant} names them.
     *
     * @param explanation the explanation as the stores answer it
     * @return the explanation with local ids
     */
    public static AccessExplanation localExplanation(AccessExplanation explanation) {
        return new AccessExplanation(explanation.allowed(), explanation.through().stream().map(AuthzGraphUtil::localGrant).toList());
    }

    private AuthzGraphUtil() {
    }
}
