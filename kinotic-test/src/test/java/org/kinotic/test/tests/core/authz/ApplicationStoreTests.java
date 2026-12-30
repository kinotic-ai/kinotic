package org.kinotic.test.tests.core.authz;

import io.vertx.core.Future;
import org.junit.jupiter.api.Test;
import org.kinotic.app.api.services.TenantAdministrationService;
import org.kinotic.authz.api.model.AccessExplanation;
import org.kinotic.authz.api.model.AuthzModel;
import org.kinotic.authz.api.model.AuthzNameUtil;
import org.kinotic.authz.api.model.Grant;
import org.kinotic.authz.api.model.RelationshipTuple;
import org.kinotic.authz.api.model.Resource;
import org.kinotic.authz.api.model.RoleDefinition;
import org.kinotic.authz.api.model.Subject;
import org.kinotic.authz.api.model.SubjectType;
import org.kinotic.authz.api.services.AuthzModelGenerator;
import org.kinotic.authz.api.services.AuthzStoreService;
import org.kinotic.authz.api.services.RelationshipService;
import org.kinotic.authz.api.services.RolePermissionsService;
import org.kinotic.app.api.services.ApplicationServiceDirectory;
import org.kinotic.core.api.directory.ServiceDirectory;
import org.kinotic.core.api.directory.ServiceDirectoryEntry;
import org.kinotic.core.api.security.Participant;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.core.api.crud.CursorPage;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.security.Group;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.model.AuthzStore;
import org.kinotic.domain.api.model.Tenant;
import org.kinotic.domain.api.model.TenantManagement;
import org.kinotic.domain.api.model.persistence.EntityDefinition;
import org.kinotic.domain.api.model.persistence.idl.decorators.MultiTenancyType;
import org.kinotic.domain.api.model.security.identity.ApplicationParticipantIdentity;
import org.kinotic.domain.api.model.security.participant.DefaultApplicationParticipant;
import org.kinotic.domain.api.model.security.participant.DefaultOrganizationParticipant;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.repositories.AuthzStoreRepository;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.api.utils.AuthzGraphUtil;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.idl.api.schema.FunctionDefinition;
import org.kinotic.idl.api.schema.AnyC3Type;
import org.kinotic.idl.api.schema.ArrayC3Type;
import org.kinotic.idl.api.schema.ObjectC3Type;
import org.kinotic.idl.api.schema.ServiceDefinition;
import org.kinotic.idl.api.schema.decorators.AuthzCheckC3Decorator;
import org.kinotic.idl.api.schema.StringC3Type;
import org.kinotic.idl.api.schema.decorators.AuthzResourceC3Decorator;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.kinotic.idl.api.utils.AuthzUtil;
import org.kinotic.management.api.services.ApplicationService;
import org.kinotic.management.api.services.EntityDefinitionService;
import org.kinotic.management.api.services.TenantService;
import org.kinotic.management.api.services.security.ApplicationAccessService;
import org.kinotic.management.api.services.security.PermissionService;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.kinotic.test.support.sample.TestDataService;
import org.junit.jupiter.api.function.Executable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import tools.jackson.databind.util.RawValue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies an application's authorization store from creation to deletion: the sample application's store runs
 * the fixed model, with the roles of a definition's rows, and holds each definition the application creates;
 * an end user is refused the rows of a definition until granted on the definition within its tenant, admitted
 * after, through the authorizer the gateway calls, refused another definition's rows and another tenant's, and
 * refused again once the grant is revoked, while a grant made on the definition reaches it in every tenant and
 * one made on the application reaches every definition; the organization's administrator manages the grants
 * through {@code ApplicationAccessService}, which refuses a grant on anything but the application, a tenant, a
 * definition the application holds or a definition within a tenant, and to anyone but the application's own
 * users, or to every user of one of its tenants with one grant, which a user created in the tenant later holds
 * too, or to the members of one of its groups with one grant; an application has a default group from the start,
 * which each of its users joins when created and holds the group's roles through within its own tenant until
 * taken out of it, and which cannot be deleted; a group of the application's own holds the application's users
 * alone, is kept apart from the organization's groups, and is deleted once no grant holds it; a user
 * reaches a resource of a type the application's own services declare through its grant on its
 * tenant; deleting an application deletes its store with everything in it; and an application created again under
 * the same id is placed in its store whatever model the store was left running.
 */
@SpringBootTest
public class ApplicationStoreTests extends KinoticTestBase {

    private static final String ENTITIES_SERVICE = DomainUtil.APP_API_ZONE + "~org.kinotic.persistence.api.services.JsonEntitiesRepository";
    private static final String ADMIN_ENTITIES_SERVICE = DomainUtil.APP_API_ZONE + "~org.kinotic.persistence.api.services.AdminJsonEntitiesRepository";
    private static final String TENANT_ADMINISTRATION = DomainUtil.APP_API_ZONE + "~" + TenantAdministrationService.class.getName();
    // what the refusal of a function acting on every tenant's rows says to a participant of an application
    private static final String ACROSS_TENANTS = "across tenants";

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private ApplicationAccessService access;

    @Autowired
    private PermissionService permissions;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ParticipantIdentityService identityService;

    @Autowired
    private RelationshipService relationships;

    @Autowired
    private RolePermissionsService rolePermissions;

    @Autowired
    private AuthzStoreService storeService;

    @Autowired
    private AuthzStoreRepository stores;

    @Autowired
    private TestDataService testData;

    @Autowired
    private ServiceDirectory directory;

    @Autowired
    private AuthzModelGenerator generator;

    @Autowired
    private TenantService tenantService;

    @Autowired
    private EntityDefinitionService entityDefinitionService;

    @Autowired
    private ApplicationServiceDirectory applicationServiceDirectory;

    @Test
    public void theStoreRunsTheFixedModelAndHoldsTheDefinitionsCreated() throws Exception {
        EntityDefinition person = await(runAsOrganization(() -> testData.createPersonEntityDefinitionIfNotExists())).getLeft();
        // a definition created now, so the store is seen taking it as it is created
        EntityDefinition car = await(runAsOrganization(() -> testData.createCarEntityDefinitionIfNotExists("Store" + suffix()))).getLeft();
        String store = AuthzGraphUtil.authzApplicationId(TEST_ORG_ID, TEST_APP_ID);

        AuthzStore record = await(stores.findById(store));
        assertEquals(TEST_ORG_ID, record.getOrganizationId());
        assertEquals(TEST_APP_ID, record.getApplicationId());
        assertTrue(awaitUntil(() -> await(stores.findById(store)).getState().isReconciled()), "the record never reconciled");
        // a reconciled record names the engine's ids of the store, which the servers read there
        AuthzStore reconciled = await(stores.findById(store));
        assertEquals(await(storeService.ensureStore(store)), reconciled.getEngineStoreId());
        assertNotNull(reconciled.getEngineModelId());

        // the roles of a definition's rows are the model's, whatever definitions the application holds
        Set<String> roles = roleIds();
        assertTrue(roles.containsAll(List.of(AuthzNameUtil.roleId(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.VIEWER),
                                             AuthzNameUtil.roleId(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.EDITOR),
                                             AuthzNameUtil.roleId(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.ADMIN),
                                             AuthzNameUtil.roleId(AuthzConstants.TENANT_TYPE, AuthzConstants.ADMIN), AuthzNameUtil.roleId(AuthzConstants.APPLICATION_TYPE, AuthzConstants.ADMIN))),
                   roles.toString());
        // a tenant's administrator decides who is in the tenant and what they hold, and holds none of the rows
        RoleDefinition tenantAdmin = role(AuthzNameUtil.roleId(AuthzConstants.TENANT_TYPE, AuthzConstants.ADMIN));
        assertTrue(tenantAdmin.builtIn());
        assertTrue(tenantAdmin.tenantAssignable());
        assertEquals(Set.of(AuthzUtil.permissionName(AuthzConstants.TENANT_TYPE, AuthzConstants.CAN_MANAGE_ACCESS),
                            AuthzUtil.permissionName(AuthzConstants.TENANT_TYPE, AuthzConstants.CAN_MANAGE_MEMBERS),
                            AuthzUtil.permissionName(AuthzConstants.TENANT_TYPE, AuthzConstants.CAN_READ_ACCESS),
                            AuthzUtil.permissionName(AuthzConstants.TENANT_TYPE, AuthzConstants.CAN_READ_MEMBERS)),
                     tenantAdmin.permissions());
        assertEquals(Set.of(AuthzConstants.APPLICATION_TYPE, AuthzConstants.TENANT_TYPE), tenantAdmin.grantableOn());
        // the application is placed in its own store, and each definition created is placed under it, which is what
        // lets a grant on the tenant reach the definition's rows there
        String application = AuthzNameUtil.object(AuthzConstants.APPLICATION_TYPE, store);
        assertTrue(await(relationships.holds(store, new RelationshipTuple(AuthzConstants.EVERYONE, AuthzConstants.PLACED_RELATION, application))));
        assertTrue(await(relationships.holds(store, new RelationshipTuple(application, AuthzConstants.APPLICATION_TYPE, AuthzNameUtil.object(AuthzConstants.ENTITY_DEFINITION_TYPE, person.getId())))));
        assertTrue(await(relationships.holds(store, new RelationshipTuple(application, AuthzConstants.APPLICATION_TYPE, AuthzNameUtil.object(AuthzConstants.ENTITY_DEFINITION_TYPE, car.getId())))));
    }

    @Test
    public void anEndUserIsAdmittedToItsTenantsRowsByAGrantAndRefusedWithout() throws Exception {
        EntityDefinition person = await(runAsOrganization(() -> testData.createPersonEntityDefinitionIfNotExists())).getLeft();
        EntityDefinition car = await(runAsOrganization(() -> testData.createCarEntityDefinitionIfNotExists(null))).getLeft();
        String tenantId = createTenant(TEST_APP_ID);
        ApplicationParticipantIdentity bob = endUser(TEST_APP_ID, tenantId);
        Participant caller = applicationParticipant(tenantId, bob.getId());
        Subject subject = new Subject(SubjectType.USER, bob.getId());
        Resource personHere = new Resource(AuthzConstants.TENANT_DEFINITION_TYPE, AuthzNameUtil.tenantDefinitionId(person.getId(), tenantId));
        Resource carHere = new Resource(AuthzConstants.TENANT_DEFINITION_TYPE, AuthzNameUtil.tenantDefinitionId(car.getId(), tenantId));
        List<Object> readRow = List.of(person.getId(), "row-1");
        // the contract carries the arguments a client sends; the participant is stamped on by the gateway
        assertRefused(ENTITIES_SERVICE, "findById", caller, readRow, AuthzUtil.permissionName(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.CAN_READ)
                + " on " + AuthzNameUtil.object(AuthzConstants.TENANT_DEFINITION_TYPE, personHere.id()));
        assertRefused(ENTITIES_SERVICE, "count", caller, List.of(person.getId()), AuthzUtil.permissionName(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.CAN_READ));

        Grant grant = await(runAsOrganization(() -> access.grant(TEST_APP_ID, subject, AuthzNameUtil.roleId(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.EDITOR), personHere)));

        assertTrue(awaitUntil(() -> admitted(ENTITIES_SERVICE, "findById", caller, readRow)), "the editor was never admitted to the rows");
        authorize(ENTITIES_SERVICE, "count", caller, List.of(person.getId()));
        authorize(ENTITIES_SERVICE, "bulkUpdate", caller, List.of(person.getId(), List.of(Map.of("id", "row-1"))));
        // an editor neither deletes nor reads another definition's rows, and another tenant's user holds nothing
        assertRefused(ENTITIES_SERVICE, "deleteById", caller, readRow, AuthzUtil.permissionName(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.CAN_DELETE));
        // the admin repository acts on the rows of the tenants a call names, so no user of the application reaches it
        List<Object> adminRow = List.of(person.getId(), Map.of("entityId", "row-1", "tenantId", tenantId));
        assertRefused(ADMIN_ENTITIES_SERVICE, "findById", caller, adminRow, ACROSS_TENANTS);
        assertRefused(ADMIN_ENTITIES_SERVICE, "count", caller, List.of(person.getId(), List.of(tenantId)), ACROSS_TENANTS);
        assertRefused(ADMIN_ENTITIES_SERVICE, "deleteByQuery", caller, List.of(person.getId(), "*", List.of(tenantId)), ACROSS_TENANTS);
        assertRefused(ENTITIES_SERVICE, "findById", caller, List.of(car.getId(), "row-1"), AuthzNameUtil.object(AuthzConstants.TENANT_DEFINITION_TYPE, carHere.id()));
        String otherTenant = "tenant-" + suffix();
        ApplicationParticipantIdentity alice = endUser(TEST_APP_ID, otherTenant);
        Participant other = applicationParticipant(otherTenant, alice.getId());
        assertRefused(ENTITIES_SERVICE, "findById", other, readRow, "@" + otherTenant);

        // the administrator sees the grant where it was made and what it explains
        List<Grant> grants = await(runAsOrganization(() -> access.findGrants(TEST_APP_ID, personHere)));
        assertEquals(List.of(grant), grants);
        AccessExplanation explained = await(runAsOrganization(() -> access.explain(TEST_APP_ID, subject, AuthzUtil.permissionName(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.CAN_READ), personHere)));
        assertTrue(explained.allowed());
        assertEquals(List.of(grant), explained.through());
        assertFalse(await(runAsOrganization(() -> access.explain(TEST_APP_ID, subject, AuthzUtil.permissionName(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.CAN_READ), carHere))).allowed());

        // a grant on the definition reaches it in every tenant, including one no grant was made in
        Resource personEverywhere = new Resource(AuthzConstants.ENTITY_DEFINITION_TYPE, person.getId());
        Grant everyTenant = await(runAsOrganization(() -> access.grant(TEST_APP_ID, new Subject(SubjectType.USER, alice.getId()),
                                                                       AuthzNameUtil.roleId(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.VIEWER), personEverywhere)));
        assertTrue(awaitUntil(() -> admitted(ENTITIES_SERVICE, "findById", other, readRow)), "the viewer granted on the definition was never admitted");
        assertRefused(ENTITIES_SERVICE, "bulkUpdate", other, List.of(person.getId(), List.of()), AuthzUtil.permissionName(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.CAN_EDIT));
        // a grant on the definition leaves its holder in its own tenant: the admin repository still refuses it
        assertRefused(ADMIN_ENTITIES_SERVICE, "count", other, List.of(person.getId(), List.of(tenantId, otherTenant)), ACROSS_TENANTS);
        assertRefused(ADMIN_ENTITIES_SERVICE, "findById", other, adminRow, ACROSS_TENANTS);
        assertRefused(ENTITIES_SERVICE, "findById", other, List.of(car.getId(), "row-1"), AuthzNameUtil.object(AuthzConstants.TENANT_DEFINITION_TYPE, AuthzNameUtil.tenantDefinitionId(car.getId(), otherTenant)));
        Resource personThere = new Resource(AuthzConstants.TENANT_DEFINITION_TYPE, AuthzNameUtil.tenantDefinitionId(person.getId(), otherTenant));
        assertEquals(List.of(everyTenant), await(runAsOrganization(() -> access.findGrants(TEST_APP_ID, personThere))));

        // a grant on the application reaches every definition in every tenant
        Grant everywhere = await(runAsOrganization(() -> access.grant(TEST_APP_ID, new Subject(SubjectType.USER, alice.getId()),
                                                                      AuthzNameUtil.roleId(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.VIEWER),
                                                                      new Resource(AuthzConstants.APPLICATION_TYPE, TEST_APP_ID))));
        assertTrue(awaitUntil(() -> admitted(ENTITIES_SERVICE, "findById", other, List.of(car.getId(), "row-1"))), "the viewer granted on the application was never admitted");
        assertEquals(List.of(everyTenant, everywhere), await(runAsOrganization(() -> access.findGrants(TEST_APP_ID, personThere))));

        await(runAsOrganization(() -> access.revoke(TEST_APP_ID, personHere, grant.id())));
        assertTrue(awaitUntil(() -> !admitted(ENTITIES_SERVICE, "bulkUpdate", caller, List.of(person.getId(), List.of()))), "the revoked editor was still admitted");
        // the grants made on the definition and the application still reach it in the tenant, and are all that do
        assertEquals(List.of(everyTenant, everywhere), await(runAsOrganization(() -> access.findGrants(TEST_APP_ID, personHere))));
        await(runAsOrganization(() -> access.revoke(TEST_APP_ID, personEverywhere, everyTenant.id())));
        await(runAsOrganization(() -> access.revoke(TEST_APP_ID, new Resource(AuthzConstants.APPLICATION_TYPE, TEST_APP_ID), everywhere.id())));
    }

    @Test
    public void aRoleOfTheApplicationsOwnAdmitsItsHoldersToTheEntitiesItNames() throws Exception {
        EntityDefinition person = await(runAsOrganization(() -> testData.createPersonEntityDefinitionIfNotExists())).getLeft();
        EntityDefinition car = await(runAsOrganization(() -> testData.createCarEntityDefinitionIfNotExists(null))).getLeft();
        String tenantId = createTenant(TEST_APP_ID);
        ApplicationParticipantIdentity bob = endUser(TEST_APP_ID, tenantId);
        Participant caller = applicationParticipant(tenantId, bob.getId());
        String reading = AuthzUtil.permissionName(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.CAN_READ);
        String editing = AuthzUtil.permissionName(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.CAN_EDIT);
        String deleting = AuthzUtil.permissionName(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.CAN_DELETE);
        assertEquals(Set.of(reading, editing, deleting),
                     await(runAsOrganization(() -> access.findPermissions(TEST_APP_ID))).get(AuthzConstants.ENTITY_DEFINITION_TYPE));

        // an accountant reads and edits people and writes cars it does not read
        RoleDefinition accountant = await(runAsOrganization(() -> access.saveRole(TEST_APP_ID, new RoleDefinition(
                null, "Accountant " + suffix(), "keeps the books", false, null, null, Set.of(),
                Map.of(person.getId(), Set.of(reading, editing), car.getId(), Set.of(editing)), false))));
        assertEquals(AuthzConstants.TENANT_TYPE, accountant.resourceType());
        assertEquals(Set.of(AuthzConstants.APPLICATION_TYPE, AuthzConstants.TENANT_TYPE), accountant.grantableOn());
        assertEquals(accountant, role(accountant.id()));
        Resource tenant = new Resource(AuthzConstants.TENANT_TYPE, tenantId);
        Grant grant = await(runAsOrganization(() -> access.grant(TEST_APP_ID, new Subject(SubjectType.USER, bob.getId()), accountant.id(), tenant)));

        List<Object> personRow = List.of(person.getId(), "row-1");
        List<Object> carRow = List.of(car.getId(), "row-1");
        assertTrue(awaitUntil(() -> admitted(ENTITIES_SERVICE, "findById", caller, personRow)), "the accountant was never admitted to the people");
        authorize(ENTITIES_SERVICE, "bulkUpdate", caller, List.of(person.getId(), List.of(Map.of("id", "row-1"))));
        assertRefused(ENTITIES_SERVICE, "deleteById", caller, personRow, deleting);
        authorize(ENTITIES_SERVICE, "bulkUpdate", caller, List.of(car.getId(), List.of(Map.of("id", "row-1"))));
        assertRefused(ENTITIES_SERVICE, "findById", caller, carRow, reading);
        // the role is held in the tenant it was granted on
        String otherTenant = "tenant-" + suffix();
        ApplicationParticipantIdentity alice = endUser(TEST_APP_ID, otherTenant);
        assertRefused(ENTITIES_SERVICE, "findById", applicationParticipant(otherTenant, alice.getId()), personRow, reading);
        Resource personHere = new Resource(AuthzConstants.TENANT_DEFINITION_TYPE, AuthzNameUtil.tenantDefinitionId(person.getId(), tenantId));
        AccessExplanation explained = await(runAsOrganization(() -> access.explain(TEST_APP_ID, new Subject(SubjectType.USER, bob.getId()), reading, personHere)));
        assertTrue(explained.allowed());
        assertEquals(List.of(grant), explained.through());

        // an edit takes effect on the grant made already
        RoleDefinition edited = await(runAsOrganization(() -> access.saveRole(TEST_APP_ID, new RoleDefinition(
                accountant.id(), accountant.name(), null, false, null, null, Set.of(deleting), Map.of(car.getId(), Set.of(reading, deleting)), false))));
        assertEquals(Set.of(deleting), edited.permissions());
        assertEquals(Map.of(car.getId(), Set.of(reading)), edited.definitionPermissions());
        assertTrue(awaitUntil(() -> admitted(ENTITIES_SERVICE, "findById", caller, carRow)), "the edited role never admitted its holder to the cars");
        assertTrue(awaitUntil(() -> !admitted(ENTITIES_SERVICE, "findById", caller, personRow)), "the edited role still admitted its holder to the people");
        authorize(ENTITIES_SERVICE, "deleteById", caller, personRow);

        // a role names definitions the application holds and permissions of their rows, and is the application's
        assertTrue(failure(() -> access.saveRole(TEST_APP_ID, new RoleDefinition(
                null, "Stray", null, false, null, null, Set.of(), Map.of("no.such.definition", Set.of(reading)), false))).getMessage()
                           .contains("No entity definition of the application"));
        assertTrue(failure(() -> access.saveRole(TEST_APP_ID, new RoleDefinition(
                null, "Reaching", null, false, null, null, Set.of("application_can_manage_access"), Map.of(), false))).getMessage()
                           .contains("can bundle"));
        assertTrue(failure(() -> access.deleteRole(TEST_APP_ID, accountant.id())).getMessage().contains("still held by grants"));
        assertFalse(await(runAsOrganization(() -> permissions.findRoles())).stream().anyMatch(found -> found.id().equals(accountant.id())));

        await(runAsOrganization(() -> access.revoke(TEST_APP_ID, tenant, grant.id())));
        await(runAsOrganization(() -> access.deleteRole(TEST_APP_ID, accountant.id())));
        assertFalse(roleIds().contains(accountant.id()));
        assertTrue(failure(() -> access.grant(TEST_APP_ID, new Subject(SubjectType.USER, bob.getId()), accountant.id(), tenant))
                           .getMessage().contains("No role of the application"));
    }

    @Test
    public void aGrantIsMadeOnWhatTheApplicationHoldsToOneOfItsOwnUsers() throws Exception {
        EntityDefinition person = await(runAsOrganization(() -> testData.createPersonEntityDefinitionIfNotExists())).getLeft();
        String editor = AuthzNameUtil.roleId(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.EDITOR);
        ApplicationParticipantIdentity bob = endUser(TEST_APP_ID, createTenant(TEST_APP_ID));
        Subject subject = new Subject(SubjectType.USER, bob.getId());
        Resource tenant = new Resource(AuthzConstants.TENANT_TYPE, bob.getTenantId());

        // a grant on a project, which the application's store knows nothing of
        assertInstanceOf(IllegalArgumentException.class, failure(() -> access.grant(TEST_APP_ID, subject, editor, new Resource("project", "p"))));
        // a grant on a definition the application does not hold, alone or within a tenant
        String theirs = DomainUtil.createEntityDefinitionId(new ApplicationKey(TEST_ORG_ID, "another-app"), person.getName());
        assertInstanceOf(IllegalArgumentException.class, failure(() -> access.grant(TEST_APP_ID, subject, editor, new Resource(AuthzConstants.ENTITY_DEFINITION_TYPE, theirs))));
        assertInstanceOf(IllegalArgumentException.class,
                         failure(() -> access.grant(TEST_APP_ID, subject, editor, new Resource(AuthzConstants.TENANT_DEFINITION_TYPE, AuthzNameUtil.tenantDefinitionId(theirs, bob.getTenantId())))));
        // a grant on a tenant the application has none of, alone or with a definition
        String noTenant = "tenant-" + suffix();
        String tenantAdmin = AuthzNameUtil.roleId(AuthzConstants.TENANT_TYPE, AuthzConstants.ADMIN);
        assertEquals("No tenant of the application has id " + noTenant,
                     failure(() -> access.grant(TEST_APP_ID, subject, tenantAdmin, new Resource(AuthzConstants.TENANT_TYPE, noTenant))).getMessage());
        assertEquals("No tenant of the application has id " + noTenant,
                     failure(() -> access.grant(TEST_APP_ID, subject, editor, new Resource(AuthzConstants.TENANT_DEFINITION_TYPE, AuthzNameUtil.tenantDefinitionId(person.getId(), noTenant)))).getMessage());
        assertTrue(storedOn(AuthzGraphUtil.authzApplicationId(TEST_ORG_ID, TEST_APP_ID), AuthzNameUtil.object(AuthzConstants.TENANT_TYPE, noTenant)).isEmpty());
        // a definition within a tenant named without the tenant
        assertInstanceOf(IllegalArgumentException.class, failure(() -> access.grant(TEST_APP_ID, subject, editor, new Resource(AuthzConstants.TENANT_DEFINITION_TYPE, person.getId()))));
        // a grant to the organization's member, who is not one of the application's users
        assertInstanceOf(IllegalArgumentException.class,
                         failure(() -> access.grant(TEST_APP_ID, new Subject(SubjectType.USER, TEST_ORGANIZATION_PARTICIPANT.getId()), editor, tenant)));
        // a grant of a role the store does not define
        assertInstanceOf(IllegalArgumentException.class, failure(() -> access.grant(TEST_APP_ID, subject, "project.editor", tenant)));
        // a grant on a tenant of the application's own role, which is homed above the tenant
        assertInstanceOf(IllegalArgumentException.class,
                         failure(() -> access.grant(TEST_APP_ID, subject, AuthzNameUtil.roleId(AuthzConstants.APPLICATION_TYPE, AuthzConstants.ADMIN), tenant)));
        // a grant on a definition within a tenant of a role homed at the tenant
        assertInstanceOf(IllegalArgumentException.class,
                         failure(() -> access.grant(TEST_APP_ID, subject, AuthzNameUtil.roleId(AuthzConstants.TENANT_TYPE, AuthzConstants.ADMIN),
                                                    new Resource(AuthzConstants.TENANT_DEFINITION_TYPE, AuthzNameUtil.tenantDefinitionId(person.getId(), bob.getTenantId())))));
        // a grant in an application of another organization, or of none
        assertInstanceOf(IllegalArgumentException.class, failure(() -> access.grant("no-such-application", subject, editor, tenant)));
    }

    @Test
    public void aGrantIsMadeOnTheTenantTheSystemGaveAUser() throws Exception {
        Application application = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist("System tenants " + suffix(), "system tenants", TenantManagement.SYSTEM)));
        // the system gives the user a tenant of its own, which has no record
        ApplicationParticipantIdentity bob = endUser(application.getId(), null);
        Resource tenant = new Resource(AuthzConstants.TENANT_TYPE, bob.getTenantId());

        Grant grant = await(runAsOrganization(() -> access.grant(application.getId(), new Subject(SubjectType.USER, bob.getId()),
                                                                 AuthzNameUtil.roleId(AuthzConstants.TENANT_TYPE, AuthzConstants.ADMIN), tenant)));

        assertEquals(List.of(grant), await(runAsOrganization(() -> access.findGrants(application.getId(), tenant))));
        await(runAsOrganization(() -> applicationService.deleteById(application.getId())));
    }

    @Test
    public void aRuntimeCallsEveryServiceOfItsOwnApplicationAndOfNoOther() throws Exception {
        Application application = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist("Runtime calls " + suffix(), "runtime calls", TenantManagement.SYSTEM)));
        String appId = application.getId();
        String zone = DomainUtil.applicationZone(TEST_ORG_ID, appId);
        Participant runtime = organizationMachine();
        Participant sibling = organizationMachine();
        Participant runtimeOfAnother = organizationMachine();
        grantRuntime(runtime, appId);
        grantRuntime(sibling, appId);
        grantRuntime(runtimeOfAnother, TEST_APP_ID);
        FunctionDefinition ping = new FunctionDefinition().setName("ping");
        ping.setDecorators(List.of(new AuthzCheckC3Decorator().setUnchecked(true)));
        ServiceDefinition reports = ownTypeService("ReportService", "report", AuthzConstants.TENANT_TYPE)
                .addFunction(new FunctionDefinition().setName("findReports"))
                .addFunction(ping);
        await(runAs(runtime, () -> applicationServiceDirectory.register(new ServiceDirectoryEntry().setApplicationId(appId)
                                                                                                   .setZone(zone)
                                                                                                   .setVersion("1.0.0")
                                                                                                   .setServiceDefinition(reports))));
        String reportService = zone + "~com.acme.reports.ReportService";

        assertTrue(awaitUntil(() -> admitted(reportService, "findReports", sibling, List.of())), "a runtime was never admitted to its application's service");
        authorize(reportService, "findById", sibling, List.of("r-1"));
        authorize(reportService, "ping", sibling, List.of());

        // what no contract covers is refused to a runtime as to anyone
        assertRefused(reportService, "purge", sibling, List.of(), "No contract covers purge");
        // a runtime of another application and a machine that runs none are refused every function, the unchecked too
        for (Participant stranger : List.of(runtimeOfAnother, organizationMachine())) {
            assertRefused(reportService, "findById", stranger, List.of("r-1"), "is not a microservice of the application");
            assertRefused(reportService, "ping", stranger, List.of(), "is not a microservice of the application");
        }
        // a person is checked for the permission
        String readReports = AuthzUtil.permissionName("report", AuthzConstants.CAN_READ);
        assertRefused(reportService, "findById", TEST_ORGANIZATION_PARTICIPANT, List.of("r-1"), readReports);
        // so are the application's own user and the machine of its Machines page
        assertRefused(reportService, "findById", applicationUser(appId, endUser(appId, null)), List.of("r-1"), readReports);
        assertRefused(reportService, "findById",
                      new DefaultApplicationParticipant(UUID.randomUUID().toString(), TEST_ORG_ID, appId, null,
                                                        Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY, ParticipantConstants.PARTICIPANT_TYPE_MACHINE),
                                                        List.of()),
                      List.of("r-1"), readReports);
    }

    private static Participant organizationMachine() {
        return new DefaultOrganizationParticipant(UUID.randomUUID().toString(), TEST_ORG_ID,
                                                  Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY, ParticipantConstants.PARTICIPANT_TYPE_MACHINE),
                                                  List.of());
    }

    private void grantRuntime(Participant machine, String applicationId) throws Exception {
        await(relationships.bind(AuthzStoreService.SYSTEM, AuthzConstants.APPLICATION_RUNTIME_ROLE,
                                 AuthzNameUtil.object(AuthzConstants.USER_TYPE, machine.getId()), AuthzGraphUtil.authzApplication(TEST_ORG_ID, applicationId)));
    }

    @Test
    public void aUserReachesAResourceOfTheApplicationsOwnTypeThroughItsGrantOnTheTenant() throws Exception {
        Application application = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist("Own types " + suffix(), "own types", TenantManagement.SYSTEM)));
        String appId = application.getId();
        String zone = DomainUtil.applicationZone(TEST_ORG_ID, appId);
        // the application's runtime registers a service of reports, held in a tenant, and one of the charts in a report
        Participant runtime = organizationMachine();
        grantRuntime(runtime, appId);
        ServiceDefinition reports = ownTypeService("ReportService", "report", AuthzConstants.TENANT_TYPE)
                .addFunction(new FunctionDefinition().setName("findReports"));
        ServiceDefinition charts = ownTypeService("ChartService", "chart", "report")
                .addFunction(new FunctionDefinition().setName("createChart").addParameter("reportId", new StringC3Type()));
        // and one of a catalog that belongs to the application, with its prices
        ServiceDefinition catalogs = ownTypeService("CatalogService", "catalog", AuthzConstants.APPLICATION_TYPE);
        ServiceDefinition prices = ownTypeService("PriceService", "price", "catalog");
        for (ServiceDefinition definition : List.of(reports, charts, catalogs, prices)) {
            await(runAs(runtime, () -> applicationServiceDirectory.register(new ServiceDirectoryEntry().setApplicationId(appId)
                                                                                                       .setZone(zone)
                                                                                                       .setVersion("1.0.0")
                                                                                                       .setServiceDefinition(definition))));
        }
        String reportService = zone + "~com.acme.reports.ReportService";
        String chartService = zone + "~com.acme.reports.ChartService";
        String catalogService = zone + "~com.acme.reports.CatalogService";
        String priceService = zone + "~com.acme.reports.PriceService";
        ApplicationParticipantIdentity bob = endUser(appId, null);
        ApplicationParticipantIdentity carol = endUser(appId, null);
        Participant viewer = applicationUser(appId, bob);
        Participant stranger = applicationUser(appId, carol);
        Resource bobsTenant = new Resource(AuthzConstants.TENANT_TYPE, bob.getTenantId());
        String readReports = AuthzUtil.permissionName("report", AuthzConstants.CAN_READ) + " on " + AuthzNameUtil.object(AuthzConstants.TENANT_TYPE, bob.getTenantId());

        assertRefused(reportService, "findById", viewer, List.of("r-1"), readReports);

        // the store defines the types' roles once it reconciles to the model the registrations imply
        grantOnceDefined(appId, bob, "report.viewer", bobsTenant);
        grantOnceDefined(appId, bob, "chart.viewer", bobsTenant);

        // a report and a chart named by id are read by the viewer of the tenant's reports and charts
        assertTrue(awaitUntil(() -> admitted(reportService, "findById", viewer, List.of("r-1"))), "the reports' viewer was never admitted to a report");
        authorize(reportService, "findReports", viewer, List.of());
        authorize(chartService, "findById", viewer, List.of("c-1"));
        // a viewer creates no chart in a report, and a user of another tenant holds nothing in its own
        assertRefused(chartService, "createChart", viewer, List.of("r-1"),
                      AuthzUtil.permissionName("chart", AuthzConstants.CAN_EDIT) + " on " + AuthzNameUtil.object(AuthzConstants.TENANT_TYPE, bob.getTenantId()));
        assertRefused(reportService, "findById", stranger, List.of("r-1"),
                      AuthzUtil.permissionName("report", AuthzConstants.CAN_READ) + " on " + AuthzNameUtil.object(AuthzConstants.TENANT_TYPE, carol.getTenantId()));
        assertRefused(chartService, "findById", stranger, List.of("c-1"), AuthzNameUtil.object(AuthzConstants.TENANT_TYPE, carol.getTenantId()));

        // a type declared under the application is checked on the application, which a grant on a tenant never reaches
        Resource everywhere = new Resource(AuthzConstants.APPLICATION_TYPE, appId);
        String onApplication = " on " + AuthzGraphUtil.authzApplication(TEST_ORG_ID, appId);
        assertTrue(failure(() -> access.grant(appId, new Subject(SubjectType.USER, bob.getId()), "catalog.viewer", bobsTenant)).getMessage()
                                                                                                                           .contains("cannot be granted on a tenant"));
        // a role of the application's own that reads the catalog gives nothing of it when held on the tenant
        String tenantRole = await(runAsOrganization(() -> access.saveRole(appId, bundling("Cataloguer", "catalog_can_read")))).id();
        await(runAsOrganization(() -> access.grant(appId, new Subject(SubjectType.USER, bob.getId()), tenantRole, bobsTenant)));
        assertRefused(catalogService, "findById", viewer, List.of("k-1"), AuthzUtil.permissionName("catalog", AuthzConstants.CAN_READ) + onApplication);
        grantOnceDefined(appId, bob, "catalog.viewer", everywhere);
        assertTrue(awaitUntil(() -> admitted(catalogService, "findById", viewer, List.of("k-1"))), "the application's grant never reached the catalog");
        // the catalog's role is the catalog's alone, so its prices take one of their own
        assertRefused(priceService, "findById", viewer, List.of("p-1"), AuthzUtil.permissionName("price", AuthzConstants.CAN_READ) + onApplication);
        grantOnceDefined(appId, bob, "price.viewer", everywhere);
        assertTrue(awaitUntil(() -> admitted(priceService, "findById", viewer, List.of("p-1"))), "the application's grant never reached the prices");

        await(runAsOrganization(() -> applicationService.deleteById(appId)));
    }

    @Test
    public void aFunctionTakingATenantIdIsCheckedOnTheTenantItNames() throws Exception {
        Application application = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist("Named tenants " + suffix(), "named tenants", TenantManagement.SYSTEM)));
        String appId = application.getId();
        String zone = DomainUtil.applicationZone(TEST_ORG_ID, appId);
        Participant runtime = organizationMachine();
        grantRuntime(runtime, appId);
        ObjectC3Type report = new ObjectC3Type().setNamespace("com.acme.reports").setName("Report");
        report.addProperty("id", new StringC3Type());
        report.addProperty("tenantId", new StringC3Type());
        ServiceDefinition reports = ownTypeService("ReportService", "report", AuthzConstants.TENANT_TYPE)
                .addFunction(new FunctionDefinition().setName("findReports"))
                .addFunction(new FunctionDefinition().setName("findReportsForTenant").addParameter("tenantId", new StringC3Type()))
                .addFunction(new FunctionDefinition().setName("createReport").addParameter("report", report));
        await(runAs(runtime, () -> applicationServiceDirectory.register(new ServiceDirectoryEntry().setApplicationId(appId)
                                                                                                   .setZone(zone)
                                                                                                   .setVersion("1.0.0")
                                                                                                   .setServiceDefinition(reports))));
        String reportService = zone + "~com.acme.reports.ReportService";
        // each user is given a tenant of its own
        ApplicationParticipantIdentity everywhereIdentity = endUser(appId, null);
        ApplicationParticipantIdentity ownTenantIdentity = endUser(appId, null);
        ApplicationParticipantIdentity nowhereIdentity = endUser(appId, null);
        Participant everywhere = applicationUser(appId, everywhereIdentity);
        Participant ownTenant = applicationUser(appId, ownTenantIdentity);
        Participant nowhere = applicationUser(appId, nowhereIdentity);
        String everywheresTenant = everywhereIdentity.getTenantId();
        String own = ownTenantIdentity.getTenantId();
        String other = nowhereIdentity.getTenantId();
        String madeUp = "no-such-tenant-" + suffix();
        grantOnceDefined(appId, everywhereIdentity, "report.editor", new Resource(AuthzConstants.APPLICATION_TYPE, appId));
        grantOnceDefined(appId, ownTenantIdentity, "report.editor", new Resource(AuthzConstants.TENANT_TYPE, own));
        assertTrue(awaitUntil(() -> admitted(reportService, "findReports", everywhere, List.of())), "the application's grant never reached its holder");
        assertTrue(awaitUntil(() -> admitted(reportService, "findReports", ownTenant, List.of())), "the tenant's grant never reached its holder");

        // a role on the application reaches every tenant it has, and no other
        for (String tenant : List.of(everywheresTenant, own, other)) {
            authorize(reportService, "findReportsForTenant", everywhere, List.of(tenant));
        }
        assertRefused(reportService, "findReportsForTenant", everywhere, List.of(madeUp), readReportsOf(madeUp));

        // a role on one tenant reaches that tenant alone
        authorize(reportService, "findReportsForTenant", ownTenant, List.of(own));
        assertRefused(reportService, "findReportsForTenant", ownTenant, List.of(other), readReportsOf(other));
        assertRefused(reportService, "findReportsForTenant", ownTenant, List.of(madeUp), readReportsOf(madeUp));

        for (String tenant : List.of(other, own, madeUp)) {
            assertRefused(reportService, "findReportsForTenant", nowhere, List.of(tenant), readReportsOf(tenant));
        }
        // a service may read a blank tenant as every one, which only a role on the application reaches
        authorize(reportService, "findReportsForTenant", everywhere, List.of(""));
        assertRefused(reportService, "findReportsForTenant", ownTenant, List.of(""), AuthzNameUtil.object(AuthzConstants.APPLICATION_TYPE, TEST_ORG_ID + "." + appId));

        // a create is checked on the tenant its argument carries, and on the caller's own when that is left blank
        authorize(reportService, "createReport", ownTenant, List.of(Map.of("id", "r-1", "tenantId", own)));
        assertRefused(reportService, "createReport", ownTenant, List.of(Map.of("id", "r-1", "tenantId", other)),
                      AuthzNameUtil.object(AuthzConstants.TENANT_TYPE, other));
        authorize(reportService, "createReport", ownTenant, List.of(Map.of("id", "r-1", "tenantId", "")));
        authorizeToolCall(reportService, "createReport", ownTenant, Map.of("report", Map.of("id", "r-1", "tenantId", "")));
        assertRefused(reportService, "createReport", nowhere, List.of(Map.of("id", "r-1", "tenantId", "")),
                      AuthzNameUtil.object(AuthzConstants.TENANT_TYPE, other));

        await(runAsOrganization(() -> applicationService.deleteById(appId)));
    }

    @Test
    public void aTenantACallNamesIsTheTenantCheckedWhateverElseItNames() throws Exception {
        String appId = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist("Tenant rule " + suffix(), "tenant rule", TenantManagement.SYSTEM))).getId();
        String zone = DomainUtil.applicationZone(TEST_ORG_ID, appId);
        Participant runtime = organizationMachine();
        grantRuntime(runtime, appId);
        // a type held in a tenant, and one held in a resource that is
        for (List<String> type : List.of(List.of("report", AuthzConstants.TENANT_TYPE), List.of("chart", "report"))) {
            ObjectC3Type value = new ObjectC3Type().setNamespace("com.acme.reports").setName(type.getFirst() + "Value");
            value.addProperty("id", new StringC3Type());
            // what a create of a type inside a report is made in
            value.addProperty("reportId", new StringC3Type());
            value.addProperty("tenantId", new StringC3Type());
            ServiceDefinition service = ownTypeService(type.getFirst(), type.getFirst(), type.getLast())
                    .addFunction(new FunctionDefinition().setName("findForTenant").addParameter("id", new StringC3Type()).addParameter("tenantId", new StringC3Type()))
                    .addFunction(new FunctionDefinition().setName("findAllForTenant").addParameter("reportId", new StringC3Type()).addParameter("tenantId", new StringC3Type()))
                    .addFunction(new FunctionDefinition().setName("createOne").addParameter("value", value))
                    .addFunction(new FunctionDefinition().setName("saveOne").addParameter("value", value));
            await(runAs(runtime, () -> applicationServiceDirectory.register(new ServiceDirectoryEntry().setApplicationId(appId)
                                                                                                       .setZone(zone)
                                                                                                       .setVersion("1.0.0")
                                                                                                       .setServiceDefinition(service))));
        }
        ApplicationParticipantIdentity everywhereIdentity = endUser(appId, null);
        ApplicationParticipantIdentity ownTenantIdentity = endUser(appId, null);
        ApplicationParticipantIdentity nowhereIdentity = endUser(appId, null);
        Participant everywhere = applicationUser(appId, everywhereIdentity);
        Participant ownTenant = applicationUser(appId, ownTenantIdentity);
        Participant nowhere = applicationUser(appId, nowhereIdentity);
        String own = ownTenantIdentity.getTenantId();
        String other = nowhereIdentity.getTenantId();
        String madeUp = "no-such-tenant-" + suffix();
        List<Executable> decisions = new ArrayList<>();
        for (String type : List.of("report", "chart")) {
            String service = zone + "~com.acme.reports." + type;
            grantOnceDefined(appId, everywhereIdentity, type + ".editor", new Resource(AuthzConstants.APPLICATION_TYPE, appId));
            grantOnceDefined(appId, ownTenantIdentity, type + ".editor", new Resource(AuthzConstants.TENANT_TYPE, own));
            assertTrue(awaitUntil(() -> admitted(service, "findById", everywhere, List.of("x-1")) && admitted(service, "findById", ownTenant, List.of("x-1"))),
                       "the grants on " + type + " never reached their holders");
            for (String function : List.of("findForTenant", "findAllForTenant", "createOne", "saveOne")) {
                Function<Object, List<Object>> naming = tenant -> switch (function) {
                    case "findForTenant", "findAllForTenant" -> List.of("x-1", tenant);
                    default -> List.of(Map.of("id", "x-1", "tenantId", tenant));
                };
                decisions.add(() -> assertDecided(true, service, function, everywhere, naming.apply(own)));
                decisions.add(() -> assertDecided(true, service, function, everywhere, naming.apply(other)));
                decisions.add(() -> assertDecided(false, service, function, everywhere, naming.apply(madeUp)));
                decisions.add(() -> assertDecided(true, service, function, ownTenant, naming.apply(own)));
                decisions.add(() -> assertDecided(false, service, function, ownTenant, naming.apply(other)));
                decisions.add(() -> assertDecided(false, service, function, ownTenant, naming.apply(madeUp)));
                decisions.add(() -> assertDecided(false, service, function, nowhere, naming.apply(other)));
                // a value the service could bind to a tenant the check never saw
                decisions.add(() -> assertDecided(false, service, function, ownTenant, naming.apply(List.of(other))));
                decisions.add(() -> assertDecided(false, service, function, ownTenant, naming.apply(Map.of("id", other))));
                // an object alone may leave its tenant empty, which is then the caller's own
                boolean object = function.endsWith("One");
                decisions.add(() -> assertDecided(object, service, function, ownTenant, naming.apply("")));
                decisions.add(() -> assertDecided(false, service, function, nowhere, naming.apply("")));
                if (object) {
                    decisions.add(() -> assertDecided(true, service, function, ownTenant, List.of(Map.of("id", "x-1"))));
                    decisions.add(() -> assertDecided(true, service, function, ownTenant, List.of(new RawValue("{\"id\":\"x-1\",\"tenantId\":null}"))));
                    for (String first : List.of("null", "\"\"", "\"" + own + "\"")) {
                        decisions.add(() -> assertDecided(false, service, function, ownTenant,
                                                          List.of(new RawValue("{\"tenantId\":" + first + ",\"tenantId\":\"" + other + "\"}"))));
                    }
                }
            }
        }

        assertAll(decisions);

        await(runAsOrganization(() -> applicationService.deleteById(appId)));
    }

    @Test
    public void whatBelongsToTheApplicationIsReachedThroughARoleOnTheApplicationAlone() throws Exception {
        String appId = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist("Application data " + suffix(), "application data", TenantManagement.SYSTEM))).getId();
        String zone = DomainUtil.applicationZone(TEST_ORG_ID, appId);
        Participant runtime = organizationMachine();
        grantRuntime(runtime, appId);
        FunctionDefinition generate = new FunctionDefinition().setName("generate").addParameter("id", new StringC3Type());
        generate.setDecorators(List.of(new AuthzCheckC3Decorator().setPermission("can_generate")));
        // a type under the application, one inside it and one under nothing
        ServiceDefinition catalogs = ownTypeService("catalog", "catalog", AuthzConstants.APPLICATION_TYPE)
                .addFunction(new FunctionDefinition().setName("findAll"));
        ServiceDefinition prices = ownTypeService("price", "price", "catalog");
        ServiceDefinition notices = ownTypeService("notice", "notice", null);
        for (ServiceDefinition service : List.of(catalogs, prices, notices)) {
            service.addFunction(new FunctionDefinition().setName("saveOne").addParameter("id", new StringC3Type()))
                   .addFunction(new FunctionDefinition().setName("deleteById").addParameter("id", new StringC3Type()))
                   .addFunction(generate);
            await(register(runtime, appId, zone, service));
        }
        prices.addFunction(new FunctionDefinition().setName("createOne").addParameter("catalogId", new StringC3Type()));
        await(register(runtime, appId, zone, prices));
        ApplicationParticipantIdentity everywhereIdentity = endUser(appId, null);
        ApplicationParticipantIdentity ownTenantIdentity = endUser(appId, null);
        Participant everywhere = applicationUser(appId, everywhereIdentity);
        Participant ownTenant = applicationUser(appId, ownTenantIdentity);
        List<Executable> decisions = new ArrayList<>();
        for (String type : List.of("catalog", "price", "notice")) {
            String service = zone + "~com.acme.reports." + type;
            grantOnceDefined(appId, everywhereIdentity, type + ".admin", new Resource(AuthzConstants.APPLICATION_TYPE, appId));
            // a role of the application's own is granted on a tenant whatever it bundles
            String role = await(runAsOrganization(() -> access.saveRole(appId, bundling(type + " writer", type + "_can_delete", type + "_can_generate")))).id();
            await(runAsOrganization(() -> access.grant(appId, new Subject(SubjectType.USER, ownTenantIdentity.getId()), role,
                                                       new Resource(AuthzConstants.TENANT_TYPE, ownTenantIdentity.getTenantId()))));
            assertTrue(awaitUntil(() -> admitted(service, "findById", everywhere, List.of("x-1"))), "the grant on " + type + " never reached its holder");
            for (String function : List.of("findById", "saveOne", "deleteById", "generate")) {
                decisions.add(() -> assertDecided(true, service, function, everywhere, List.of("x-1")));
                decisions.add(() -> assertDecided(false, service, function, ownTenant, List.of("x-1")));
            }
        }
        decisions.add(() -> assertDecided(true, zone + "~com.acme.reports.catalog", "findAll", everywhere, List.of()));
        decisions.add(() -> assertDecided(false, zone + "~com.acme.reports.catalog", "findAll", ownTenant, List.of()));
        decisions.add(() -> assertDecided(true, zone + "~com.acme.reports.price", "createOne", everywhere, List.of("c-1")));
        decisions.add(() -> assertDecided(false, zone + "~com.acme.reports.price", "createOne", ownTenant, List.of("c-1")));

        assertAll(decisions);

        await(runAsOrganization(() -> applicationService.deleteById(appId)));
    }

    @Test
    public void aServiceTakingATenantForWhatBelongsToTheApplicationIsNotRegistered() throws Exception {
        String appId = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist("Mistaken tenant " + suffix(), "mistaken tenant", TenantManagement.SYSTEM))).getId();
        String zone = DomainUtil.applicationZone(TEST_ORG_ID, appId);
        Participant runtime = organizationMachine();
        grantRuntime(runtime, appId);
        ObjectC3Type value = new ObjectC3Type().setNamespace("com.acme.reports").setName("Value");
        value.addProperty("id", new StringC3Type());
        value.addProperty("tenantId", new StringC3Type());
        FunctionDefinition named = new FunctionDefinition().setName("findForTenant").addParameter("id", new StringC3Type()).addParameter("tenantId", new StringC3Type());
        FunctionDefinition carried = new FunctionDefinition().setName("saveOne").addParameter("value", value);
        await(register(runtime, appId, zone, ownTypeService("catalog", "catalog", AuthzConstants.APPLICATION_TYPE)));

        FunctionDefinition listed = new FunctionDefinition().setName("findForTenants").addParameter("id", new StringC3Type())
                                                            .addParameter("tenantId", new ArrayC3Type().setContains(new StringC3Type()));

        for (FunctionDefinition function : List.of(named, carried, listed)) {
            for (List<String> type : List.of(List.of("price", "catalog"), List.of("offer", AuthzConstants.APPLICATION_TYPE))) {
                Throwable refused = assertThrows(ExecutionException.class,
                                                 () -> await(register(runtime, appId, zone, ownTypeService(type.getFirst(), type.getFirst(), type.getLast()).addFunction(function)))).getCause();
                assertTrue(refused.getMessage().contains(function.getName() + " on com.acme.reports." + type.getFirst() + " takes a tenantId"), refused.getMessage());
            }
            // the same function is what a type inside a tenant takes
            await(register(runtime, appId, zone, ownTypeService("report", "report", AuthzConstants.TENANT_TYPE).addFunction(function)));
        }
        // the rows of an entity are checked in the caller's own tenant, whatever tenant a service of them is given
        FunctionDefinition export = new FunctionDefinition().setName("findExport").addParameter("entityDefinitionId", new StringC3Type()).addParameter("tenantId", new StringC3Type());
        Throwable exporting = assertThrows(ExecutionException.class,
                                           () -> await(register(runtime, appId, zone, ownTypeService("exporter", AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.APPLICATION_TYPE).addFunction(export)))).getCause();
        assertTrue(exporting.getMessage().contains("findExport on com.acme.reports.exporter takes a tenantId"), exporting.getMessage());
        // a type moves out of the tenant while a contract still naming one is stored, and that one follows
        await(register(runtime, appId, zone, ownTypeService("chart", "chart", "report").addFunction(carried)));
        await(register(runtime, appId, zone, ownTypeService("report", "report", AuthzConstants.APPLICATION_TYPE)));
        await(register(runtime, appId, zone, ownTypeService("chart", "chart", "report")));

        await(runAsOrganization(() -> applicationService.deleteById(appId)));
    }

    private Future<Void> register(Participant runtime, String applicationId, String zone, ServiceDefinition service) {
        return runAs(runtime, () -> applicationServiceDirectory.register(new ServiceDirectoryEntry().setApplicationId(applicationId)
                                                                                                    .setZone(zone)
                                                                                                    .setVersion("1.0.0")
                                                                                                    .setServiceDefinition(service)));
    }

    @Test
    public void rowsBelongingToTheApplicationAreReachedThroughAGrantOnTheirEntityOrTheApplicationAlone() throws Exception {
        String name = "Catalog" + suffix();
        EntityDefinition catalog = await(runAsOrganization(() -> testData.createEntityDefinition(name, testData.createPersonSchema(MultiTenancyType.NONE))));
        EntityDefinition car = await(runAsOrganization(() -> testData.createCarEntityDefinitionIfNotExists(null))).getLeft();
        String tenantId = createTenant(TEST_APP_ID);
        ApplicationParticipantIdentity bob = endUser(TEST_APP_ID, tenantId);
        Participant caller = applicationParticipant(tenantId, bob.getId());
        Subject subject = new Subject(SubjectType.USER, bob.getId());
        Resource itsTenant = new Resource(AuthzConstants.TENANT_TYPE, tenantId);
        Resource itsEntity = new Resource(AuthzConstants.ENTITY_DEFINITION_TYPE, catalog.getId());
        Resource inItsTenant = new Resource(AuthzConstants.TENANT_DEFINITION_TYPE, AuthzNameUtil.tenantDefinitionId(catalog.getId(), tenantId));
        String admin = AuthzNameUtil.roleId(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.ADMIN);
        String viewer = AuthzNameUtil.roleId(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.VIEWER);
        String canRead = AuthzUtil.permissionName(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.CAN_READ);
        String onEntity = " on " + AuthzNameUtil.object(AuthzConstants.ENTITY_DEFINITION_TYPE, catalog.getId());
        List<Object> row = List.of(catalog.getId(), "row-1");
        List<Object> rows = List.of(catalog.getId(), List.of(Map.of("id", "row-1")));

        // every permission on the tenant reaches the rows the tenant has, and none of those the application has
        await(runAsOrganization(() -> access.grant(TEST_APP_ID, subject, admin, itsTenant)));
        assertTrue(awaitUntil(() -> admitted(ENTITIES_SERVICE, "deleteById", caller, List.of(car.getId(), "row-1"))), "the tenant's grant never reached the cars");
        assertRefused(ENTITIES_SERVICE, "findById", caller, row, canRead + onEntity);
        assertRefused(ENTITIES_SERVICE, "bulkSave", caller, rows, AuthzUtil.permissionName(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.CAN_EDIT) + onEntity);
        assertRefused(ENTITIES_SERVICE, "deleteById", caller, row, AuthzUtil.permissionName(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.CAN_DELETE) + onEntity);
        assertFalse(await(runAsOrganization(() -> access.explain(TEST_APP_ID, subject, canRead, inItsTenant))).allowed());
        assertTrue(failure(() -> access.grant(TEST_APP_ID, subject, viewer, inItsTenant)).getMessage().contains("belong to the whole application"));

        Grant viewing = await(runAsOrganization(() -> access.grant(TEST_APP_ID, subject, viewer, itsEntity)));
        assertTrue(awaitUntil(() -> admitted(ENTITIES_SERVICE, "findById", caller, row)), "the grant on the entity never reached its rows");
        assertRefused(ENTITIES_SERVICE, "bulkSave", caller, rows, onEntity);
        // asked about the rows within a tenant, what reaches them is what reaches the entity
        assertEquals(List.of(viewing), await(runAsOrganization(() -> access.explain(TEST_APP_ID, subject, canRead, inItsTenant))).through());
        assertEquals(await(runAsOrganization(() -> access.findGrants(TEST_APP_ID, itsEntity))), await(runAsOrganization(() -> access.findGrants(TEST_APP_ID, inItsTenant))));

        Resource application = new Resource(AuthzConstants.APPLICATION_TYPE, TEST_APP_ID);
        Grant everything = await(runAsOrganization(() -> access.grant(TEST_APP_ID, subject, admin, application)));
        assertTrue(awaitUntil(() -> admitted(ENTITIES_SERVICE, "bulkSave", caller, rows)), "the grant on the application never reached the rows");
        authorize(ENTITIES_SERVICE, "deleteById", caller, row);
        // the application is shared with the other tests, which read the grants made on it
        await(runAsOrganization(() -> access.revoke(TEST_APP_ID, application, everything.id())));
    }

    @Test
    public void aCallNotClearlyNamingOneTenantNeedsTheRoleOnTheApplication() throws Exception {
        String appId = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist("Several tenants " + suffix(), "several tenants", TenantManagement.SYSTEM))).getId();
        String zone = DomainUtil.applicationZone(TEST_ORG_ID, appId);
        Participant runtime = organizationMachine();
        grantRuntime(runtime, appId);
        ObjectC3Type value = new ObjectC3Type().setNamespace("com.acme.reports").setName("Value");
        value.addProperty("id", new StringC3Type());
        value.addProperty("tenantId", new StringC3Type());
        FunctionDefinition ofTicket = new FunctionDefinition().setName("findTicket").addParameter("ticketId", new StringC3Type()).addParameter("tenantId", new StringC3Type());
        ofTicket.setDecorators(List.of(new AuthzCheckC3Decorator().setResourceType("ticket")));
        FunctionDefinition ofCustomer = new FunctionDefinition().setName("findForCustomer").addParameter("customerId", new StringC3Type());
        ofCustomer.setDecorators(List.of(new AuthzCheckC3Decorator().setResourceType(AuthzConstants.TENANT_TYPE).setResourceId("{customerId}")));
        ServiceDefinition reports = ownTypeService("report", "report", AuthzConstants.TENANT_TYPE)
                .addFunction(new FunctionDefinition().setName("updateFrom").addParameter("report", value).addParameter("changes", value))
                .addFunction(new FunctionDefinition().setName("saveAll").addParameter("reports", new ArrayC3Type().setContains(value)))
                .addFunction(new FunctionDefinition().setName("saveAny").addParameter("report", new AnyC3Type()))
                .addFunction(new FunctionDefinition().setName("search").addParameter("example", value))
                .addFunction(new FunctionDefinition().setName("deleteMatching").addParameter("example", value))
                .addFunction(new FunctionDefinition().setName("findForTenants").addParameter("tenantId", new ArrayC3Type().setContains(new StringC3Type())))
                .addFunction(ofTicket)
                .addFunction(ofCustomer);
        for (ServiceDefinition service : List.of(ownTypeService("ticket", "ticket", AuthzConstants.TENANT_TYPE), reports)) {
            await(runAs(runtime, () -> applicationServiceDirectory.register(new ServiceDirectoryEntry().setApplicationId(appId)
                                                                                                       .setZone(zone)
                                                                                                       .setVersion("1.0.0")
                                                                                                       .setServiceDefinition(service))));
        }
        ApplicationParticipantIdentity everywhereIdentity = endUser(appId, null);
        ApplicationParticipantIdentity ownTenantIdentity = endUser(appId, null);
        Participant everywhere = applicationUser(appId, everywhereIdentity);
        Participant ownTenant = applicationUser(appId, ownTenantIdentity);
        String own = ownTenantIdentity.getTenantId();
        String other = everywhereIdentity.getTenantId();
        for (String type : List.of("report", "ticket")) {
            grantOnceDefined(appId, everywhereIdentity, type + ".admin", new Resource(AuthzConstants.APPLICATION_TYPE, appId));
            grantOnceDefined(appId, ownTenantIdentity, type + ".admin", new Resource(AuthzConstants.TENANT_TYPE, own));
        }
        String service = zone + "~com.acme.reports.report";
        assertTrue(awaitUntil(() -> admitted(service, "findTicket", everywhere, List.of("t-1", own)) && admitted(service, "findTicket", ownTenant, List.of("t-1", own))
                           && admitted(service, "findById", everywhere, List.of("r-1")) && admitted(service, "findById", ownTenant, List.of("r-1"))),
                   "the grants never reached their holders");
        Map<String, Object> bare = Map.of("id", "r-1");
        Map<String, Object> unset = Map.of("id", "r-1", "tenantId", "");
        Map<String, Object> mine = Map.of("id", "r-1", "tenantId", own);
        Map<String, Object> theirs = Map.of("id", "r-1", "tenantId", other);

        List<Executable> decisions = new ArrayList<>();
        // clearly one tenant, or an object saved without one: the caller's own tenant is enough
        Map.<String, List<List<Object>>>of("updateFrom", List.of(List.of(bare, bare), List.of(bare, mine), List.of(mine, mine), List.of(unset, unset)),
                                           "saveAll", List.of(List.of(List.of(mine, mine)), List.of(List.of(bare))),
                                           "saveAny", List.of(List.of(mine), List.of(bare), List.of(unset)),
                                           "search", List.of(List.of(mine)),
                                           "deleteMatching", List.of(List.of(mine)),
                                           "findTicket", List.of(List.of("t-1", own)),
                                           "findForCustomer", List.of(List.of(own)))
           .forEach((function, calls) -> calls.forEach(arguments -> {
               decisions.add(() -> assertDecided(true, service, function, ownTenant, arguments));
               decisions.add(() -> assertDecided(true, service, function, everywhere, arguments));
           }));
        // another tenant wherever it is carried, several, a list, or an empty one that could select every tenant
        Map.<String, List<List<Object>>>of("updateFrom", List.of(List.of(bare, theirs), List.of(unset, theirs), List.of(mine, theirs), List.of(mine, unset)),
                                           "saveAll", List.of(List.of(List.of(mine, theirs)), List.of(List.of(theirs))),
                                           "saveAny", List.of(List.of(theirs), List.of(Map.of("report", theirs))),
                                           "search", List.of(List.of(theirs), List.of(unset), List.of(bare)),
                                           "deleteMatching", List.of(List.of(theirs), List.of(unset), List.of(bare)),
                                           "findForTenants", List.of(List.of(List.of(own)), List.of(List.of(own, other)), List.of(List.of())),
                                           "findTicket", List.of(List.of("t-1", other), List.of("t-1", "")),
                                           "findForCustomer", List.of(List.of(other)))
           .forEach((function, calls) -> calls.forEach(arguments -> {
               decisions.add(() -> assertDecided(false, service, function, ownTenant, arguments));
               decisions.add(() -> assertDecided(true, service, function, everywhere, arguments));
           }));
        assertAll(decisions);

        await(runAsOrganization(() -> applicationService.deleteById(appId)));
    }

    private void assertDecided(boolean served, String service, String function, Participant caller, List<Object> arguments) throws Exception {
        assertEquals(served, admitted(service, function, caller, arguments),
                     () -> service.substring(service.lastIndexOf('.') + 1) + "." + function + arguments + " by " + caller);
    }

    private static String readReportsOf(String tenantId) {
        return AuthzUtil.permissionName("report", AuthzConstants.CAN_READ) + " on " + AuthzNameUtil.object(AuthzConstants.TENANT_TYPE, tenantId);
    }

    @Test
    public void aRoleGrantedToATenantIsHeldByEveryUserOfItNowAndLater() throws Exception {
        EntityDefinition person = await(runAsOrganization(() -> testData.createPersonEntityDefinitionIfNotExists())).getLeft();
        Tenant tenant = await(runAsOrganization(() -> tenantService.createTenantIfNotExist(TEST_APP_ID, "Initech " + suffix(), "A customer")));
        ApplicationParticipantIdentity bob = endUser(TEST_APP_ID, tenant.getId());
        Participant early = applicationParticipant(tenant.getId(), bob.getId());
        Subject everyone = new Subject(SubjectType.TENANT, tenant.getId());
        Resource onTenant = new Resource(AuthzConstants.TENANT_TYPE, tenant.getId());
        Resource application = new Resource(AuthzConstants.APPLICATION_TYPE, TEST_APP_ID);
        Resource personHere = new Resource(AuthzConstants.TENANT_DEFINITION_TYPE, AuthzNameUtil.tenantDefinitionId(person.getId(), tenant.getId()));
        String viewerRole = AuthzNameUtil.roleId(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.VIEWER);
        String canRead = AuthzUtil.permissionName(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.CAN_READ);
        List<Object> readRow = List.of(person.getId(), "row-1");
        assertRefused(ENTITIES_SERVICE, "findById", early, readRow, canRead);

        Grant grant = await(runAsOrganization(() -> access.grant(TEST_APP_ID, everyone, viewerRole, onTenant)));

        assertEquals(everyone, grant.subject());
        assertTrue(awaitUntil(() -> admitted(ENTITIES_SERVICE, "findById", early, readRow)), "the tenant's user was never admitted");
        // a user created in the tenant after the grant holds it too, a viewer edits nothing, and another tenant's
        // user holds nothing
        ApplicationParticipantIdentity carol = endUser(TEST_APP_ID, tenant.getId());
        assertTrue(awaitUntil(() -> admitted(ENTITIES_SERVICE, "findById", applicationParticipant(tenant.getId(), carol.getId()), readRow)),
                   "a user created after the grant was never admitted");
        assertRefused(ENTITIES_SERVICE, "bulkUpdate", early, List.of(person.getId(), List.of()),
                      AuthzUtil.permissionName(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.CAN_EDIT));
        String otherTenant = createTenant(TEST_APP_ID);
        ApplicationParticipantIdentity alice = endUser(TEST_APP_ID, otherTenant);
        assertRefused(ENTITIES_SERVICE, "findById", applicationParticipant(otherTenant, alice.getId()), readRow, "@" + otherTenant);

        // the grant is listed once, and explains what each user of the tenant holds
        assertEquals(List.of(grant), await(runAsOrganization(() -> access.findGrants(TEST_APP_ID, onTenant))));
        AccessExplanation explained = await(runAsOrganization(() -> access.explain(TEST_APP_ID, new Subject(SubjectType.USER, bob.getId()), canRead, personHere)));
        assertTrue(explained.allowed());
        assertEquals(List.of(grant), explained.through());
        assertFalse(await(runAsOrganization(() -> access.explain(TEST_APP_ID, new Subject(SubjectType.USER, alice.getId()), canRead, personHere))).through()
                                                                                                                                              .contains(grant));
        // granting it again is the grant already made
        assertEquals(grant, await(runAsOrganization(() -> access.grant(TEST_APP_ID, everyone, viewerRole, onTenant))));
        // a tenant the application has none of is no subject
        String noTenant = "tenant-" + suffix();
        assertEquals("No tenant of the application has id " + noTenant,
                     failure(() -> access.grant(TEST_APP_ID, new Subject(SubjectType.TENANT, noTenant), viewerRole, application)).getMessage());

        await(runAsOrganization(() -> access.revoke(TEST_APP_ID, onTenant, grant.id())));
        assertTrue(awaitUntil(() -> !admitted(ENTITIES_SERVICE, "findById", early, readRow)), "the tenant's user was still admitted after the revoke");

        // deleting the tenant takes back what its users were granted as a whole, wherever it was granted
        Grant everywhere = await(runAsOrganization(() -> access.grant(TEST_APP_ID, everyone, viewerRole, application)));
        assertTrue(await(runAsOrganization(() -> access.findGrants(TEST_APP_ID, application))).contains(everywhere));
        await(runAsOrganization(() -> tenantService.deleteById(TEST_APP_ID, tenant.getId())));
        assertFalse(await(runAsOrganization(() -> access.findGrants(TEST_APP_ID, application))).contains(everywhere));
    }

    @Test
    public void aRoleGrantedToAGroupIsHeldByItsMembersAndTheDefaultGroupHoldsEveryUserFromItsCreation() throws Exception {
        Application application = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist("Groups " + suffix(), "groups", TenantManagement.SYSTEM)));
        String appId = application.getId();
        Resource onApplication = new Resource(AuthzConstants.APPLICATION_TYPE, appId);
        String tenantAdmin = AuthzNameUtil.roleId(AuthzConstants.TENANT_TYPE, AuthzConstants.ADMIN);
        String canReadAccess = AuthzUtil.permissionName(AuthzConstants.TENANT_TYPE, AuthzConstants.CAN_READ_ACCESS);
        // an application has its default group from the start
        List<Group> listed = await(runAsOrganization(() -> access.findGroups(appId, Pageable.ofSize(10)))).getContent();
        assertEquals(1, listed.size());
        Group defaultGroup = listed.getFirst();
        assertTrue(defaultGroup.isDefaultGroup());
        assertEquals(appId, defaultGroup.getApplicationId());
        Subject everyUser = new Subject(SubjectType.GROUP, defaultGroup.getId());
        // the system gives each user a tenant of its own
        ApplicationParticipantIdentity bob = endUser(appId, null);
        Participant early = applicationUser(appId, bob);
        Resource bobsTenant = new Resource(AuthzConstants.TENANT_TYPE, bob.getTenantId());
        assertRefused(TENANT_ADMINISTRATION, "findGrants", early, List.of(), canReadAccess + " on " + AuthzNameUtil.object(AuthzConstants.TENANT_TYPE, bob.getTenantId()));

        Grant grant = await(runAsOrganization(() -> access.grant(appId, everyUser, tenantAdmin, onApplication)));

        // one grant however many users hold it
        assertEquals(everyUser, grant.subject());
        assertEquals(List.of(grant), await(runAsOrganization(() -> access.findGrants(appId, onApplication))));
        assertEquals(grant, await(runAsOrganization(() -> access.grant(appId, everyUser, tenantAdmin, onApplication))));
        // the group's roles are listed for the group, and none of them for a member
        assertEquals(List.of(grant), await(runAsOrganization(() -> access.findSubjectGrants(appId, everyUser))));
        assertEquals(List.of(), await(runAsOrganization(() -> access.findSubjectGrants(appId, new Subject(SubjectType.USER, bob.getId())))));
        assertEquals(List.of(defaultGroup.getId()), await(runAsOrganization(() -> access.findUserGroups(appId, bob.getId()))));
        // each user holds the role in the tenant it is checked on, its own, and a user created after the grant
        // holds it from its creation
        assertTrue(awaitUntil(() -> admitted(TENANT_ADMINISTRATION, "findGrants", early, List.of())), "the user was never admitted to its tenant");
        ApplicationParticipantIdentity carol = endUser(appId, null);
        assertTrue(awaitUntil(() -> admitted(TENANT_ADMINISTRATION, "findGrants", applicationUser(appId, carol), List.of())),
                   "a user created after the grant was never admitted to its tenant");
        AccessExplanation explained = await(runAsOrganization(() -> access.explain(appId, new Subject(SubjectType.USER, bob.getId()), canReadAccess, bobsTenant)));
        assertTrue(explained.allowed());
        assertEquals(List.of(grant), explained.through());
        assertTrue(await(runAsOrganization(() -> access.explain(appId, everyUser, canReadAccess, bobsTenant))).allowed());
        // its members are read a page at a time
        Set<String> members = new HashSet<>();
        String cursor = null;
        do {
            Pageable pageable = Pageable.create(cursor, 1, null);
            CursorPage<ApplicationParticipantIdentity> page = (CursorPage<ApplicationParticipantIdentity>) await(runAsOrganization(() -> access.findGroupMembers(appId, defaultGroup.getId(), pageable)));
            page.getContent().forEach(member -> members.add(member.getId()));
            cursor = page.getCursor();
        } while (cursor != null);
        assertEquals(Set.of(bob.getId(), carol.getId()), members);
        // a user taken out of the default group holds what is granted to it no longer
        await(runAsOrganization(() -> access.removeGroupMember(appId, defaultGroup.getId(), bob.getId())));
        assertTrue(awaitUntil(() -> !admitted(TENANT_ADMINISTRATION, "findGrants", early, List.of())), "the user was still admitted after leaving the default group");
        assertEquals("Group " + defaultGroup.getId() + " is the application's default group, which stays while the application does",
                     failure(() -> access.deleteGroup(appId, defaultGroup.getId())).getMessage());

        // a group of the application's own reaches the users added to it
        Group managers = await(runAsOrganization(() -> access.saveGroup(appId, new Group().setName("Managers").setDescription("Run their tenant"))));
        assertEquals(appId, managers.getApplicationId());
        assertFalse(managers.isDefaultGroup());
        Subject theManagers = new Subject(SubjectType.GROUP, managers.getId());
        Grant toManagers = await(runAsOrganization(() -> access.grant(appId, theManagers, tenantAdmin, onApplication)));
        assertFalse(admitted(TENANT_ADMINISTRATION, "findGrants", early, List.of()), "a user outside the group held what was granted to it");
        await(runAsOrganization(() -> access.addGroupMember(appId, managers.getId(), bob.getId())));
        assertTrue(awaitUntil(() -> admitted(TENANT_ADMINISTRATION, "findGrants", early, List.of())), "a member of the group was never admitted");
        assertEquals(List.of(toManagers),
                     await(runAsOrganization(() -> access.explain(appId, new Subject(SubjectType.USER, bob.getId()), canReadAccess, bobsTenant))).through());
        assertEquals(List.of(managers.getId()), await(runAsOrganization(() -> access.findUserGroups(appId, bob.getId()))));
        // a role the group holds in one tenant alone is listed with the tenant it was granted on
        Grant inOneTenant = await(runAsOrganization(() -> access.grant(appId, theManagers, tenantAdmin, bobsTenant)));
        assertEquals(bobsTenant, inOneTenant.resource());
        assertEquals(Set.of(toManagers, inOneTenant), Set.copyOf(await(runAsOrganization(() -> access.findSubjectGrants(appId, theManagers)))));
        await(runAsOrganization(() -> access.revoke(appId, bobsTenant, inOneTenant.id())));
        assertEquals(List.of(toManagers), await(runAsOrganization(() -> access.findSubjectGrants(appId, theManagers))));
        assertEquals("Managers of a tenant", await(runAsOrganization(() -> access.saveGroup(appId, new Group().setId(managers.getId()).setName("Managers of a tenant")))).getName());
        // a group holds the application's own users
        ApplicationParticipantIdentity alice = endUser(TEST_APP_ID, createTenant(TEST_APP_ID));
        assertEquals("No user of the application has id " + alice.getId(),
                     failure(() -> access.addGroupMember(appId, managers.getId(), alice.getId())).getMessage());
        // an organization's groups and an application's are each granted to, listed and deleted where they belong
        Group ofTheOrganization = await(runAsOrganization(() -> permissions.saveGroup(new Group().setName("Staff " + suffix()))));
        assertEquals("No group of the application has id " + ofTheOrganization.getId(),
                     failure(() -> access.grant(appId, new Subject(SubjectType.GROUP, ofTheOrganization.getId()), tenantAdmin, onApplication)).getMessage());
        assertEquals("No group of the organization has id " + managers.getId(),
                     failure(() -> permissions.deleteGroup(managers.getId())).getMessage());
        assertEquals("No group of the application has id " + managers.getId(),
                     failure(() -> access.deleteGroup(TEST_APP_ID, managers.getId())).getMessage());
        assertTrue(await(runAsOrganization(() -> permissions.findGroups(Pageable.ofSize(1000)))).getContent()
                                                                                                 .stream()
                                                                                                 .allMatch(group -> group.getApplicationId() == null));
        await(runAsOrganization(() -> permissions.deleteGroup(ofTheOrganization.getId())));

        // a group a grant holds stays, and one no grant holds is deleted with its members
        assertInstanceOf(IllegalStateException.class, failure(() -> access.deleteGroup(appId, managers.getId())));
        await(runAsOrganization(() -> access.revoke(appId, onApplication, toManagers.id())));
        await(runAsOrganization(() -> access.deleteGroup(appId, managers.getId())));
        assertTrue(awaitUntil(() -> !admitted(TENANT_ADMINISTRATION, "findGrants", early, List.of())), "the user was still admitted after the group was deleted");
        assertEquals(List.of(defaultGroup.getId()),
                     await(runAsOrganization(() -> access.findGroups(appId, Pageable.ofSize(10)))).getContent().stream().map(Group::getId).toList());
        await(runAsOrganization(() -> applicationService.deleteById(appId)));
    }

    @Test
    public void deletingADefinitionTakesTheGrantsOnItsRowsWithinATenantOutOfTheStore() throws Exception {
        EntityDefinition car = await(runAsOrganization(() -> testData.createCarEntityDefinitionIfNotExists("Deleted" + suffix()))).getLeft();
        String tenantId = createTenant(TEST_APP_ID);
        ApplicationParticipantIdentity bob = endUser(TEST_APP_ID, tenantId);
        String store = AuthzGraphUtil.authzApplicationId(TEST_ORG_ID, TEST_APP_ID);
        String definitionObject = AuthzNameUtil.object(AuthzConstants.ENTITY_DEFINITION_TYPE, car.getId());
        String withinObject = AuthzNameUtil.object(AuthzConstants.TENANT_DEFINITION_TYPE, AuthzNameUtil.tenantDefinitionId(car.getId(), tenantId));
        Grant onRows = await(runAsOrganization(() -> access.grant(TEST_APP_ID, new Subject(SubjectType.USER, bob.getId()),
                                                                  AuthzNameUtil.roleId(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.VIEWER),
                                                                  new Resource(AuthzConstants.TENANT_DEFINITION_TYPE, AuthzNameUtil.idOf(withinObject)))));
        assertFalse(storedOn(store, AuthzNameUtil.bindingObject(withinObject, onRows.roleId())).isEmpty());

        await(runAsOrganization(() -> entityDefinitionService.unPublish(car.getId())));
        await(runAsOrganization(() -> entityDefinitionService.deleteById(car.getId())));

        assertTrue(storedOn(store, definitionObject).isEmpty());
        assertTrue(storedOn(store, withinObject).isEmpty());
        assertTrue(storedOn(store, AuthzNameUtil.bindingObject(withinObject, onRows.roleId())).isEmpty());
    }

    @Test
    public void deletingATenantTakesItsGrantsAndMembershipsOutOfTheStore() throws Exception {
        EntityDefinition person = await(runAsOrganization(() -> testData.createPersonEntityDefinitionIfNotExists())).getLeft();
        Tenant tenant = await(runAsOrganization(() -> tenantService.createTenantIfNotExist(TEST_APP_ID, "Hooli " + suffix(), "A customer")));
        ApplicationParticipantIdentity bob = endUser(TEST_APP_ID, tenant.getId());
        Subject subject = new Subject(SubjectType.USER, bob.getId());
        String store = AuthzGraphUtil.authzApplicationId(TEST_ORG_ID, TEST_APP_ID);
        String tenantObject = AuthzNameUtil.object(AuthzConstants.TENANT_TYPE, tenant.getId());
        String withinObject = AuthzNameUtil.object(AuthzConstants.TENANT_DEFINITION_TYPE, AuthzNameUtil.tenantDefinitionId(person.getId(), tenant.getId()));
        Grant onTenant = await(runAsOrganization(() -> access.grant(TEST_APP_ID, subject, AuthzNameUtil.roleId(AuthzConstants.TENANT_TYPE, AuthzConstants.ADMIN),
                                                                    new Resource(AuthzConstants.TENANT_TYPE, tenant.getId()))));
        Grant onRows = await(runAsOrganization(() -> access.grant(TEST_APP_ID, subject, AuthzNameUtil.roleId(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.VIEWER),
                                                                  new Resource(AuthzConstants.TENANT_DEFINITION_TYPE, AuthzNameUtil.idOf(withinObject)))));
        assertTrue(await(relationships.holds(store, new RelationshipTuple(AuthzNameUtil.object(AuthzConstants.USER_TYPE, bob.getId()), AuthzConstants.MEMBER_RELATION, tenantObject))));

        await(runAsOrganization(() -> tenantService.deleteById(TEST_APP_ID, tenant.getId())));

        assertTrue(storedOn(store, tenantObject).isEmpty());
        assertTrue(storedOn(store, withinObject).isEmpty());
        assertTrue(storedOn(store, AuthzNameUtil.bindingObject(tenantObject, onTenant.roleId())).isEmpty());
        assertTrue(storedOn(store, AuthzNameUtil.bindingObject(withinObject, onRows.roleId())).isEmpty());
    }

    @Test
    public void deletingAnApplicationDeletesItsStoreWithEverythingInIt() throws Exception {
        Application application = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist("Store " + suffix(), "lifecycle", null)));
        String store = AuthzGraphUtil.authzApplicationId(TEST_ORG_ID, application.getId());

        // created with its store, running the kernel model, and the record the worker keeps in step
        AuthzStore record = await(stores.findById(store));
        assertNotNull(record);
        assertEquals(TEST_ORG_ID, record.getOrganizationId());
        assertNotNull(await(storeService.modelId(store)));
        ApplicationParticipantIdentity bob = endUser(application.getId(), "tenant-" + suffix());
        String me = AuthzNameUtil.object(AuthzConstants.USER_TYPE, bob.getId());
        assertTrue(await(relationships.holds(store, AuthzGraphUtil.groupMember(bob.getId(), AuthzGraphUtil.defaultGroupId(TEST_ORG_ID, application.getId())))));
        assertTrue(await(relationships.holds(store, new RelationshipTuple(me, AuthzConstants.MEMBER_RELATION, AuthzNameUtil.object(AuthzConstants.TENANT_TYPE, bob.getTenantId())))));

        await(runAsOrganization(() -> applicationService.deleteById(application.getId())));

        assertNull(await(stores.findById(store)));
        assertThrows(ExecutionException.class, () -> await(storeService.modelId(store)));
    }

    @Test
    public void anApplicationFoundWithoutItsStoreIsProvisioned() throws Exception {
        String name = "Store " + suffix();
        // the record alone, as a caller finds it while the one that created it is still provisioning its store
        Application stored = new Application(name, "lifecycle");
        stored.setId(DomainUtil.slugifyId(name));
        stored.setOrganizationId(TEST_ORG_ID);
        stored.setTenantManagement(TenantManagement.TENANT_ADMINISTRATORS);
        await(applicationRepository.createSync(stored, TEST_ORG_ID));
        String store = AuthzGraphUtil.authzApplicationId(TEST_ORG_ID, stored.getId());
        assertNull(await(stores.findById(store)));

        Application found = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist(name, "lifecycle", null)));
        try {
            assertEquals(stored.getId(), found.getId());
            assertNotNull(await(stores.findById(store)));
            assertNotNull(await(storeService.modelId(store)));
        } finally {
            await(runAsOrganization(() -> applicationService.deleteById(found.getId())));
        }
    }

    @Test
    public void anApplicationCreatedAgainIsPlacedInTheStoreItsNameWasLeft() throws Exception {
        String name = "Store " + suffix();
        Application application = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist(name, "lifecycle", null)));
        String store = AuthzGraphUtil.authzApplicationId(TEST_ORG_ID, application.getId());
        RelationshipTuple placed = new RelationshipTuple(AuthzConstants.EVERYONE, AuthzConstants.PLACED_RELATION, AuthzNameUtil.object(AuthzConstants.APPLICATION_TYPE, store));
        await(runAsOrganization(() -> applicationService.deleteById(application.getId())));

        // a create of the id whose provisioning failed and whose rollback could not delete the store left it,
        // running a model and holding nothing
        AuthzModel model = await(directory.findSystemDefinitions().map(system -> generator.applicationModel(system, List.of())));
        await(storeService.ensureStore(store).compose(id -> rolePermissions.ensureModelWithRoles(store, model)));
        assertFalse(await(relationships.holds(store, placed)));

        Application again = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist(name, "lifecycle", null)));
        try {
            assertEquals(application.getId(), again.getId());
            assertTrue(await(relationships.holds(store, placed)));
        } finally {
            await(runAsOrganization(() -> applicationService.deleteById(again.getId())));
        }
    }

    @Test
    public void everyPermissionOfAnApplicationHeldIsHeldThroughAGrant() throws Exception {
        Application application = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist("Ungranted " + suffix(), "ungranted", TenantManagement.SYSTEM)));
        String appId = application.getId();
        String tenantAdmin = AuthzNameUtil.roleId(AuthzConstants.TENANT_TYPE, AuthzConstants.ADMIN);
        // each a user of a tenant of its own and a member of the application's default group: one granted no role,
        // one granted a role itself, and one holding the role granted to its tenant's users
        ApplicationParticipantIdentity ungranted = endUser(appId, null);
        ApplicationParticipantIdentity granted = endUser(appId, null);
        ApplicationParticipantIdentity ofGrantedTenant = endUser(appId, null);
        await(runAsOrganization(() -> access.grant(appId, new Subject(SubjectType.USER, granted.getId()), tenantAdmin,
                                                   new Resource(AuthzConstants.TENANT_TYPE, granted.getTenantId()))));
        await(runAsOrganization(() -> access.grant(appId, new Subject(SubjectType.TENANT, ofGrantedTenant.getTenantId()), tenantAdmin,
                                                   new Resource(AuthzConstants.TENANT_TYPE, ofGrantedTenant.getTenantId()))));
        Set<String> permissions = new HashSet<>();
        await(runAsOrganization(() -> access.findPermissions(appId))).values().forEach(permissions::addAll);

        List<String> heldByTheUngranted = new ArrayList<>();
        List<String> heldByTheGranted = new ArrayList<>();
        List<String> heldThroughNoGrant = new ArrayList<>();
        for (ApplicationParticipantIdentity user : List.of(ungranted, granted, ofGrantedTenant)) {
            Subject subject = new Subject(SubjectType.USER, user.getId());
            for (Resource resource : List.of(new Resource(AuthzConstants.TENANT_TYPE, user.getTenantId()),
                                             new Resource(AuthzConstants.APPLICATION_TYPE, appId))) {
                for (String permission : permissions) {
                    AccessExplanation explained = await(runAsOrganization(() -> access.explain(appId, subject, permission, resource)));
                    String asked = permission + " on " + resource.type();
                    if (explained.allowed() && user == ungranted) {
                        heldByTheUngranted.add(asked);
                    } else if (explained.allowed()) {
                        heldByTheGranted.add(asked);
                        if (explained.through().isEmpty()) {
                            heldThroughNoGrant.add(asked);
                        }
                    }
                }
            }
        }

        assertEquals(List.of(), heldByTheUngranted, "being a user of a tenant or a member of a group gives no permission");
        assertFalse(heldByTheGranted.isEmpty());
        assertEquals(List.of(), heldThroughNoGrant, "every permission a user holds is explained by a grant");
        await(runAsOrganization(() -> applicationService.deleteById(appId)));
    }

    private Set<String> roleIds() throws Exception {
        Set<String> ret = new HashSet<>();
        for (RoleDefinition role : await(runAsOrganization(() -> access.findRoles(TEST_APP_ID)))) {
            ret.add(role.id());
        }
        return ret;
    }

    private RoleDefinition role(String id) throws Exception {
        return await(runAsOrganization(() -> access.findRoles(TEST_APP_ID))).stream()
                                                                             .filter(role -> id.equals(role.id()))
                                                                             .findFirst()
                                                                             .orElseThrow();
    }

    private ApplicationParticipantIdentity endUser(String applicationId, String tenantId) throws Exception {
        ApplicationParticipantIdentity user = new ApplicationParticipantIdentity();
        user.setEmail("end-user-" + suffix() + "@kinotic.test");
        user.setDisplayName("End User");
        user.setOrganizationId(TEST_ORG_ID);
        user.setApplicationId(applicationId);
        user.setTenantId(tenantId);
        return await(identityService.createUser(user, "End-User-1"));
    }

    // grants a user a role of one of the application's own types, which the store defines once it reconciles to the
    // model the service's registration implies
    private void grantOnceDefined(String applicationId, ApplicationParticipantIdentity user, String roleId, Resource resource) throws Exception {
        assertTrue(awaitUntil(() -> {
            boolean granted;
            try {
                await(runAsOrganization(() -> access.grant(applicationId, new Subject(SubjectType.USER, user.getId()), roleId, resource)));
                granted = true;
            } catch (ExecutionException undefined) {
                granted = false;
            }
            return granted;
        }), roleId + " was never grantable in the application's store");
    }

    // a service of an application's own resource type, with a function reading one resource by its id
    private static ServiceDefinition ownTypeService(String name, String type, String parent) {
        ServiceDefinition ret = new ServiceDefinition().setNamespace("com.acme.reports").setName(name);
        ret.setDecorators(List.of(new AuthzResourceC3Decorator().setResourceType(type).setParent(parent)));
        return ret.addFunction(new FunctionDefinition().setName("findById").addParameter("id", new StringC3Type()));
    }

    private static Participant applicationUser(String applicationId, ApplicationParticipantIdentity identity) {
        return new DefaultApplicationParticipant(identity.getId(), TEST_ORG_ID, applicationId, identity.getTenantId(),
                                                 Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY, ParticipantConstants.PARTICIPANT_TYPE_USER),
                                                 List.of("USER"));
    }

    // a role of the application's own holding the given permissions
    private static RoleDefinition bundling(String name, String... permissions) {
        return new RoleDefinition(null, name + " " + suffix(), null, false, null, null, Set.of(permissions), Map.of(), false);
    }

    private Throwable failure(java.util.function.Supplier<Future<?>> call) {
        return assertThrows(ExecutionException.class, () -> await(runAsOrganization(call::get))).getCause();
    }
}
