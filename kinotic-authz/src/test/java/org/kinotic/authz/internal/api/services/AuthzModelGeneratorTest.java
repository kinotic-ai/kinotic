package org.kinotic.authz.internal.api.services;

import org.junit.jupiter.api.Test;
import org.kinotic.authz.api.model.AuthzModel;
import org.kinotic.authz.api.model.AuthzNameUtil;
import org.kinotic.authz.api.model.RolePermissions;
import org.kinotic.authz.api.model.ServiceModelNames;
import org.kinotic.idl.api.schema.FunctionDefinition;
import org.kinotic.idl.api.schema.ServiceDefinition;
import org.kinotic.idl.api.schema.decorators.AuthzPermissionChoice;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.kinotic.idl.api.utils.AuthzUtil;
import org.kinotic.idl.api.schema.decorators.AuthzCheckC3Decorator;
import org.kinotic.idl.api.schema.decorators.AuthzResourceC3Decorator;
import org.kinotic.idl.api.schema.decorators.AuthzRoleDeclaration;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies {@link DefaultAuthzModelGenerator} turns the directory's decorators into the authorization model:
 * the kernel types, one resource type per service and entity, typed permissions carried by every ancestor,
 * and the implication lattice.
 */
public class AuthzModelGeneratorTest {

    private final DefaultAuthzModelGenerator generator = new DefaultAuthzModelGenerator();

    @Test
    public void aFunctionMarkedUncheckedAddsNoPermission() {
        FunctionDefinition ping = new FunctionDefinition().setName("ping");
        ping.setDecorators(List.of(new AuthzCheckC3Decorator().setUnchecked(true)));
        AuthzModel model = generator.systemModel(List.of(service("ReportService", "report", "organization",
                                                                   function("findReports", "report", "report", "can_read"), ping)));

        assertEquals(Set.of("can_read"), model.permissions().get("report"));
    }

    private static ServiceDefinition service(String name, String type, String parent, FunctionDefinition... functions) {
        return service(name, type, parent, List.of(), functions);
    }

    // the system's entities repository as the directory holds it: the rows' permissions, a ladder
    private static ServiceDefinition entitiesRepository() {
        return service("JsonEntitiesRepository", "entity_definition", "application",
                       function("count", "entity_definition", "entity_definition", "can_read"),
                       function("findById", "entity_definition", "entity_definition", "can_read"),
                       function("save", "entity_definition", "entity_definition", "can_edit"),
                       function("update", "entity_definition", "entity_definition", "can_edit"),
                       function("deleteById", "entity_definition", "entity_definition", "can_delete"));
    }

    private static ServiceDefinition service(String name,
                                             String type,
                                             String parent,
                                             List<AuthzRoleDeclaration> roles,
                                             FunctionDefinition... functions) {
        ServiceDefinition ret = new ServiceDefinition()
                .setNamespace("org.kinotic.test")
                .setName(name);
        ret.setDecorators(List.of(new AuthzResourceC3Decorator().setResourceType(type).setParent(parent).setRoles(roles)));
        for (FunctionDefinition function : functions) {
            ret.addFunction(function);
        }
        return ret;
    }

    private static AuthzRoleDeclaration role(String id, String... permissions) {
        return new AuthzRoleDeclaration().setId(id).setPermissions(List.of(permissions));
    }

    private static FunctionDefinition function(String name,
                                               String resource,
                                               String permissionResource,
                                               String permission,
                                               String... implies) {
        FunctionDefinition ret = new FunctionDefinition().setName(name);
        ret.setDecorators(List.of(new AuthzCheckC3Decorator()
                                          .setResourceType(resource)
                                          .setResourceId("{id}")
                                          .setPermissionResource(permissionResource)
                                          .setPermission(permission)
                                          .setImplies(List.of(implies))));
        return ret;
    }

    private static List<ServiceDefinition> systemServices() {
        return List.of(service("ProjectService", "project", "application",
                               function("findById", "project", "project", "can_read"),
                               function("save", "project", "project", "can_edit"),
                               function("deleteById", "project", "project", "can_delete"),
                               function("deploy", "project", "project", "can_deploy", "can_read"),
                               function("count", "application", "project", "can_read")),
                       service("VmNodeService", "vm_node", "system",
                               List.of(role("vm_node.registrar", "can_register_node"), role("vm_node.agent", "can_report", "can_read")),
                               function("register", "system", "vm_node", "can_register_node"),
                               function("heartbeat", "vm_node", "vm_node", "can_report"),
                               function("findById", "vm_node", "vm_node", "can_read")),
                       service("MemberService", "organization", null,
                               function("findMembers", "organization", "organization", "can_read_members"),
                               function("removeMember", "organization", "organization", "can_manage_members")),
                       service("ClusterService", "system", null,
                               function("getClusterInfo", "system", "system", "can_read_cluster"),
                               function("createMachine", "system", "system", "can_manage_machines")));
    }

    private static JsonNode type(AuthzModel model, String name) {
        JsonNode ret = null;
        for (JsonNode typeDefinition : model.definition().get("type_definitions")) {
            if (name.equals(typeDefinition.get("type").asString())) {
                ret = typeDefinition;
            }
        }
        assertTrue(ret != null, "type " + name + " is not in the model");
        return ret;
    }

    private static Set<String> typeNames(AuthzModel model) {
        Set<String> ret = new LinkedHashSet<>();
        for (JsonNode typeDefinition : model.definition().get("type_definitions")) {
            ret.add(typeDefinition.get("type").asString());
        }
        return ret;
    }

    private static List<String> directTypes(JsonNode type, String relation) {
        List<String> ret = new ArrayList<>();
        for (JsonNode reference : type.get("metadata").get("relations").get(relation).get("directly_related_user_types")) {
            String name = reference.get("type").asString();
            if (reference.has("relation")) {
                name += "#" + reference.get("relation").asString();
            } else if (reference.has("wildcard")) {
                name += ":*";
            }
            ret.add(name);
        }
        return ret;
    }

    /**
     * The sources of a set operator relation, in the form {@code ttu:<tupleset>-><relation>} or
     * {@code computed:<relation>}.
     */
    private static List<String> children(JsonNode type, String relation, String operator) {
        List<String> ret = new ArrayList<>();
        for (JsonNode child : type.get("relations").get(relation).get(operator).get("child")) {
            ret.add(source(child));
        }
        return ret;
    }

    // One source of a relation: assigned by tuples, a tuple-to-userset, a computed userset, or a nested set of them
    private static String source(JsonNode node) {
        String ret;
        if (node.has("this")) {
            ret = "direct";
        } else if (node.has("tupleToUserset")) {
            JsonNode ttu = node.get("tupleToUserset");
            ret = "ttu:" + ttu.get("tupleset").get("relation").asString() + "->" + ttu.get("computedUserset").get("relation").asString();
        } else if (node.has("computedUserset")) {
            ret = "computed:" + node.get("computedUserset").get("relation").asString();
        } else {
            String operator = node.has("union") ? "union" : "intersection";
            List<String> nested = new ArrayList<>();
            for (JsonNode child : node.get(operator).get("child")) {
                nested.add(source(child));
            }
            ret = operator + ":" + nested;
        }
        return ret;
    }

    @Test
    public void systemModelHasTheKernelAndOneTypePerService() {
        AuthzModel model = generator.systemModel(systemServices());

        assertEquals("1.1", model.definition().get("schema_version").asString());
        assertEquals(withRoleTypes("application", "organization", "system", "project", "tenant", "vm_node"), typeNames(model));
        assertEquals(List.of("application"), directTypes(type(model, "project"), "application"));
        assertEquals(List.of("user", "group#member"), directTypes(type(model, "group"), "member"));
    }

    @Test
    public void everyAncestorCarriesADescendantsPermissions() {
        AuthzModel model = generator.systemModel(systemServices());

        assertEquals(List.of("ttu:role_binding->project_can_edit", "ttu:application->project_can_edit"),
                     children(type(model, "project"), "project_can_edit", "union"));
        assertEquals(List.of("ttu:role_binding->project_can_edit", "ttu:organization->project_can_edit"),
                     children(type(model, "application"), "project_can_edit", "union"));
        assertEquals(List.of("ttu:role_binding->project_can_edit", "ttu:system->project_can_edit"),
                     children(type(model, "organization"), "project_can_edit", "union"));
        assertEquals("ttu:role_binding->project_can_edit", source(type(model, "system").get("relations").get("project_can_edit")));
        assertFalse(type(model, "tenant").get("relations").has("project_can_edit"));
    }

    @Test
    public void declaredAndDerivedImplicationsFormTheLattice() {
        AuthzModel model = generator.systemModel(systemServices());

        // a role holds what a permission it bundles implies, and a resource holds a permission only through a
        // binding or its parent, so a check walks each resource's bindings once
        assertEquals(List.of("direct", "computed:project_can_deploy", "computed:project_can_edit"),
                     children(type(model, "project_role"), "project_can_read", "union"));
        assertEquals(List.of("direct", "computed:project_can_delete"),
                     children(type(model, "project_role"), "project_can_edit", "union"));
        assertEquals("direct", source(type(model, "project_role").get("relations").get("project_can_delete")));
        assertEquals(List.of("ttu:role_binding->project_can_read", "ttu:application->project_can_read"),
                     children(type(model, "project"), "project_can_read", "union"));
        assertEquals(List.of("ttu:role_binding->project_can_delete", "ttu:application->project_can_delete"),
                     children(type(model, "project"), "project_can_delete", "union"));
        // a single source is the relation itself, as the engine refuses a union of one
        JsonNode registerNode = type(model, "system").get("relations").get("vm_node_can_register_node");
        assertFalse(registerNode.has("union"));
        assertEquals("role_binding", registerNode.get("tupleToUserset").get("tupleset").get("relation").asString());
        assertEquals("vm_node_can_register_node", registerNode.get("tupleToUserset").get("computedUserset").get("relation").asString());
    }

    @Test
    public void rolesBundleTheirHomesPermissionsAndBindingsNarrowThemToMembers() {
        AuthzModel model = generator.systemModel(systemServices());

        assertEquals(List.of("user:*"), directTypes(type(model, "project_role"), "project_can_deploy"));
        // a role homed at a type bundles only the permissions of the type and of the types inside it
        assertFalse(type(model, "project_role").get("relations").has("organization_can_read_members"));
        assertFalse(type(model, "organization_role").get("relations").has("system_can_read_cluster"));
        assertEquals(List.of("user:*"), directTypes(type(model, "system_role"), "project_can_deploy"));
        assertEquals(List.of("user:*"), directTypes(type(model, "system_role"), "vm_node_can_register_node"));
        assertEquals(List.of("user", "group#member"), directTypes(type(model, "project_role_binding"), "member"));
        assertEquals(List.of("computed:member", "ttu:role->project_can_deploy"),
                     children(type(model, "project_role_binding"), "project_can_deploy", "intersection"));
        // a resource accepts only the binding of its own type
        assertEquals(List.of("project_role_binding"), directTypes(type(model, "project"), "role_binding"));
        assertEquals(List.of("organization_role_binding"), directTypes(type(model, "organization"), "role_binding"));
    }

    @Test
    public void aResourceHoldsABindingUnderTheRolesACheckSaysItsCallerHolds() {
        AuthzModel model = generator.systemModel(systemServices());

        // the binding's role is compared with the roles the check names, so a check reads the bindings of those alone
        assertEquals("role in held", model.definition().get("conditions").get("role_held").get("expression").asString());
        assertEquals("TYPE_NAME_MAP", model.definition().get("conditions").get("role_held").get("parameters").get("held").get("type_name").asString());
        for (String resource : List.of("system", "organization", "application", "project", "tenant")) {
            assertEquals("role_held", type(model, resource).get("metadata").get("relations").get("role_binding")
                                                            .get("directly_related_user_types").get(0).get("condition").asString());
        }
        // the roles a user holds are listed through the bindings of each role, of whichever type they are attached to
        JsonNode holders = type(model, "role_holders");
        Set<String> bindingTypes = new TreeSet<>();
        typeNames(model).stream().filter(name -> name.endsWith("_role_binding")).forEach(bindingTypes::add);
        assertEquals(bindingTypes, new TreeSet<>(directTypes(holders, "binding")));
        assertEquals("ttu:binding->member", source(holders.get("relations").get("holder")));
    }

    @Test
    public void aBindingGrantsOnlyRolesHomedAtItsTypeOrInsideItWithinItsTrustBoundary() {
        AuthzModel model = generator.systemModel(systemServices());

        assertEquals(List.of("project_role"), directTypes(type(model, "project_role_binding"), "role"));
        assertEquals(List.of("application_role", "project_role"), directTypes(type(model, "application_role_binding"), "role"));
        // an organization grants none of a tenant's roles, and the system none of an organization's
        assertEquals(List.of("application_role", "organization_role", "project_role"),
                     directTypes(type(model, "organization_role_binding"), "role"));
        assertEquals(List.of("system_role", "vm_node_role"), directTypes(type(model, "system_role_binding"), "role"));
        assertEquals(List.of("tenant_role"), directTypes(type(model, "tenant_role_binding"), "role"));
        assertTrue(model.grantable("project.editor", "organization"));
        assertFalse(model.grantable(AuthzConstants.ORGANIZATION_ADMIN_ROLE, "project"));
        assertFalse(model.grantable("project.editor", "system"));
        assertFalse(model.grantable("tenant.admin", "organization"));
        assertEquals(Set.of("application", "organization", "project"), model.grantableOn("project", "organization"));
        assertEquals(Set.of(), model.grantableOn(AuthzConstants.SYSTEM_TYPE, "organization"));
        assertEquals(Set.of("organization", "project"), model.catalog("organization").keySet());
    }

    // The kernel types, and each resource type beside its role and binding types
    private static Set<String> withRoleTypes(String... resourceTypes) {
        Set<String> ret = new TreeSet<>(Set.of("user", "group", "role_holders"));
        for (String type : resourceTypes) {
            ret.addAll(Set.of(type, AuthzNameUtil.roleType(type), AuthzNameUtil.roleBindingType(type)));
        }
        return ret;
    }

    private static Set<String> applicationTypes() {
        Set<String> ret = withRoleTypes("application", "entity_definition", "tenant");
        ret.addAll(Set.of("tenant_definition", "tenant_definition_role_binding", "role_part"));
        return ret;
    }

    @Test
    public void aResolvedCheckAddsEveryPermissionItsResolverMayRequire() {
        FunctionDefinition runQuery = new FunctionDefinition().setName("runQuery");
        runQuery.setDecorators(List.of(new AuthzCheckC3Decorator()
                                               .setResourceType("report")
                                               .setResourceId("{id}")
                                               .setPermissionResource("report")
                                               .setPermissionResolver("statement")
                                               .setPossiblePermissions(List.of(new AuthzPermissionChoice("can_read", "the query reads rows"),
                                                                               new AuthzPermissionChoice("can_delete", "the query is a DELETE")))));
        AuthzModel model = generator.systemModel(List.of(service("ReportService", "report", "organization", runQuery)));

        assertEquals(Set.of("can_read", "can_delete"), model.permissions().get("report"));
    }

    @Test
    public void catalogListsTheShortPermissionsOfEachType() {
        AuthzModel model = generator.systemModel(systemServices());

        assertEquals(Map.of("project", Set.of("can_delete", "can_deploy", "can_edit", "can_read"),
                            "vm_node", Set.of("can_register_node", "can_report", "can_read"),
                            "organization", Set.of("can_read_members", "can_manage_members"),
                            "system", Set.of("can_read_cluster", "can_manage_machines")),
                     model.permissions());
    }

    @Test
    public void parentsNameTheTypeContainingEachType() {
        AuthzModel model = generator.systemModel(systemServices());

        assertEquals("application", model.parents().get("project"));
        assertEquals("organization", model.parents().get("application"));
        assertEquals("system", model.parents().get("organization"));
        assertEquals("system", model.parents().get("vm_node"));
        assertFalse(model.parents().containsKey("system"));
    }

    @Test
    public void organizationViewerReadsTheApplicationsAndProjectsOfTheOrganization() {
        AuthzModel model = generator.systemModel(List.of(
                service("MemberService", "organization", null,
                        function("findMembers", "organization", "organization", "can_read_members")),
                service("ApplicationService", "application", "organization",
                        function("findById", "application", "application", "can_read")),
                service("ProjectService", "project", "application",
                        function("findById", "project", "project", "can_read"))));

        assertEquals(Set.of("organization_can_read_members", "application_can_read", "project_can_read"),
                     model.roles().get("organization.viewer"));
    }

    @Test
    public void builtInRolesFollowTheTypesAndTheTree() {
        AuthzModel model = generator.systemModel(systemServices());

        assertEquals(Set.of("project_can_read"), model.roles().get("project.viewer"));
        assertEquals(Set.of("project_can_read", "project_can_edit", "project_can_deploy"), model.roles().get("project.editor"));
        assertEquals(Set.of("project_can_read", "project_can_edit", "project_can_deploy", "project_can_delete"), model.roles().get("project.admin"));
        // the admin of a container holds everything inside it and its own, the developer everything but the container's own
        assertEquals(Set.of("project_can_read", "project_can_edit", "project_can_deploy", "project_can_delete",
                            "organization_can_read_members", "organization_can_manage_members"),
                     model.roles().get(AuthzConstants.ORGANIZATION_ADMIN_ROLE));
        assertEquals(model.roles().get("project.admin"), model.roles().get("application.admin"));
        assertEquals(model.roles().get("project.admin"), model.roles().get(AuthzConstants.APPLICATION_DEVELOPER_ROLE));
        // a permission named can_read_<something> only reads, so the viewer holds it
        assertEquals(Set.of("organization_can_read_members"), model.roles().get("organization.viewer"));
        // deciding who may act, as managing members or machines does, is an administrator's, never an editor's
        assertEquals(Set.of("organization_can_read_members"), model.roles().get("organization.editor"));
        assertEquals(Set.of("system_can_read_cluster"), model.roles().get("system.editor"));
        // a type with no reading permission has no viewer, and a role bundling nothing is not a role
        assertFalse(model.roles().containsKey("tenant.viewer"));
        assertFalse(model.roles().containsKey("tenant.admin"));
    }

    @Test
    public void aPermissionImplyingAnAdministratorsOneIsNoEditorsOrMaintainers() {
        AuthzModel model = generator.systemModel(List.of(
                service("ProjectService", "project", "application",
                        function("findById", "project", "project", "can_read"),
                        function("deleteById", "project", "project", "can_delete"),
                        function("purge", "project", "project", "can_purge", "can_archive"),
                        function("archive", "project", "project", "can_archive", "can_delete"),
                        function("share", "project", "project", "can_share", "can_manage_access"),
                        function("grant", "project", "project", "can_manage_access")),
                service("ClusterService", "system", null,
                        function("getClusterInfo", "system", "system", "can_read_cluster"),
                        function("createMachine", "system", "system", "can_manage_machines"),
                        function("rotateMachines", "system", "system", "can_rotate_machines", "can_manage_machines"))));

        // can_purge deletes through can_archive, and can_share manages access, so an editor holding either would hold
        // what only an administrator may
        assertEquals(Set.of("project_can_read"), model.roles().get("project.editor"));
        assertTrue(model.roles().get("project.admin").containsAll(Set.of("project_can_purge", "project_can_archive", "project_can_share")));
        assertEquals(Set.of("system_can_read_cluster", "project_can_read"), model.roles().get(AuthzConstants.SYSTEM_MAINTAINER_ROLE));
    }

    @Test
    public void declaredRolesBundleTheirTypesPermissions() {
        AuthzModel model = generator.systemModel(systemServices());

        assertEquals(Set.of("vm_node_can_register_node"), model.roles().get("vm_node.registrar"));
        assertEquals(Set.of("vm_node_can_report", "vm_node_can_read"), model.roles().get("vm_node.agent"));
        // the built-in roles of the type stand beside the declared ones
        assertEquals(Set.of("vm_node_can_read"), model.roles().get("vm_node.viewer"));
    }

    @Test
    public void theSystemsStaffRolesSpanEverythingOnIt() {
        AuthzModel model = generator.systemModel(systemServices());

        // the administrator holds everything in the model
        Set<String> everything = new TreeSet<>();
        model.permissions().forEach((type, permissions) -> permissions.forEach(permission -> everything.add(AuthzUtil.permissionName(type, permission))));
        assertEquals(everything, model.roles().get(AuthzConstants.SYSTEM_ADMIN_ROLE));
        // the maintainer holds the system's own permissions but those deciding who may act, and reads everything on it
        assertEquals(Set.of("system_can_read_cluster", "organization_can_read_members", "project_can_read", "vm_node_can_read"),
                     model.roles().get(AuthzConstants.SYSTEM_MAINTAINER_ROLE));
        // support reads the system and everything on it
        assertEquals(Set.of("system_can_read_cluster", "organization_can_read_members", "project_can_read", "vm_node_can_read"),
                     model.roles().get(AuthzConstants.SYSTEM_SUPPORT_ROLE));
        assertFalse(model.roles().containsKey("application.maintainer"));
    }

    @Test
    public void aServicePermissionHeldByMoreRolesThanACheckNamesFails() {
        // the type's viewer, editor and admin hold its reading permission beside the declared roles
        List<AuthzRoleDeclaration> most = new ArrayList<>();
        for (int i = 0; i < AuthzModel.MAX_ROLES_HOLDING_SERVICE_PERMISSION - 3; i++) {
            most.add(role("report.r" + i, "can_read"));
        }
        List<AuthzRoleDeclaration> oneMore = new ArrayList<>(most);
        oneMore.add(role("report.extra", "can_read"));

        AuthzModel allowed = generator.applicationModel(List.of(), List.of(
                service("ReportService", "report", "tenant", most, function("findById", "report", "report", "can_read"))));
        // contracts stored with more roles still generate their model, and a registration requires fewer
        AuthzModel refused = generator.applicationModel(List.of(), List.of(
                service("ReportService", "report", "tenant", oneMore, function("findById", "report", "report", "can_read"))));

        allowed.requireCheckableServicePermissions();
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, refused::requireCheckableServicePermissions);
        assertEquals(AuthzModel.MAX_ROLES_HOLDING_SERVICE_PERMISSION, allowed.rolesHolding("report_can_read").size());
        assertTrue(e.getMessage().contains("'report_can_read' is held by 99 roles"), e.getMessage());
    }

    @Test
    public void aDeclaredRoleBundlingAPermissionNoFunctionRequiresFails() {
        List<ServiceDefinition> services = List.of(service("VmNodeService", "vm_node", "system",
                                                           List.of(role("vm_node.registrar", "can_fly")),
                                                           function("register", "system", "vm_node", "can_register_node")));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> generator.systemModel(services));

        assertTrue(e.getMessage().contains("can_fly"), e.getMessage());
    }

    @Test
    public void aDeclaredTypeTheModelDefinesItselfFails() {
        for (String fixed : List.of("user", "group", "tenant_definition")) {
            List<ServiceDefinition> services = List.of(service("FixedService", fixed, "system",
                                                               function("findById", fixed, fixed, "can_read")));

            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> generator.systemModel(services));

            assertTrue(e.getMessage().contains("'" + fixed + "' is one the model defines itself"), e.getMessage());
        }
    }

    @Test
    public void aDeclaredRoleTheModelAlreadyDefinesFails() {
        List<ServiceDefinition> services = List.of(service("VmNodeService", "vm_node", "system",
                                                           List.of(role("vm_node.editor", "can_register_node")),
                                                           function("register", "system", "vm_node", "can_register_node")));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> generator.systemModel(services));

        assertTrue(e.getMessage().contains("vm_node.editor"), e.getMessage());
    }

    @Test
    public void twoServicesDeclaringOneRoleMustAgreeOnIt() {
        List<ServiceDefinition> agreeing = List.of(service("VmNodeService", "vm_node", "system",
                                                           List.of(role("vm_node.registrar", "can_register_node")),
                                                           function("register", "system", "vm_node", "can_register_node")),
                                                   service("VmNodeAdminService", "vm_node", "system",
                                                           List.of(role("vm_node.registrar", "can_register_node"))));
        List<ServiceDefinition> disagreeing = List.of(agreeing.getFirst(),
                                                      service("VmNodeAdminService", "vm_node", "system",
                                                              List.of(role("vm_node.registrar", "can_register_node", "can_read")),
                                                              function("findById", "vm_node", "vm_node", "can_read")));

        assertEquals(Set.of("vm_node_can_register_node"), generator.systemModel(agreeing).roles().get("vm_node.registrar"));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> generator.systemModel(disagreeing));
        assertTrue(e.getMessage().contains("VmNodeAdminService"), e.getMessage());
    }

    @Test
    public void hashIdentifiesTheDefinition() {
        AuthzModel model = generator.systemModel(systemServices());
        AuthzModel same = generator.systemModel(systemServices());
        AuthzModel other = generator.systemModel(List.of(systemServices().getFirst()));

        assertEquals(model.hash(), same.hash());
        assertEquals(32, model.hash().length());
        assertNotEquals(model.hash(), other.hash());
    }

    @Test
    public void applicationModelRootsAtTheApplicationWithTheFixedEntityTypes() {
        AuthzModel model = generator.applicationModel(List.of(entitiesRepository()), List.of());

        assertEquals(applicationTypes(), typeNames(model));
        assertFalse(type(model, "application").get("relations").has("organization"));
        assertEquals(List.of("user", "group#member", "tenant#member"), directTypes(type(model, "tenant_role_binding"), "member"));
        assertEquals(List.of("user", "group#member"), directTypes(type(model, "group"), "member"));
        // the application grants every role of its store, a tenant all but the application's, a definition within a
        // tenant only the definition's
        assertEquals(List.of("application_role", "entity_definition_role", "tenant_role"),
                     directTypes(type(model, "application_role_binding"), "role"));
        assertEquals(List.of("entity_definition_role", "tenant_role"), directTypes(type(model, "tenant_role_binding"), "role"));
        assertEquals(List.of("entity_definition_role"), directTypes(type(model, "tenant_definition_role_binding"), "role"));
        assertEquals(List.of("tenant_definition_role_binding"), directTypes(type(model, "tenant_definition"), "role_binding"));
        assertEquals("role_held", type(model, "tenant_definition").get("metadata").get("relations").get("role_binding")
                                                                   .get("directly_related_user_types").get(0).get("condition").asString());
        assertTrue(directTypes(type(model, "role_holders"), "binding").contains("tenant_definition_role_binding"));
        assertFalse(model.grantable("application.admin", "tenant"));
        // the application is placed in its own store by a wildcard tuple, and a definition under it is placed through it
        assertEquals(List.of("user:*"), directTypes(type(model, "application"), "placed"));
        assertEquals(List.of("application"), directTypes(type(model, "entity_definition"), "application"));
        assertEquals("ttu:application->placed", source(type(model, "entity_definition").get("relations").get("placed")));
        assertEquals(List.of("ttu:role_binding->entity_definition_can_edit", "ttu:application->entity_definition_can_edit"),
                     children(type(model, "entity_definition"), "entity_definition_can_edit", "union"));
        assertEquals(Set.of("can_delete", "can_edit", "can_read"), model.permissions().get("entity_definition"));
        // the tenant and the application carry the rows' permissions, so a grant on either reaches every definition
        assertEquals(List.of("ttu:role_binding->entity_definition_can_read", "ttu:application->entity_definition_can_read"),
                     children(type(model, "tenant"), "entity_definition_can_read", "union"));
        assertEquals("ttu:role_binding->entity_definition_can_read",
                     source(type(model, "application").get("relations").get("entity_definition_can_read")));
        // a definition within a tenant is reached from a binding on it, from the definition, and from the tenant
        // for a definition placed in the application
        JsonNode pair = type(model, "tenant_definition");
        assertEquals(List.of("entity_definition"), directTypes(pair, "definition"));
        assertEquals(List.of("tenant"), directTypes(pair, "tenant"));
        assertEquals("ttu:definition->placed", source(pair.get("relations").get("placed")));
        assertEquals(List.of("ttu:role_binding->entity_definition_can_read",
                             "ttu:definition->entity_definition_can_read", "intersection:[ttu:tenant->entity_definition_can_read, computed:placed]"),
                     children(pair, "entity_definition_can_read", "union"));
        // the rows' permissions are the repository's, each standing alone, and a role bundles one for every
        // definition, or for the definitions its parts name
        JsonNode part = type(model, "role_part");
        for (String permission : List.of("entity_definition_can_read", "entity_definition_can_edit", "entity_definition_can_delete")) {
            for (String role : List.of("entity_definition_role", "tenant_role", "application_role")) {
                assertEquals(List.of("direct", "ttu:part->" + permission), children(type(model, role), permission, "union"), role + " " + permission);
                JsonNode admitted = type(model, role).get("metadata").get("relations").get(permission).get("directly_related_user_types");
                assertEquals(List.of("user:*"), directTypes(type(model, role), permission));
                assertFalse(admitted.get(0).has("condition"));
            }
            assertEquals("direct", source(part.get("relations").get(permission)));
            assertEquals(List.of("user:*"), directTypes(part, permission));
            assertEquals("for_definition", part.get("metadata").get("relations").get(permission).get("directly_related_user_types").get(0).get("condition").asString());
        }
        // a role holds a part under the condition that picks the one part a checked definition falls in
        for (String role : List.of("entity_definition_role", "tenant_role", "application_role")) {
            assertEquals(List.of("role_part"), directTypes(type(model, role), "part"));
            assertEquals("in_part", type(model, role).get("metadata").get("relations").get("part").get("directly_related_user_types").get(0).get("condition").asString());
        }
        assertEquals("definition in definitions", model.definition().get("conditions").get("for_definition").get("expression").asString());
        assertEquals("TYPE_NAME_MAP", model.definition().get("conditions").get("for_definition").get("parameters").get("definitions").get("type_name").asString());
        assertEquals("definition_hash % parts == part", model.definition().get("conditions").get("in_part").get("expression").asString());
        assertEquals(Set.of("entity_definition_can_read"), model.roles().get("entity_definition.viewer"));
        assertEquals(Set.of("entity_definition_can_edit", "entity_definition_can_read"),
                     model.roles().get("entity_definition.editor"));
        assertFalse(model.roles().containsKey("tenant.admin"));
        assertTrue(model.roles().get("application.admin").contains("entity_definition_can_delete"));
        assertFalse(model.roles().containsKey("tenant_definition.viewer"));
    }

    @Test
    public void anApplicationModelCarriesTheSystemServicesDeclaredOnTheTenant() {
        List<ServiceDefinition> system = List.of(service("TenantMemberService", "tenant", "application",
                                                           function("findMembers", "tenant", "tenant", "can_read_members")),
                                                   service("ApplicationService", "application", "organization",
                                                           function("findById", "application", "application", "can_read")),
                                                   service("ProjectService", "project", "application",
                                                           function("findById", "project", "project", "can_read")),
                                                   entitiesRepository());
        AuthzModel model = generator.applicationModel(system, List.of());

        assertEquals(applicationTypes(), typeNames(model));
        assertEquals(Set.of("can_read_members"), model.permissions().get("tenant"));
        assertEquals(Set.of("can_delete", "can_edit", "can_read"), model.permissions().get("entity_definition"));
        assertFalse(model.permissions().containsKey("application"));
        assertEquals(Set.of("tenant_can_read_members"), model.roles().get("tenant.viewer"));
        // a tenant's administrator holds the tenant's own permissions and none of the rows'
        assertEquals(Set.of("tenant_can_read_members"), model.roles().get("tenant.admin"));
    }

    @Test
    public void anApplicationsServicesAddNothingToTheDefinitionOfItsModel() {
        List<ServiceDefinition> services = List.of(service("CatalogService", "catalog", "application",
                                                           function("findById", "catalog", "catalog", "can_read"),
                                                           function("deleteById", "catalog", "catalog", "can_delete"),
                                                           function("save", "catalog", "catalog", "can_edit")),
                                                   service("PriceService", "price", "catalog",
                                                           List.of(role("price.quoter", "can_quote")),
                                                           function("findById", "price", "price", "can_read"),
                                                           function("quote", "price", "price", "can_quote", "can_read")));
        AuthzModel without = generator.applicationModel(List.of(entitiesRepository()), List.of());
        AuthzModel model = generator.applicationModel(List.of(entitiesRepository()), services);

        // the engine's model is the same with the services as without them, so registering one writes no version
        assertEquals(without.definition(), model.definition());
        assertEquals(without.hash(), model.hash());
        assertEquals(applicationTypes(), typeNames(model));

        // a service's permission is held with the ones it implies, by name
        assertEquals(Map.of("catalog_can_read", Set.of("catalog_can_read"),
                            "catalog_can_edit", Set.of("catalog_can_edit", "catalog_can_read"),
                            "catalog_can_delete", Set.of("catalog_can_delete", "catalog_can_edit", "catalog_can_read"),
                            "price_can_read", Set.of("price_can_read"),
                            "price_can_quote", Set.of("price_can_quote", "price_can_read")),
                     model.servicePermissions());
        assertEquals(new RolePermissions(Set.of("entity_definition_can_read"), Map.of(), Set.of("price_can_quote", "price_can_read")),
                     model.bundle(Set.of("entity_definition_can_read", "price_can_quote")));

        // the catalog, the roles and where they are granted follow the services as before
        assertEquals(Set.of("can_delete", "can_edit", "can_read"), model.permissions().get("catalog"));
        assertEquals("catalog", model.parents().get("price"));
        assertEquals(Set.of("catalog_can_read"), model.roles().get("catalog.viewer"));
        assertEquals(Set.of("catalog_can_delete", "catalog_can_edit", "catalog_can_read", "price_can_quote", "price_can_read"),
                     model.roles().get("catalog.admin"));
        assertEquals(Set.of("price_can_quote"), model.roles().get("price.quoter"));
        assertTrue(model.grantable("price.viewer", "tenant"));
        assertTrue(model.grantable("price.viewer", "application"));
        assertEquals(Set.of("application", "tenant"), model.grantableOn("price", "application"));
        assertTrue(model.catalog("tenant").get("price").contains("price_can_quote"));
        // the application's administrator holds every permission of every service, named or not
        assertTrue(model.roles().get("application.admin").contains("service_permission"));
        assertFalse(model.roles().get("application.admin").contains("catalog_can_read"));
    }

    @Test
    public void theApplicationAndItsTenantsCarryThePermissionOfEveryService() {
        AuthzModel model = generator.applicationModel(List.of(entitiesRepository()), List.of());

        assertEquals("ttu:role_binding->service_permission", source(type(model, "application").get("relations").get("service_permission")));
        assertEquals(List.of("ttu:role_binding->service_permission", "ttu:application->service_permission"),
                     children(type(model, "tenant"), "service_permission", "union"));
        assertFalse(type(model, "entity_definition").get("relations").has("service_permission"));
        // a role of the tenant or of the application holds it for every service or for the ones its parts name
        for (String roleType : List.of("tenant_role", "application_role")) {
            assertEquals(List.of("direct", "ttu:part->service_permission"), children(type(model, roleType), "service_permission", "union"));
        }
        assertFalse(type(model, "entity_definition_role").get("relations").has("service_permission"));
        assertEquals("for_definition", type(model, "role_part").get("metadata").get("relations").get("service_permission")
                                                               .get("directly_related_user_types").get(0).get("condition").asString());
    }

    @Test
    public void aServicePermissionNamedAsThePermissionOfEveryServiceFails() {
        List<ServiceDefinition> services = List.of(service("TicketService", "service", "tenant",
                                                           function("allow", "service", "service", "permission")));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                                                  () -> generator.applicationModel(List.of(entitiesRepository()), services));

        assertTrue(e.getMessage().contains("service_permission"));
    }

    @Test
    public void aServiceOnTheDefinitionTypeAddsItsPermissionsToTheSystemsDefinition() {
        ServiceDefinition entities = service("JsonEntitiesRepository", "entity_definition", "application",
                                             function("findById", "entity_definition", "entity_definition", "can_read"));
        List<ServiceDefinition> system = new ArrayList<>(systemServices());
        system.add(entities);
        AuthzModel model = generator.systemModel(system);

        assertTrue(type(model, "entity_definition").get("relations").has("entity_definition_can_read"));
        assertTrue(type(model, "organization").get("relations").has("entity_definition_can_read"));
        assertTrue(model.roles().get("entity_definition.viewer").contains("entity_definition_can_read"));
        // the system's definition keeps the derived ladder and names no definitions, so its model has no condition for one
        assertEquals(List.of("role_held"), List.copyOf(model.definition().get("conditions").propertyNames()));
    }

    @Test
    public void aParentNoServiceOrKernelDeclaresFails() {
        List<ServiceDefinition> services = List.of(service("WidgetService", "widget", "galaxy",
                                                           function("findById", "widget", "widget", "can_read")));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> generator.systemModel(services));

        assertTrue(e.getMessage().contains("galaxy"));
    }

    @Test
    public void aMissingParentHigherUpTheTreeFails() {
        List<ServiceDefinition> services = List.of(service("WidgetService", "widget", "gadget",
                                                           function("findById", "widget", "widget", "can_read")),
                                                   service("GadgetService", "gadget", "galaxy"));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> generator.systemModel(services));

        assertTrue(e.getMessage().contains("gadget") && e.getMessage().contains("galaxy"));
    }

    @Test
    public void aSecondParentForTheSameTypeFails() {
        List<ServiceDefinition> services = List.of(service("ProjectService", "project", "application"),
                                                   service("OtherProjectService", "project", "organization"));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> generator.systemModel(services));

        assertTrue(e.getMessage().contains("OtherProjectService"));
    }

    @Test
    public void aTypesParentIsTheOneAnyOfItsServicesNamesInEitherOrder() {
        ServiceDefinition parented = service("ProjectService", "project", "application",
                                             function("findById", "project", "project", "can_read"));
        ServiceDefinition bare = service("ProjectReportService", "project", null,
                                         function("report", "project", "project", "can_read_reports"));

        assertEquals("application", generator.systemModel(List.of(parented, bare)).parents().get("project"));
        assertEquals("application", generator.systemModel(List.of(bare, parented)).parents().get("project"));
    }

    @Test
    public void aServiceNamingAParentForARootOfTheKernelFails() {
        List<ServiceDefinition> services = List.of(service("ClusterService", "system", "organization"));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> generator.systemModel(services));

        assertTrue(e.getMessage().contains("ClusterService"));
    }

    @Test
    public void aPermissionNamedAsARelationTheModelDefinesFails() {
        // role_binding is the relation a resource holds its bindings under
        List<ServiceDefinition> services = List.of(service("RoleService", "role", "application",
                                                           function("findBinding", "role", "role", "binding")));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> generator.systemModel(services));

        assertTrue(e.getMessage().contains("role_binding"));
    }

    @Test
    public void aRoleTypeHasARelationForThePermissionsOfItsHomeAndOfTheTypesInsideIt() {
        AuthzModel model = generator.systemModel(systemServices());

        assertTrue(model.hasRelation("project_role", "project_can_edit"));
        assertTrue(model.hasRelation("organization_role", "project_can_edit"));
        assertFalse(model.hasRelation("project_role", "organization_can_read_members"));
        assertFalse(model.hasRelation("report_role", "project_can_edit"));
    }

    @Test
    public void aPermissionOfAnUndeclaredTypeFails() {
        List<ServiceDefinition> services = List.of(service("ProjectService", "project", "application",
                                                           function("audit", "project", "ledger", "can_read")));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> generator.systemModel(services));

        assertTrue(e.getMessage().contains("ledger"));
    }

    @Test
    public void twoTypesPermissionsOfOneModelNameFail() {
        List<ServiceDefinition> services = List.of(service("FleetService", "fleet", "application",
                                                           function("findReport", "fleet", "fleet", "report_can_read")),
                                                   service("FleetReportService", "fleet_report", "application",
                                                           function("findById", "fleet_report", "fleet_report", "can_read")));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> generator.systemModel(services));

        assertTrue(e.getMessage().contains("fleet_report_can_read"));
    }

    @Test
    public void aReadingPermissionImplyingMoreThanReadingFails() {
        List<ServiceDefinition> services = List.of(service("ProjectService", "project", "application",
                                                           function("findById", "project", "project", "can_read"),
                                                           function("findMembers", "project", "project", "can_read_members", "can_manage_members"),
                                                           function("addMember", "project", "project", "can_manage_members")));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> generator.systemModel(services));

        assertTrue(e.getMessage().contains("project_can_read_members"));
        assertTrue(e.getMessage().contains("can_manage_members"));
    }

    @Test
    public void aPermissionNameLongerThanARelationAllowsFails() {
        List<ServiceDefinition> services = List.of(service("LongService", "a_very_long_resource_type_name_indeed", "application",
                                                           function("audit", "a_very_long_resource_type_name_indeed",
                                                                    "a_very_long_resource_type_name_indeed", "can_do_something_long")));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> generator.systemModel(services));

        assertTrue(e.getMessage().contains("50"));
    }

    @Test
    public void aServiceNamesTheTypesItDecidesTheParentOfItsOwnAndThePermissionsItRequires() {
        FunctionDefinition runQuery = new FunctionDefinition().setName("runQuery");
        runQuery.setDecorators(List.of(new AuthzCheckC3Decorator()
                                               .setResourceType("report")
                                               .setResourceId("{id}")
                                               .setPermissionResource("report")
                                               .setPermissionResolver("statement")
                                               .setPossiblePermissions(List.of(new AuthzPermissionChoice("can_read", "the query reads rows"),
                                                                               new AuthzPermissionChoice("can_delete", "the query is a DELETE")))));
        FunctionDefinition ping = new FunctionDefinition().setName("ping");
        ping.setDecorators(List.of(new AuthzCheckC3Decorator().setUnchecked(true)));
        ServiceDefinition reports = service("ReportService", "report", "tenant", runQuery, ping,
                                            function("chart", "chart", "chart", "can_draw"));

        assertEquals(new ServiceModelNames(Set.of("chart", "report"), "tenant", Set.of("chart_can_draw", "report_can_delete", "report_can_read")),
                     generator.namesOf(reports));
        assertEquals(Set.of("chart", "report", "tenant"), generator.namesOf(reports).named());
    }

    @Test
    public void aStoreHoldsTheRolesOfTheTypesItPlacesAndACheckNamesTheRolesOfAService() {
        AuthzModel model = generator.applicationModel(List.of(entitiesRepository()), catalogAndPrices());

        // the engine has a role type for the types the store places alone, and the tenant has no permission of
        // its own here, so no role
        assertEquals(Set.of("application", "entity_definition"),
                     model.storedRoles().keySet().stream().map(AuthzNameUtil::roleHome).collect(Collectors.toSet()));
        assertFalse(model.storedRoles().containsKey("price.viewer"));
        // a role holds a permission it bundles and every one a bundled permission implies, an ancestor's
        // administrator among them
        assertEquals(Set.of("catalog.admin", "price.admin", "price.editor", "price.quoter", "price.viewer"), model.rolesHolding("price_can_read"));
        assertEquals(Set.of("catalog.admin", "price.admin", "price.editor", "price.quoter"), model.rolesHolding("price_can_quote"));
        assertEquals(Set.of("catalog.admin"), model.rolesHolding("catalog_can_delete"));
        assertEquals(Set.of(), model.rolesHolding("invoice_can_send"));
        // the same roles by each permission of one type, which is all a check of the type's services needs
        Map<String, Set<String>> ofPrices = model.rolesHoldingEach("price");
        assertTrue(ofPrices.keySet().containsAll(Set.of("price_can_read", "price_can_quote")), ofPrices.toString());
        assertTrue(ofPrices.keySet().stream().allMatch(permission -> permission.startsWith("price_")), ofPrices.toString());
        ofPrices.forEach((permission, roles) -> assertEquals(model.rolesHolding(permission), roles, permission));
        assertEquals(Map.of(), model.rolesHoldingEach("invoice"));
        // the system's model holds every role
        AuthzModel system = generator.systemModel(systemServices());
        assertEquals(system.roles(), system.storedRoles());
    }

    @Test
    public void aModelOfTheServicesDecidingATypeAnswersForItAsTheWholeModelDoes() {
        List<ServiceDefinition> all = new ArrayList<>(catalogAndPrices());
        all.add(service("InvoiceService", "invoice", "tenant",
                        List.of(role("invoice.sender", "can_send")),
                        function("send", "invoice", "invoice", "can_send")));
        AuthzModel whole = generator.applicationModel(List.of(entitiesRepository()), all);
        AuthzModel partial = generator.applicationModel(List.of(entitiesRepository()), catalogAndPrices());

        assertEquals(whole.definition(), partial.definition());
        assertEquals(whole.storedRoles(), partial.storedRoles());
        for (String permission : List.of("catalog_can_read", "catalog_can_delete", "price_can_read", "price_can_quote")) {
            assertEquals(whole.rolesHolding(permission), partial.rolesHolding(permission), permission);
            assertEquals(whole.servicePermissions().get(permission), partial.servicePermissions().get(permission), permission);
        }
        for (String role : List.of("catalog.viewer", "catalog.editor", "catalog.admin", "price.viewer", "price.editor", "price.admin", "price.quoter")) {
            assertEquals(whole.roles().get(role), partial.roles().get(role), role);
            assertEquals(whole.grantableOn(AuthzNameUtil.roleHome(role), "application"), partial.grantableOn(AuthzNameUtil.roleHome(role), "application"), role);
        }
        assertEquals(whole.catalog("tenant").get("price"), partial.catalog("tenant").get("price"));
        assertFalse(partial.roles().containsKey("invoice.sender"));
    }

    @Test
    public void aRoleOfADefinitionIsGrantableOnItsRowsWithinATenant() {
        AuthzModel model = generator.applicationModel(List.of(entitiesRepository()), List.of());

        assertTrue(model.grantable("entity_definition.viewer", "tenant_definition"));
        assertEquals(Set.of("application", "entity_definition", "tenant", "tenant_definition"),
                     model.grantableOn("entity_definition", "application"));
        // a role of the tenant reaches a definition's rows within it through a grant on the tenant
        assertEquals(Set.of("application", "tenant"), model.grantableOn("tenant", "application"));
    }

    @Test
    public void aServiceTypeWithNoParentIsCarriedByTheApplication() {
        List<ServiceDefinition> services = List.of(service("ReportService", "report", null,
                                                           List.of(role("report.auditor", "can_audit")),
                                                           function("findById", "report", "report", "can_read"),
                                                           function("audit", "report", "report", "can_audit")),
                                                   service("SectionService", "section", "report",
                                                           function("findById", "section", "section", "can_read")));
        AuthzModel without = generator.applicationModel(List.of(entitiesRepository()), List.of());
        AuthzModel model = generator.applicationModel(List.of(entitiesRepository()), services);

        assertEquals(without.definition(), model.definition());
        assertFalse(model.parents().containsKey("report"));
        for (String role : List.of("report.viewer", "report.admin", "report.auditor", "section.viewer")) {
            assertTrue(model.grantable(role, "application"), role);
            assertTrue(model.grantable(role, "tenant"), role);
            assertEquals(Set.of("application", "tenant"), model.grantableOn(AuthzNameUtil.roleHome(role), "application"), role);
            assertTrue(model.builtInRoles("application").stream().anyMatch(builtIn -> builtIn.id().equals(role)), role);
        }
        assertEquals(Set.of("report.admin", "section.admin", "section.editor", "section.viewer"), model.rolesHolding("section_can_read"));
    }

    // a catalog under the application, and its prices inside it with a role of their own
    private static List<ServiceDefinition> catalogAndPrices() {
        return List.of(service("CatalogService", "catalog", "application",
                               function("findById", "catalog", "catalog", "can_read"),
                               function("deleteById", "catalog", "catalog", "can_delete"),
                               function("save", "catalog", "catalog", "can_edit")),
                       service("PriceService", "price", "catalog",
                               List.of(role("price.quoter", "can_quote")),
                               function("findById", "price", "price", "can_read"),
                               function("quote", "price", "price", "can_quote", "can_read")));
    }

}
