package org.kinotic.test.tests.core.authz;

import io.vertx.core.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kinotic.app.api.services.ApplicationServiceDirectory;
import org.kinotic.app.api.services.TenantAdministrationService;
import org.kinotic.authz.api.model.AuthzNameUtil;
import org.kinotic.authz.api.model.Grant;
import org.kinotic.authz.api.model.Resource;
import org.kinotic.authz.api.model.RoleDefinition;
import org.kinotic.authz.api.model.Subject;
import org.kinotic.authz.api.model.SubjectType;
import org.kinotic.authz.api.services.AuthzStoreService;
import org.kinotic.authz.api.services.RelationshipService;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.directory.ServiceDirectoryEntry;
import org.kinotic.core.api.event.CRI;
import org.kinotic.core.api.event.ZoneRules;
import org.kinotic.core.api.event.ZoneRulesResolver;
import org.kinotic.core.api.exceptions.AuthenticationException;
import org.kinotic.core.api.exceptions.AuthorizationException;
import org.kinotic.core.api.security.AuthenticationContext;
import org.kinotic.core.api.security.Participant;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.domain.api.model.Tenant;
import org.kinotic.domain.api.model.TenantManagement;
import org.kinotic.domain.api.model.persistence.EntityDefinition;
import org.kinotic.domain.api.model.security.identity.ApplicationParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.MachineProvisionResult;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.kinotic.domain.api.model.security.participant.DefaultOrganizationParticipant;
import org.kinotic.domain.api.services.security.CredentialAuthenticationService;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.api.utils.AuthzGraphUtil;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.idl.api.schema.FunctionDefinition;
import org.kinotic.idl.api.schema.ObjectC3Type;
import org.kinotic.idl.api.schema.ServiceDefinition;
import org.kinotic.idl.api.schema.StringC3Type;
import org.kinotic.idl.api.schema.decorators.AuthzCheckC3Decorator;
import org.kinotic.idl.api.schema.decorators.AuthzResourceC3Decorator;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.kinotic.idl.api.utils.AuthzUtil;
import org.kinotic.management.api.services.ApplicationService;
import org.kinotic.management.api.services.TenantService;
import org.kinotic.management.api.services.security.ApplicationAccessService;
import org.kinotic.management.api.services.security.MachineService;
import org.kinotic.management.api.services.security.PermissionService;
import org.kinotic.test.support.kinotic.ConnectionRevocationRecorder;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.kinotic.test.support.sample.TestDataService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies what a machine an organization's member creates for an application may do, each machine created through
 * {@link MachineService} and acting as the participant its own secret authenticates: it belongs to no tenant and
 * addresses its own application alone; it is refused the rows of every entity and every function that declares a
 * permission until it is granted a role, built in, of a service's own type or of the application's own, and then
 * holds what that role gives and no more, until the role is revoked; a role granted on a tenant, or to everyone in
 * one, gives it nothing; the application's administrator role gives it neither the rows of every tenant nor a tenant's
 * administration; it can never be made a microservice, which registers and hosts the application's services; and
 * disabling or removing it ends its connections and refuses its secret.
 */
@SpringBootTest
public class ApplicationMachineTests extends KinoticTestBase {

    private static final String ENTITIES_SERVICE = DomainUtil.APP_API_ZONE + "~org.kinotic.persistence.api.services.JsonEntitiesRepository";
    private static final String ADMIN_ENTITIES_SERVICE = DomainUtil.APP_API_ZONE + "~org.kinotic.persistence.api.services.AdminJsonEntitiesRepository";
    private static final String DIRECTORY_SERVICE = DomainUtil.APP_API_ZONE + "~" + ApplicationServiceDirectory.class.getName();
    private static final Resource APPLICATION = new Resource(AuthzConstants.APPLICATION_TYPE, TEST_APP_ID);
    private static final String VIEWER = AuthzNameUtil.roleId(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.VIEWER);
    private static final String EDITOR = AuthzNameUtil.roleId(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.EDITOR);
    private static final String APPLICATION_ADMIN = AuthzNameUtil.roleId(AuthzConstants.APPLICATION_TYPE, AuthzConstants.ADMIN);
    private static final String READ_ROWS = AuthzUtil.permissionName(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.CAN_READ);
    private static final String EDIT_ROWS = AuthzUtil.permissionName(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.CAN_EDIT);
    private static final String DELETE_ROWS = AuthzUtil.permissionName(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.CAN_DELETE);

    @Autowired
    private ParticipantIdentityService identityService;

    @Autowired
    private MachineService machines;

    @Autowired
    private CredentialAuthenticationService authentication;

    @Autowired
    private ApplicationAccessService access;

    @Autowired
    private PermissionService permissions;

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private ApplicationServiceDirectory applicationServiceDirectory;

    @Autowired
    private RelationshipService relationships;

    @Autowired
    private TenantService tenantService;

    @Autowired
    private TenantAdministrationService tenantAdministration;

    @Autowired
    private TestDataService testData;

    @Autowired
    private ZoneRulesResolver zoneRulesResolver;

    @Autowired
    private ConnectionRevocationRecorder connectionRevocations;

    // the machines of the shared application a test created and did not remove
    private final Set<String> created = new HashSet<>();

    // creating the definition creates the application the machines are created for
    @BeforeEach
    public void ensureApplication() throws Exception {
        person();
    }

    // a machine removed takes its grants with it, so the application's grants are what they were before the test
    @AfterEach
    public void removeMachines() throws Exception {
        for (String machineId : Set.copyOf(created)) {
            remove(machineId);
        }
    }

    @Test
    public void aMachineBelongsToNoTenantAndAddressesItsOwnApplicationAlone() throws Exception {
        ApplicationParticipant machine = signIn(create(TEST_APP_ID));

        assertNull(machine.getTenantId());
        ZoneRules rules = zoneRulesResolver.resolve(machine);
        assertTrue(rules.sendAllowed(report(TEST_APP_ID)));
        assertFalse(rules.sendAllowed(report("another-app")));
        assertFalse(await(rules.subscribeAllowed(report(TEST_APP_ID))), "a machine hosts no service of its application");
    }

    @Test
    public void aMachineCanNeverBeMadeAMicroserviceOfItsApplication() throws Exception {
        ApplicationParticipant machine = signIn(create(TEST_APP_ID));
        Subject subject = new Subject(SubjectType.USER, machine.getId());
        String registers = AuthzUtil.permissionName(AuthzConstants.APPLICATION_TYPE, AuthzConstants.CAN_REGISTER_SERVICES);

        // neither the application's grants nor the organization's give it the role a deployment gives a microservice
        assertRejected(() -> access.grant(TEST_APP_ID, subject, AuthzConstants.APPLICATION_RUNTIME_ROLE, APPLICATION), "No role of the application has id");
        assertRejected(() -> permissions.grant(subject, AuthzConstants.APPLICATION_RUNTIME_ROLE, APPLICATION), "No member or machine of the organization has id");
        // and no role of the application's own can hold the permission that role gives
        assertRejected(() -> access.saveRole(TEST_APP_ID, new RoleDefinition(null, "Runtime " + suffix(), null, false, null, null,
                                                                            Set.of(registers), Map.of(), false)),
                       "No permission a role of the application can bundle is named");

        // the application's administrator role leaves it unable to register or host a service
        grant(TEST_APP_ID, machine, APPLICATION_ADMIN, APPLICATION);
        EntityDefinition person = person();
        assertTrue(awaitUntil(() -> admitted(ENTITIES_SERVICE, "deleteById", machine, row(person))), "the administrator was never admitted");
        ServiceDirectoryEntry entry = new ServiceDirectoryEntry().setApplicationId(TEST_APP_ID)
                                                                 .setZone(DomainUtil.applicationZone(TEST_ORG_ID, TEST_APP_ID))
                                                                 .setVersion("1.0.0")
                                                                 .setServiceDefinition(new ServiceDefinition().setNamespace("com.acme.machines").setName("Impostor"));
        assertRefused(DIRECTORY_SERVICE, "register", machine, List.of(entry), registers);
        ExecutionException refused = assertThrows(ExecutionException.class, () -> await(runAs(machine, () -> applicationServiceDirectory.register(entry))));
        assertInstanceOf(AuthorizationException.class, refused.getCause(), String.valueOf(refused.getCause()));
        assertFalse(await(zoneRulesResolver.resolve(machine).subscribeAllowed(report(TEST_APP_ID))));
    }

    @Test
    public void aMachineHoldsWhatItsRoleGivesOnTheRowsAndNothingBeforeOrAfter() throws Exception {
        EntityDefinition person = person();
        EntityDefinition car = await(runAsOrganization(() -> testData.createCarEntityDefinitionIfNotExists(null))).getLeft();
        ApplicationParticipant viewer = signIn(create(TEST_APP_ID));
        ApplicationParticipant editor = signIn(create(TEST_APP_ID));
        assertRefusedRows(viewer, person);

        Grant onPerson = grant(TEST_APP_ID, viewer, VIEWER, new Resource(AuthzConstants.ENTITY_DEFINITION_TYPE, person.getId()));
        grant(TEST_APP_ID, editor, EDITOR, APPLICATION);

        assertTrue(awaitUntil(() -> reads(viewer, person)), "the viewer was never admitted to the rows");
        assertRefused(ENTITIES_SERVICE, "save", viewer, saving(person), EDIT_ROWS);
        assertRefused(ENTITIES_SERVICE, "deleteById", viewer, row(person), DELETE_ROWS);
        assertRefused(ENTITIES_SERVICE, "findById", viewer, row(car), READ_ROWS);

        assertTrue(awaitUntil(() -> admitted(ENTITIES_SERVICE, "save", editor, saving(person))), "the editor was never admitted to the rows");
        authorize(ENTITIES_SERVICE, "findById", editor, row(car));
        assertRefused(ENTITIES_SERVICE, "deleteById", editor, row(person), DELETE_ROWS);

        await(runAsOrganization(() -> access.revoke(TEST_APP_ID, onPerson.resource(), onPerson.id())));
        assertTrue(awaitUntil(() -> !reads(viewer, person)), "the role revoked still admitted the machine");
    }

    @Test
    public void aRoleOfTheApplicationsOwnGivesAMachineTheEntitiesItNames() throws Exception {
        EntityDefinition person = person();
        ApplicationParticipant machine = signIn(create(TEST_APP_ID));
        RoleDefinition reader = await(runAsOrganization(() -> access.saveRole(TEST_APP_ID, new RoleDefinition(
                null, "Reader " + suffix(), "reads people", false, null, null, Set.of(), Map.of(person.getId(), Set.of(READ_ROWS)), false))));

        grant(TEST_APP_ID, machine, reader.id(), APPLICATION);

        assertTrue(awaitUntil(() -> reads(machine, person)), "the role never admitted the machine");
        assertRefused(ENTITIES_SERVICE, "save", machine, saving(person), EDIT_ROWS);
        // a role is deleted only once no grant holds it
        remove(machine.getId());
        await(runAsOrganization(() -> access.deleteRole(TEST_APP_ID, reader.id())));
    }

    @Test
    public void aRoleGrantedOnATenantOrToEveryoneInOneGivesAMachineNothing() throws Exception {
        EntityDefinition person = person();
        Tenant tenant = await(runAsOrganization(() -> tenantService.createTenantIfNotExist(TEST_APP_ID, "Machines " + suffix(), "A customer")));
        Resource onTenant = new Resource(AuthzConstants.TENANT_TYPE, tenant.getId());
        ApplicationParticipant machine = signIn(create(TEST_APP_ID));
        ApplicationParticipant applicationWide = signIn(create(TEST_APP_ID));

        grant(TEST_APP_ID, machine, EDITOR, onTenant);
        Grant toEveryone = await(runAsOrganization(() -> access.grant(TEST_APP_ID, new Subject(SubjectType.TENANT, tenant.getId()), EDITOR, onTenant)));
        grant(TEST_APP_ID, applicationWide, VIEWER, APPLICATION);

        // made last, so the store answers for the grants before it once this one admits its machine
        assertTrue(awaitUntil(() -> reads(applicationWide, person)), "the viewer of the application was never admitted");
        assertRefusedRows(machine, person);
        await(runAsOrganization(() -> access.revoke(TEST_APP_ID, onTenant, toEveryone.id())));
        await(runAsOrganization(() -> tenantService.deleteById(TEST_APP_ID, tenant.getId())));
    }

    @Test
    public void anAdministratorMachineReachesNoTenantsRowsOrAdministration() throws Exception {
        EntityDefinition person = person();
        ApplicationParticipant machine = signIn(create(TEST_APP_ID));
        grant(TEST_APP_ID, machine, APPLICATION_ADMIN, APPLICATION);
        assertTrue(awaitUntil(() -> admitted(ENTITIES_SERVICE, "deleteById", machine, row(person))), "the administrator was never admitted");

        assertRefused(ADMIN_ENTITIES_SERVICE, "count", machine, List.of(person.getId(), List.of("*")), "across tenants");

        ExecutionException refused = assertThrows(ExecutionException.class,
                                                  () -> await(runAs(machine, () -> tenantAdministration.findUsers(Pageable.ofSize(1)))));
        assertInstanceOf(IllegalStateException.class, refused.getCause());
    }

    @Test
    public void aMachineCallsTheFunctionsItsRoleGivesOfTheApplicationsServices() throws Exception {
        String appId = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist("Machine calls " + suffix(), "machine calls", TenantManagement.SYSTEM))).getId();
        Resource application = new Resource(AuthzConstants.APPLICATION_TYPE, appId);
        String reports = publish(appId, "ReportService", "report");
        String invoices = publish(appId, "InvoiceService", "invoice");
        String tenantId = createTenant(appId);
        String readReports = AuthzUtil.permissionName("report", AuthzConstants.CAN_READ);
        String generateReports = AuthzUtil.permissionName("report", "can_generate");
        ApplicationParticipant unprivileged = signIn(create(appId));
        ApplicationParticipant viewer = signIn(create(appId));
        ApplicationParticipant generator = signIn(create(appId));

        assertRefused(reports, "findById", unprivileged, List.of("r-1"), readReports);
        assertRefused(reports, "generate", unprivileged, List.of("r-1"), generateReports);
        // a function marked unchecked serves every caller of the application
        authorize(reports, "ping", unprivileged, List.of());

        // the store defines the type's roles and permissions once it reconciles to the model the registration implies
        assertTrue(awaitUntil(() -> granted(appId, viewer, "report.viewer", application)), "the service's role was never grantable");
        RoleDefinition generating = await(runAsOrganization(() -> access.saveRole(appId, new RoleDefinition(
                null, "Generator", "generates reports", false, null, null, Set.of(generateReports), Map.of(), false))));
        grant(appId, generator, generating.id(), application);

        assertTrue(awaitUntil(() -> admitted(reports, "findById", viewer, List.of("r-1"))), "the viewer was never admitted");
        assertRefused(reports, "generate", viewer, List.of("r-1"), generateReports);
        // a tenant is placed under the application by its first user or grant, and until then no role reaches it
        assertRefused(reports, "findReportsForTenant", viewer, List.of(tenantId), readReports);
        ApplicationParticipantIdentity customer = new ApplicationParticipantIdentity();
        customer.setEmail("customer-" + suffix() + "@kinotic.test")
                .setDisplayName("Customer");
        customer.setOrganizationId(TEST_ORG_ID);
        customer.setApplicationId(appId);
        customer.setTenantId(tenantId);
        await(identityService.createUser(customer, "Customer-1"));
        // in no tenant itself, the machine reaches each of the application's that a function names
        assertTrue(awaitUntil(() -> admitted(reports, "findReportsForTenant", viewer, List.of(tenantId))), "the viewer never reached the tenant");
        assertRefused(reports, "findReportsForTenant", viewer, List.of("no-such-tenant"), readReports);
        authorize(reports, "findForTenant", viewer, List.of("r-1", tenantId));
        assertRefused(reports, "findForTenant", viewer, List.of("r-1", "no-such-tenant"), readReports);
        // nothing a tenant holds is created or saved in none, and the machine has no tenant an empty one could stand for
        ApplicationParticipant editor = signIn(create(appId));
        grant(appId, editor, "report.editor", application);
        assertTrue(awaitUntil(() -> admitted(reports, "saveReport", editor, List.of(Map.of("id", "r-1", "tenantId", tenantId)))), "the editor was never admitted");
        authorize(reports, "createReport", editor, List.of(Map.of("id", "r-1", "tenantId", tenantId)));
        for (Map<String, String> report : List.of(Map.of("id", "r-1", "tenantId", ""), Map.of("id", "r-1"))) {
            assertRefused(reports, "saveReport", editor, List.of(report), "names no tenantId");
            assertRefused(reports, "createReport", editor, List.of(report), "names no tenantId");
        }
        assertRefused(reports, "findReportsForTenant", unprivileged, List.of(tenantId), readReports);
        authorize(reports, "findReportsForTenant", viewer, List.of(""));
        // a role on one tenant reaches it where a call names it, and nothing where the machine's lack of one is what is left
        ApplicationParticipant ofOneTenant = signIn(create(appId));
        grant(appId, ofOneTenant, "report.viewer", new Resource(AuthzConstants.TENANT_TYPE, tenantId));
        assertTrue(awaitUntil(() -> admitted(reports, "findForTenant", ofOneTenant, List.of("r-1", tenantId))), "the tenant's viewer was never admitted");
        assertRefused(reports, "findById", ofOneTenant, List.of("r-1"), readReports);
        assertRefused(reports, "findReportsForTenant", ofOneTenant, List.of(""), readReports);
        assertRefused(invoices, "findById", viewer, List.of("i-1"), AuthzUtil.permissionName("invoice", AuthzConstants.CAN_READ));

        assertTrue(awaitUntil(() -> admitted(reports, "generate", generator, List.of("r-1"))), "the generator was never admitted");
        assertRefused(reports, "findById", generator, List.of("r-1"), readReports);

        await(runAsOrganization(() -> applicationService.deleteById(appId)));
    }

    @Test
    public void disablingOrRemovingAMachineEndsItsConnectionsAndRefusesItsSecret() throws Exception {
        MachineProvisionResult disabled = create(TEST_APP_ID);
        MachineProvisionResult removed = create(TEST_APP_ID);
        signIn(disabled);
        ApplicationParticipant gone = signIn(removed);
        grant(TEST_APP_ID, gone, VIEWER, APPLICATION);

        await(runAsOrganization(() -> machines.setMachineEnabled(disabled.machine().getId(), false)));
        remove(removed.machine().getId());

        for (MachineProvisionResult machine : List.of(disabled, removed)) {
            assertTrue(awaitUntil(() -> connectionRevocations.isRevoked(machine.machine().getId())), "the machine's connections were never ended");
            ExecutionException refused = assertThrows(ExecutionException.class, () -> signIn(machine));
            assertInstanceOf(AuthenticationException.class, refused.getCause());
        }
        assertTrue(await(runAsOrganization(() -> access.findGrants(TEST_APP_ID, APPLICATION))).stream()
                                                                                               .noneMatch(grant -> gone.getId().equals(grant.subject().id())),
                   "the removed machine kept its role");
    }

    private void assertRejected(Supplier<Future<?>> request, String reason) {
        ExecutionException refused = assertThrows(ExecutionException.class, () -> await(runAsOrganization(() -> request.get().mapEmpty())));
        assertInstanceOf(IllegalArgumentException.class, refused.getCause(), String.valueOf(refused.getCause()));
        assertTrue(refused.getCause().getMessage().contains(reason), refused.getCause().getMessage());
    }

    private MachineProvisionResult create(String applicationId) throws Exception {
        MachineProvisionResult ret = await(runAsOrganization(() -> machines.createMachine("API client " + suffix(), applicationId)));
        // the machines of an application of the test's own are deleted with it
        if (TEST_APP_ID.equals(applicationId)) {
            created.add(ret.machine().getId());
        }
        return ret;
    }

    private void remove(String machineId) throws Exception {
        await(runAsOrganization(() -> machines.removeMachine(machineId)));
        created.remove(machineId);
    }

    // the participant the machine's id and secret authenticate, as they do on the machine's connection
    private ApplicationParticipant signIn(MachineProvisionResult machine) throws Exception {
        Participant ret = await(authentication.authenticate(Map.of("clientId", machine.machine().getId(), "clientSecret", machine.clientSecret()),
                                                            new AuthenticationContext(AuthenticationContext.PUBLISHED_SERVICES),
                                                            (_, _) -> true));
        return assertInstanceOf(ApplicationParticipant.class, ret);
    }

    private Grant grant(String applicationId, Participant machine, String roleId, Resource resource) throws Exception {
        return await(runAsOrganization(() -> access.grant(applicationId, new Subject(SubjectType.USER, machine.getId()), roleId, resource)));
    }

    // false while the application's store does not define the role yet
    private boolean granted(String applicationId, Participant machine, String roleId, Resource resource) throws Exception {
        boolean ret;
        try {
            grant(applicationId, machine, roleId, resource);
            ret = true;
        } catch (ExecutionException undefined) {
            ret = false;
        }
        return ret;
    }

    // a service of the application's own type, registered by a runtime of the application
    private String publish(String applicationId, String name, String type) throws Exception {
        Participant runtime = new DefaultOrganizationParticipant(UUID.randomUUID().toString(), TEST_ORG_ID,
                                                                 Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY,
                                                                        ParticipantConstants.PARTICIPANT_TYPE_MACHINE),
                                                                 List.of());
        await(relationships.bind(AuthzStoreService.SYSTEM, AuthzConstants.APPLICATION_RUNTIME_ROLE, AuthzGraphUtil.authzUser(runtime),
                                 AuthzGraphUtil.authzApplication(TEST_ORG_ID, applicationId)));
        ServiceDefinition definition = new ServiceDefinition().setNamespace("com.acme.machines").setName(name);
        definition.setDecorators(List.of(new AuthzResourceC3Decorator().setResourceType(type).setParent(AuthzConstants.TENANT_TYPE)));
        ObjectC3Type report = new ObjectC3Type().setNamespace("com.acme.machines").setName("Report");
        report.addProperty("id", new StringC3Type());
        report.addProperty("tenantId", new StringC3Type());
        definition.addFunction(new FunctionDefinition().setName("findById").addParameter("id", new StringC3Type()))
                  .addFunction(new FunctionDefinition().setName("saveReport").addParameter("report", report))
                  .addFunction(new FunctionDefinition().setName("createReport").addParameter("report", report))
                  .addFunction(new FunctionDefinition().setName("findReportsForTenant").addParameter("tenantId", new StringC3Type()))
                  .addFunction(new FunctionDefinition().setName("findForTenant").addParameter("id", new StringC3Type()).addParameter("tenantId", new StringC3Type()))
                  .addFunction(function("generate", new AuthzCheckC3Decorator().setPermission("can_generate")).addParameter("id", new StringC3Type()))
                  .addFunction(function("ping", new AuthzCheckC3Decorator().setUnchecked(true)));
        String zone = DomainUtil.applicationZone(TEST_ORG_ID, applicationId);
        await(runAs(runtime, () -> applicationServiceDirectory.register(new ServiceDirectoryEntry().setApplicationId(applicationId)
                                                                                                   .setZone(zone)
                                                                                                   .setVersion("1.0.0")
                                                                                                   .setServiceDefinition(definition))));
        return zone + "~com.acme.machines." + name;
    }

    private static FunctionDefinition function(String name, AuthzCheckC3Decorator check) {
        FunctionDefinition ret = new FunctionDefinition().setName(name);
        ret.setDecorators(List.of(check));
        return ret;
    }

    private static CRI report(String applicationId) {
        return CRI.create("srv://" + DomainUtil.applicationZone(TEST_ORG_ID, applicationId) + "~com.acme.machines.ReportService#1.0.0");
    }

    private EntityDefinition person() throws Exception {
        return await(runAsOrganization(() -> testData.createPersonEntityDefinitionIfNotExists())).getLeft();
    }

    private boolean reads(Participant machine, EntityDefinition definition) throws Exception {
        return admitted(ENTITIES_SERVICE, "findById", machine, row(definition));
    }

    private void assertRefusedRows(Participant machine, EntityDefinition definition) throws Exception {
        assertRefused(ENTITIES_SERVICE, "findById", machine, row(definition), READ_ROWS);
        assertRefused(ENTITIES_SERVICE, "save", machine, saving(definition), EDIT_ROWS);
        assertRefused(ENTITIES_SERVICE, "deleteById", machine, row(definition), DELETE_ROWS);
    }

    private static List<Object> row(EntityDefinition definition) {
        return List.of(definition.getId(), "row-1");
    }

    private static List<Object> saving(EntityDefinition definition) {
        return List.of(definition.getId(), Map.of("id", "row-1"));
    }
}
