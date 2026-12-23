package org.kinotic.test.tests.core.authz;

import io.vertx.core.Future;
import org.junit.jupiter.api.Test;
import org.kinotic.app.api.services.ApplicationServiceDirectory;
import org.kinotic.authz.api.model.AuthzNameUtil;
import org.kinotic.authz.api.model.AccessExplanation;
import org.kinotic.authz.api.model.Grant;
import org.kinotic.authz.api.model.Resource;
import org.kinotic.authz.api.model.RoleDefinition;
import org.kinotic.authz.api.model.RolePermissions;
import org.kinotic.authz.api.model.Subject;
import org.kinotic.authz.api.model.SubjectType;
import org.kinotic.authz.api.services.AuthzStoreService;
import org.kinotic.authz.api.services.RelationshipService;
import org.kinotic.authz.api.services.RolePermissionsService;
import org.kinotic.core.api.directory.ServiceDirectory;
import org.kinotic.core.api.directory.ServiceDirectoryEntry;
import org.kinotic.core.api.security.Participant;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.domain.api.model.security.identity.MachineType;
import org.kinotic.domain.api.model.security.identity.MachineParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.ApplicationParticipantIdentity;
import org.kinotic.domain.api.model.security.participant.DefaultOrganizationParticipant;
import org.kinotic.domain.api.repositories.AuthzStoreRepository;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.api.utils.AuthzGraphUtil;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.domain.api.repositories.ServiceDirectoryEntryRepository;
import org.kinotic.domain.internal.api.model.ServiceDirectoryRecord;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.kinotic.idl.api.schema.AnyC3Type;
import org.kinotic.idl.api.schema.FunctionDefinition;
import org.kinotic.idl.api.schema.ServiceDefinition;
import org.kinotic.idl.api.schema.StringC3Type;
import org.kinotic.idl.api.schema.decorators.AuthzCheckC3Decorator;
import org.kinotic.idl.api.schema.decorators.AuthzResourceC3Decorator;
import org.kinotic.idl.api.schema.decorators.AuthzRoleDeclaration;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.kinotic.idl.api.utils.AuthzUtil;
import org.kinotic.management.api.services.ApplicationService;
import org.kinotic.management.api.services.security.ApplicationAccessService;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies an application's own service is checked as the system's are: a runtime of the organization is
 * refused the directory service until granted the runtime role on the application, then registers a declared
 * service in the application's zone, which the directory stores for the application with its checks derived;
 * the application has the service's roles from its registration, with its store left as it was; and an end user is
 * refused the service until granted the type's viewer role on its tenant, admitted after, and refused the
 * function needing the declared permission until granted the declared role. A service published in no
 * namespace is in its zone's namespace, addressed by its name in the zone as the runtime serves it. A service
 * outside the application's zone, one of an application the organization has none of, and one whose definition
 * does not derive are refused.
 */
@SpringBootTest
public class ServiceDirectoryServiceTests extends KinoticTestBase {

    private static final String DIRECTORY_SERVICE = DomainUtil.APP_API_ZONE + "~" + ApplicationServiceDirectory.class.getName();
    private static final String ZONE = DomainUtil.applicationZone(TEST_ORG_ID, TEST_APP_ID);
    private static final String NAMESPACE = "com.acme.reports";
    private static final String VERSION = "1.0.0";

    @Autowired
    private ApplicationServiceDirectory directoryService;

    @Autowired
    private ApplicationAccessService access;

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private ParticipantIdentityService identityService;

    @Autowired
    private RelationshipService relationships;

    @Autowired
    private RolePermissionsService rolePermissions;

    @Autowired
    private ServiceDirectory serviceDirectory;

    @Autowired
    private AuthzStoreRepository stores;

    @Autowired
    private CrudServiceTemplate crudServiceTemplate;

    @Autowired
    private ServiceDirectoryEntryRepository entries;

    @Test
    public void aRuntimeRegistersAServiceWhoseRolesHoldAtOnceAndTheGatewayChecksAgainst() throws Exception {
        await(runAsOrganization(() -> applicationService.createApplicationIfNotExist(TEST_APP_ID, "Sample application", null)));
        MachineParticipantIdentity runtime = runtime();
        Participant runtimeCaller = machine(runtime.getId());
        // a type of its own per run, so the store is seen taking the service up
        String type = "report" + suffix();
        String name = "ReportService" + suffix();
        String service = ZONE + "~" + NAMESPACE + "." + name;
        ServiceDirectoryEntry entry = entry(TEST_APP_ID, ZONE, reports(name, type));

        // the gateway refuses a runtime the application has not granted the role to
        assertRefused(DIRECTORY_SERVICE, "register", runtimeCaller, List.of(entry),
                      AuthzUtil.permissionName(AuthzConstants.APPLICATION_TYPE, AuthzConstants.CAN_REGISTER_SERVICES) + " on application:" + AuthzGraphUtil.authzApplicationId(TEST_ORG_ID, TEST_APP_ID));
        await(relationships.bind(AuthzStoreService.SYSTEM, AuthzConstants.APPLICATION_RUNTIME_ROLE,
                                 AuthzNameUtil.object(AuthzConstants.USER_TYPE, runtime.getId()), AuthzNameUtil.object(AuthzConstants.APPLICATION_TYPE, AuthzGraphUtil.authzApplicationId(TEST_ORG_ID, TEST_APP_ID))));
        assertTrue(awaitUntil(() -> admitted(DIRECTORY_SERVICE, "register", runtimeCaller, List.of(entry))), "the runtime was never admitted");

        String store = AuthzGraphUtil.authzApplicationId(TEST_ORG_ID, TEST_APP_ID);
        long generation = await(stores.findById(store)).getState().getGeneration();
        await(runAs(runtimeCaller, () -> directoryService.register(entry)));

        // stored for the application, with the checks derived as a Java interface's would be
        ServiceDirectoryEntry stored = await(serviceDirectory.findEntry(service));
        assertNotNull(stored, "the service never reached the directory");
        assertEquals(TEST_ORG_ID, stored.getOrganizationId());
        assertEquals(TEST_APP_ID, stored.getApplicationId());
        assertEquals(ZONE, stored.getZone());
        assertEquals(VERSION, stored.getVersion());
        assertTrue(stored.isAdvertised());
        AuthzCheckC3Decorator generate = stored.getServiceDefinition().getFunctions().stream()
                                              .filter(function -> function.getName().equals("generate"))
                                              .findFirst().orElseThrow()
                                              .findDecorator(AuthzCheckC3Decorator.class);
        assertEquals("tenant:{@tenantId}", generate.getResourceType() + ":" + generate.getResourceId());
        assertEquals(type + "_can_generate", generate.getPermissionResource() + "_" + generate.getPermission());
        // the application has the roles of the service from its registration, a viewer of its type and the role it
        // declares, which its store holds nothing of and is not reconciled for
        assertTrue(roleIds().containsAll(List.of(AuthzNameUtil.roleId(type, AuthzConstants.VIEWER), type + ".generator")));
        assertEquals(new RolePermissions(Set.of()), await(rolePermissions.findRolePermissions(store, type + ".generator")));
        assertEquals(generation, await(stores.findById(store)).getState().getGeneration());
        RoleDefinition generator = await(runAsOrganization(() -> access.findRoles(TEST_APP_ID))).stream()
                                                                                              .filter(role -> role.id().equals(type + ".generator"))
                                                                                              .findFirst().orElseThrow();
        assertEquals(Set.of(type + "_can_generate"), generator.permissions());

        // an end user is refused until granted, and the declared permission needs the declared role
        String tenantId = createTenant(TEST_APP_ID);
        ApplicationParticipantIdentity bob = endUser(tenantId);
        Participant caller = applicationParticipant(tenantId, bob.getId());
        Subject subject = new Subject(SubjectType.USER, bob.getId());
        Resource tenant = new Resource(AuthzConstants.TENANT_TYPE, tenantId);
        assertRefused(service, "findReports", caller, List.of(), type + "_can_read on tenant:" + tenantId);
        await(runAsOrganization(() -> access.grant(TEST_APP_ID, subject, AuthzNameUtil.roleId(type, AuthzConstants.VIEWER), tenant)));
        assertTrue(awaitUntil(() -> admitted(service, "findReports", caller, List.of())), "the viewer was never admitted");
        assertRefused(service, "generate", caller, List.of("q3"), type + "_can_generate");
        await(runAsOrganization(() -> access.grant(TEST_APP_ID, subject, type + ".generator", tenant)));
        assertTrue(awaitUntil(() -> admitted(service, "generate", caller, List.of("q3"))), "the generator was never admitted");
        // an unchecked function passes on the zone
        authorize(service, "ping", caller, List.of());

        // what the directory service refuses
        assertInstanceOf(IllegalArgumentException.class, failure(runtimeCaller, () -> directoryService.register(entry(TEST_APP_ID, "app.other.crm", reports(name, type)))));
        assertInstanceOf(IllegalArgumentException.class, failure(runtimeCaller, () -> directoryService.register(entry("no-such-app", DomainUtil.applicationZone(TEST_ORG_ID, "no-such-app"), reports(name, type)))));
        ServiceDefinition underived = reports(name, type);
        underived.addFunction(function("render", null, "reportId"));
        assertInstanceOf(IllegalStateException.class, failure(runtimeCaller, () -> directoryService.register(entry(TEST_APP_ID, ZONE, underived))));
        // a declaration the derivation accepts but no model can be generated from: the role bundles a permission
        // no function requires once generate is served unchecked
        ServiceDefinition ungenerable = reports(name, type, false);
        ungenerable.findDecorator(AuthzResourceC3Decorator.class)
                   .setRoles(List.of(new AuthzRoleDeclaration().setId(type + ".generator").setPermissions(List.of("can_generate"))));
        assertInstanceOf(IllegalArgumentException.class, failure(runtimeCaller, () -> directoryService.register(entry(TEST_APP_ID, ZONE, ungenerable))));
        // a permission held by more roles than a check of it can name to the engine
        ServiceDefinition overheld = reports(name, type);
        List<AuthzRoleDeclaration> declared = new ArrayList<>(overheld.findDecorator(AuthzResourceC3Decorator.class).getRoles());
        for (int i = 0; i < 100; i++) {
            declared.add(new AuthzRoleDeclaration().setId(type + ".r" + i).setPermissions(List.of("can_generate")));
        }
        overheld.findDecorator(AuthzResourceC3Decorator.class).setRoles(declared);
        Throwable refused = failure(runtimeCaller, () -> directoryService.register(entry(TEST_APP_ID, ZONE, overheld)));
        assertInstanceOf(IllegalArgumentException.class, refused);
        assertTrue(refused.getMessage().contains("_can_generate' is held by"), refused.getMessage());
        // the service stays registered as it was, generate checked
        ServiceDefinition kept = await(serviceDirectory.findEntry(service)).getServiceDefinition();
        assertEquals("can_generate", kept.getFunctions().stream().filter(f -> f.getName().equals("generate")).findFirst().orElseThrow()
                                         .findDecorator(AuthzCheckC3Decorator.class).getPermission());
    }

    @Test
    public void theRolesOfAServiceTypeWithNoParentAreGrantedOnTheApplication() throws Exception {
        await(runAsOrganization(() -> applicationService.createApplicationIfNotExist(TEST_APP_ID, "Sample application", null)));
        MachineParticipantIdentity runtime = runtime();
        Participant runtimeCaller = machine(runtime.getId());
        String type = "ledger" + suffix();
        String name = "LedgerService" + suffix();
        String service = ZONE + "~" + NAMESPACE + "." + name;
        // a root type: its service names no parent, so each function names the resource of the type it acts on
        ServiceDefinition definition = new ServiceDefinition().setNamespace(NAMESPACE).setName(name);
        definition.setDecorators(List.of(new AuthzResourceC3Decorator()
                                                 .setResourceType(type)
                                                 .setRoles(List.of(new AuthzRoleDeclaration().setId(type + ".generator").setPermissions(List.of("can_generate"))))));
        definition.addFunction(function("findReport", new AuthzCheckC3Decorator().setPermission(AuthzConstants.CAN_READ).setResourceType(type).setResourceId("{name}"), "name"));
        definition.addFunction(function("generate", new AuthzCheckC3Decorator().setPermission("can_generate").setResourceType(type).setResourceId("{name}"), "name"));
        ServiceDirectoryEntry entry = entry(TEST_APP_ID, ZONE, definition);
        await(relationships.bind(AuthzStoreService.SYSTEM, AuthzConstants.APPLICATION_RUNTIME_ROLE,
                                 AuthzNameUtil.object(AuthzConstants.USER_TYPE, runtime.getId()), AuthzNameUtil.object(AuthzConstants.APPLICATION_TYPE, AuthzGraphUtil.authzApplicationId(TEST_ORG_ID, TEST_APP_ID))));
        assertTrue(awaitUntil(() -> admitted(DIRECTORY_SERVICE, "register", runtimeCaller, List.of(entry))), "the runtime was never admitted");
        await(runAs(runtimeCaller, () -> directoryService.register(entry)));

        // the application lists the type's roles, the built-in ones and the one its service declares, each granted
        // on a tenant or on the whole application
        String viewer = AuthzNameUtil.roleId(type, AuthzConstants.VIEWER);
        Map<String, Set<String>> grantableOn = new HashMap<>();
        for (RoleDefinition role : await(runAsOrganization(() -> access.findRoles(TEST_APP_ID)))) {
            grantableOn.put(role.id(), role.grantableOn());
        }
        for (String role : List.of(viewer, AuthzNameUtil.roleId(type, AuthzConstants.ADMIN), type + ".generator")) {
            assertEquals(Set.of(AuthzConstants.APPLICATION_TYPE, AuthzConstants.TENANT_TYPE), grantableOn.get(role), role);
        }

        // a grant made on the application reaches the user in its tenant
        String tenantId = createTenant(TEST_APP_ID);
        ApplicationParticipantIdentity bob = endUser(tenantId);
        Participant caller = applicationParticipant(tenantId, bob.getId());
        Subject subject = new Subject(SubjectType.USER, bob.getId());
        Resource application = new Resource(AuthzConstants.APPLICATION_TYPE, TEST_APP_ID);
        assertRefused(service, "findReport", caller, List.of("q3"), type + "_can_read on tenant:" + tenantId);
        Grant viewing = await(runAsOrganization(() -> access.grant(TEST_APP_ID, subject, viewer, application)));
        assertTrue(awaitUntil(() -> admitted(service, "findReport", caller, List.of("q3"))), "the viewer granted on the application was never admitted");
        assertRefused(service, "generate", caller, List.of("q3"), type + "_can_generate");
        Grant generating = await(runAsOrganization(() -> access.grant(TEST_APP_ID, subject, type + ".generator", application)));
        assertTrue(awaitUntil(() -> admitted(service, "generate", caller, List.of("q3"))), "the generator granted on the application was never admitted");
        AccessExplanation explained = await(runAsOrganization(() -> access.explain(TEST_APP_ID, subject, type + "_can_read",
                                                                                   new Resource(AuthzConstants.TENANT_TYPE, tenantId))));
        assertTrue(explained.allowed());
        assertEquals(List.of(viewing), explained.through());
        // the application is shared with the other tests, which read the grants made on it
        await(runAsOrganization(() -> access.revoke(TEST_APP_ID, application, viewing.id())));
        await(runAsOrganization(() -> access.revoke(TEST_APP_ID, application, generating.id())));
    }

    private static ServiceDirectoryEntry entry(String applicationId, String zone, ServiceDefinition definition) {
        return new ServiceDirectoryEntry()
                .setApplicationId(applicationId)
                .setZone(zone)
                .setVersion(VERSION)
                .setAdvertised(true)
                .setServiceDefinition(definition);
    }

    @Test
    public void aContractWrittenAgainUnderTheSameVersionIsCheckedAsItIsNow() throws Exception {
        await(runAsOrganization(() -> applicationService.createApplicationIfNotExist(TEST_APP_ID, "Sample application", null)));
        MachineParticipantIdentity runtime = runtime();
        Participant runtimeCaller = machine(runtime.getId());
        await(relationships.bind(AuthzStoreService.SYSTEM, AuthzConstants.APPLICATION_RUNTIME_ROLE,
                                 AuthzNameUtil.object(AuthzConstants.USER_TYPE, runtime.getId()), AuthzNameUtil.object(AuthzConstants.APPLICATION_TYPE, AuthzGraphUtil.authzApplicationId(TEST_ORG_ID, TEST_APP_ID))));
        String type = "report" + suffix();
        String name = "ReportService" + suffix();
        String service = ZONE + "~" + NAMESPACE + "." + name;
        assertTrue(awaitUntil(() -> admitted(DIRECTORY_SERVICE, "register", runtimeCaller, List.of(entry(TEST_APP_ID, ZONE, reports(name, type))))),
                   "the runtime was never admitted");
        await(runAs(runtimeCaller, () -> directoryService.register(entry(TEST_APP_ID, ZONE, reports(name, type)))));
        String tenantId = "tenant-" + suffix();
        ApplicationParticipantIdentity bob = endUser(tenantId);
        Participant caller = applicationParticipant(tenantId, bob.getId());
        // the authorizer reads the contract and keeps it: generate is checked
        assertRefused(service, "generate", caller, List.of("q1"), type + "_can_generate on tenant:" + tenantId);

        // the runtime registers the service again at the same version, serving generate unchecked
        await(runAs(runtimeCaller, () -> directoryService.register(entry(TEST_APP_ID, ZONE, reports(name, type, false)))));
        assertTrue(awaitUntil(() -> admitted(service, "generate", caller, List.of("q1"))), "the contract written again was checked as before");
    }

    @Test
    public void aContractStoredWithoutTheNamesOfItsModelIsRegisteredAgain() throws Exception {
        await(runAsOrganization(() -> applicationService.createApplicationIfNotExist(TEST_APP_ID, "Sample application", null)));
        MachineParticipantIdentity runtime = runtime();
        Participant runtimeCaller = machine(runtime.getId());
        await(relationships.bind(AuthzStoreService.SYSTEM, AuthzConstants.APPLICATION_RUNTIME_ROLE,
                                 AuthzNameUtil.object(AuthzConstants.USER_TYPE, runtime.getId()), AuthzNameUtil.object(AuthzConstants.APPLICATION_TYPE, AuthzGraphUtil.authzApplicationId(TEST_ORG_ID, TEST_APP_ID))));
        String type = "report" + suffix();
        String name = "ReportService" + suffix();
        String service = ZONE + "~" + NAMESPACE + "." + name;
        ServiceDirectoryEntry entry = entry(TEST_APP_ID, ZONE, reports(name, type));
        assertTrue(awaitUntil(() -> admitted(DIRECTORY_SERVICE, "register", runtimeCaller, List.of(entry))), "the runtime was never admitted");
        await(runAs(runtimeCaller, () -> directoryService.register(entry)));
        // the entry as a version that derived no model from a contract stored it
        await(crudServiceTemplate.scriptedUpdateSync("kinotic_service_directory", await(serviceDirectory.findEntry(service)).getId(),
                                                     "ctx._source.remove('authzTypes'); ctx._source.remove('authzParent'); ctx._source.remove('authzPermissions'); ctx._source.contractHash = 'stored-before'",
                                                     Map.of()));

        await(runAs(runtimeCaller, () -> directoryService.register(entry)));

        String tenantId = "tenant-" + suffix();
        Participant caller = applicationParticipant(tenantId, endUser(tenantId).getId());
        assertRefused(service, "generate", caller, List.of("q1"), type + "_can_generate on tenant:" + tenantId);
    }

    @Test
    public void aServiceDeployedBeforeServicesDeclaredAuthorizationIsServedUncheckedUntilItsContractDeclares() throws Exception {
        await(runAsOrganization(() -> applicationService.createApplicationIfNotExist(TEST_APP_ID, "Sample application", null)));
        MachineParticipantIdentity runtime = runtime();
        Participant runtimeCaller = machine(runtime.getId());
        await(relationships.bind(AuthzStoreService.SYSTEM, AuthzConstants.APPLICATION_RUNTIME_ROLE,
                                 AuthzNameUtil.object(AuthzConstants.USER_TYPE, runtime.getId()), AuthzNameUtil.object(AuthzConstants.APPLICATION_TYPE, AuthzGraphUtil.authzApplicationId(TEST_ORG_ID, TEST_APP_ID))));
        String type = "report" + suffix();
        String name = "ReportService" + suffix();
        String service = ZONE + "~" + NAMESPACE + "." + name;
        // the entry as a version that checked no call stored it, marked as the migration marks the ones it finds
        ServiceDirectoryRecord deployed = new ServiceDirectoryRecord().setUncheckedUntilDeclared(true);
        deployed.setId(service)
                .setServiceAddress("srv://" + service)
                .setOrganizationId(TEST_ORG_ID)
                .setApplicationId(TEST_APP_ID)
                .setNamespace(NAMESPACE)
                .setName(name)
                .setVersion(VERSION)
                .setZone(ZONE)
                .setAdvertised(true)
                .setServiceDefinition(undeclared(name));
        await(entries.saveSync(deployed));
        String tenantId = "tenant-" + suffix();
        Participant caller = applicationParticipant(tenantId, endUser(tenantId).getId());

        // a caller holding no role is served, as it was before
        authorize(service, "generate", caller, List.of("q1"));

        // its runtime restarts and registers the definition it was deployed with, which leaves the entry as it is
        ServiceDirectoryEntry asDeployed = entry(TEST_APP_ID, ZONE, undeclared(name));
        assertTrue(awaitUntil(() -> admitted(DIRECTORY_SERVICE, "register", runtimeCaller, List.of(asDeployed))), "the runtime was never admitted");
        await(runAs(runtimeCaller, () -> directoryService.register(asDeployed)));
        assertTrue(await(entries.isUncheckedUntilDeclared(service)));
        authorize(service, "generate", caller, List.of("q1"));
        // a service that was not deployed before is refused a definition declaring nothing
        assertInstanceOf(IllegalStateException.class,
                         failure(runtimeCaller, () -> directoryService.register(entry(TEST_APP_ID, ZONE, undeclared("New" + name)))));

        // the project's next sync registers a definition that declares, and the service is checked from then on
        await(runAs(runtimeCaller, () -> directoryService.register(entry(TEST_APP_ID, ZONE, reports(name, type)))));
        assertFalse(await(entries.isUncheckedUntilDeclared(service)));
        assertTrue(awaitUntil(() -> !admitted(service, "generate", caller, List.of("q1"))), "the service was still served unchecked once it declared");
        assertRefused(service, "generate", caller, List.of("q1"), type + "_can_generate on tenant:" + tenantId);
        assertInstanceOf(IllegalStateException.class,
                         failure(runtimeCaller, () -> directoryService.register(entry(TEST_APP_ID, ZONE, undeclared(name)))));
    }

    @Test
    public void aServicePublishedInNoNamespaceIsInItsZonesNamespace() throws Exception {
        await(runAsOrganization(() -> applicationService.createApplicationIfNotExist(TEST_APP_ID, "Sample application", null)));
        MachineParticipantIdentity runtime = runtime();
        Participant runtimeCaller = machine(runtime.getId());
        await(relationships.bind(AuthzStoreService.SYSTEM, AuthzConstants.APPLICATION_RUNTIME_ROLE,
                                 AuthzNameUtil.object(AuthzConstants.USER_TYPE, runtime.getId()), AuthzNameUtil.object(AuthzConstants.APPLICATION_TYPE, AuthzGraphUtil.authzApplicationId(TEST_ORG_ID, TEST_APP_ID))));
        String type = "report" + suffix();
        String name = "ReportService" + suffix();
        // the address @Publish() serves at: the zone and the name, no namespace between them
        String service = ZONE + "~" + name;
        ServiceDefinition definition = reports(name, type);
        definition.setNamespace(null);
        ServiceDirectoryEntry entry = entry(TEST_APP_ID, ZONE, definition);
        assertTrue(awaitUntil(() -> admitted(DIRECTORY_SERVICE, "register", runtimeCaller, List.of(entry))), "the runtime was never admitted");

        await(runAs(runtimeCaller, () -> directoryService.register(entry)));

        ServiceDirectoryEntry stored = await(serviceDirectory.findEntry(service));
        assertNotNull(stored, "the service was not stored at the address it is served at");
        assertEquals(ZONE + "." + name, stored.getServiceDefinition().getQualifiedName());
        // the gateway finds the contract at the address and checks the declared permission
        String tenantId = "tenant-" + suffix();
        Participant caller = applicationParticipant(tenantId, endUser(tenantId).getId());
        assertRefused(service, "generate", caller, List.of("q1"), type + "_can_generate on tenant:" + tenantId);
    }

    private static ServiceDefinition reports(String name, String type) {
        return reports(name, type, true);
    }

    // The reports service of the given type: generate checked for the declared permission and the role bundling it,
    // or served unchecked with no role, as a role may bundle only a permission a function requires
    private static ServiceDefinition reports(String name, String type, boolean generateChecked) {
        AuthzResourceC3Decorator resource = new AuthzResourceC3Decorator()
                .setResourceType(type)
                .setParent(AuthzConstants.TENANT_TYPE)
                .setRoles(generateChecked
                                  ? List.of(new AuthzRoleDeclaration().setId(type + ".generator").setPermissions(List.of("can_generate")))
                                  : List.of());
        ServiceDefinition ret = new ServiceDefinition().setNamespace(NAMESPACE).setName(name);
        ret.setDecorators(List.of(resource));
        ret.addFunction(function("findReports", null));
        ret.addFunction(function("generate", generateChecked
                ? new AuthzCheckC3Decorator().setPermission("can_generate").setResourceType(AuthzConstants.TENANT_TYPE)
                : new AuthzCheckC3Decorator().setUnchecked(true), "name"));
        ret.addFunction(function("ping", new AuthzCheckC3Decorator().setUnchecked(true)));
        return ret;
    }

    // The reports service as a project that declared no authorization generated it
    private static ServiceDefinition undeclared(String name) {
        ServiceDefinition ret = new ServiceDefinition().setNamespace(NAMESPACE).setName(name);
        ret.addFunction(function("findReports", null));
        ret.addFunction(function("generate", null, "name"));
        return ret;
    }

    private static FunctionDefinition function(String name, AuthzCheckC3Decorator check, String... parameters) {
        FunctionDefinition ret = new FunctionDefinition().setName(name).setReturnType(new AnyC3Type());
        for (String parameter : parameters) {
            ret.addParameter(parameter, new StringC3Type());
        }
        if (check != null) {
            ret.setDecorators(List.of(check));
        }
        return ret;
    }

    private Set<String> roleIds() throws Exception {
        Set<String> ret = new HashSet<>();
        for (RoleDefinition role : await(runAsOrganization(() -> access.findRoles(TEST_APP_ID)))) {
            ret.add(role.id());
        }
        return ret;
    }

    private MachineParticipantIdentity runtime() throws Exception {
        MachineParticipantIdentity machine = new MachineParticipantIdentity();
        machine.setMachineType(MachineType.APP_RUNTIME)
               .setOrganizationId(TEST_ORG_ID)
               .setDisplayName("runtime " + suffix());
        return await(identityService.createMachine(machine)).machine();
    }

    private ApplicationParticipantIdentity endUser(String tenantId) throws Exception {
        ApplicationParticipantIdentity user = new ApplicationParticipantIdentity();
        user.setEmail("directory-user-" + suffix() + "@kinotic.test");
        user.setDisplayName("Directory User");
        user.setOrganizationId(TEST_ORG_ID);
        user.setApplicationId(TEST_APP_ID);
        user.setTenantId(tenantId);
        return await(identityService.createUser(user, "Directory-1"));
    }

    private static Participant machine(String id) {
        return new DefaultOrganizationParticipant(id, TEST_ORG_ID,
                                                  Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY, ParticipantConstants.PARTICIPANT_TYPE_MACHINE),
                                                  List.of());
    }

    private Throwable failure(Participant caller, Supplier<Future<?>> call) {
        return assertThrows(ExecutionException.class, () -> await(runAs(caller, call::get))).getCause();
    }
}
