package org.kinotic.test.tests.core.authz;

import io.vertx.core.Future;
import org.junit.jupiter.api.Test;
import org.kinotic.authz.api.config.KinoticAuthzProperties;
import org.kinotic.authz.api.model.AuthzModel;
import org.kinotic.authz.api.model.AuthzNameUtil;
import org.kinotic.authz.api.model.Consistency;
import org.kinotic.authz.api.model.Grant;
import org.kinotic.authz.api.model.RelationshipTuple;
import org.kinotic.authz.api.model.Resource;
import org.kinotic.authz.api.model.Subject;
import org.kinotic.authz.api.model.SubjectType;
import org.kinotic.authz.api.services.AccessCheckService;
import org.kinotic.authz.api.services.AuthzModelGenerator;
import org.kinotic.authz.api.services.AuthzStoreService;
import org.kinotic.authz.api.services.RelationshipService;
import org.kinotic.authz.api.services.RolePermissionsService;
import org.kinotic.core.api.directory.ServiceDirectory;
import org.kinotic.core.api.exceptions.AlreadyExistsException;
import org.kinotic.core.api.exceptions.AuthorizationException;
import org.kinotic.core.api.security.Participant;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.model.AuthzModelRevision;
import org.kinotic.domain.api.model.AuthzStore;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.model.ReconcileState;
import org.kinotic.domain.api.model.TenantManagement;
import org.kinotic.domain.api.model.persistence.EntityDefinition;
import org.kinotic.domain.api.model.persistence.idl.decorators.MultiTenancyType;
import org.kinotic.domain.api.model.persistence.idl.decorators.TenantIdDecorator;
import org.kinotic.domain.api.model.security.AuthType;
import org.kinotic.domain.api.model.security.PendingSignUp;
import org.kinotic.domain.api.model.security.identity.ApplicationParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.OrganizationParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.UserParticipantIdentity;
import org.kinotic.domain.api.model.security.participant.DefaultApplicationParticipant;
import org.kinotic.domain.api.model.security.participant.DefaultOrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.repositories.AuthzStoreRepository;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.repositories.EntityDefinitionRepository;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.api.services.security.SignUpService;
import org.kinotic.domain.internal.api.repositories.PendingSignUpRepository;
import org.kinotic.idl.api.schema.ObjectC3Type;
import org.kinotic.idl.api.schema.StringC3Type;
import org.kinotic.domain.api.utils.AuthzGraphUtil;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.grind.api.model.JobOwner;
import org.kinotic.grind.api.services.JobService;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.services.ApplicationService;
import org.kinotic.management.api.services.EntityDefinitionService;
import org.kinotic.management.api.services.ProjectService;
import org.kinotic.management.api.services.security.ApplicationAccessService;
import org.kinotic.management.internal.api.services.ApplicationStoreProvisioner;
import org.kinotic.management.internal.api.services.security.OrganizationGraphSeedJob;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.kinotic.test.support.sample.TestDataService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies the system store's graph follows the lifecycle writes: an organization, an application, a project,
 * an entity definition and a user each take their place in it as part of the write that creates them and leave
 * it with the write that deletes them; the built-in roles bundle what the system model has; and the user who
 * signs an organization up administers it, which a check through the model answers. An application provisioned
 * while it holds users is given them, as one a migration seeded is by the seed job, and where the deployment
 * keeps prior access, the users of an application stored before the graph are granted its rows, those of one created
 * since are granted nothing, and an organization's members administer it. An organization created under
 * the id of a deleted one starts with none of its users, and a project deleted and created at once is stored only
 * with its place in the graph.
 */
@SpringBootTest
public class GraphSyncTests extends KinoticTestBase {

    private static final String TENANT_ID_FIELD = "tenantId";
    private static final String ENTITIES_SERVICE = DomainUtil.APP_API_ZONE + "~org.kinotic.persistence.api.services.JsonEntitiesRepository";

    @Autowired
    private KinoticAuthzProperties authzProperties;

    @Autowired
    private OrganizationGraphSeedJob organizationGraphSeedJob;

    @Autowired
    private JobService jobService;

    @Autowired
    private ApplicationAccessService access;

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private OrganizationService organizationService;

    @Autowired
    private ProjectService projectService;

    @Autowired
    private EntityDefinitionService entityDefinitionService;

    @Autowired
    private ParticipantIdentityService identityService;

    @Autowired
    private SignUpService signUpService;

    @Autowired
    private PendingSignUpRepository pendingSignUps;

    @Autowired
    private RelationshipService relationships;

    @Autowired
    private AccessCheckService accessChecks;

    @Autowired
    private RolePermissionsService rolePermissions;

    @Autowired
    private AuthzStoreService storeService;

    @Autowired
    private AuthzModelGenerator modelGenerator;

    @Autowired
    private ServiceDirectory serviceDirectory;

    @Autowired
    private AuthzStoreRepository stores;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private EntityDefinitionRepository entityDefinitionRepository;

    @Autowired
    private TestDataService testDataService;

    @Test
    public void lifecycleWritesPlaceEachRecordInTheGraphAndDeletesRemoveIt() throws Exception {
        String suffix = suffix();
        Application application = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist("Graph Sync " + suffix, "graph sync", null)));
        RelationshipTuple applicationInOrganization = new RelationshipTuple(AuthzNameUtil.object(AuthzConstants.ORGANIZATION_TYPE, TEST_ORG_ID),
                                                                            AuthzConstants.ORGANIZATION_TYPE,
                                                                            AuthzNameUtil.object(AuthzConstants.APPLICATION_TYPE, AuthzGraphUtil.authzApplicationId(application.getOrganizationId(), application.getId())));
        assertTrue(holds(applicationInOrganization), "the application is in its organization");
        // ensuring an application that exists writes nothing twice and fails on nothing
        await(runAsOrganization(() -> applicationService.createApplicationIfNotExist("Graph Sync " + suffix, "graph sync", null)));

        Project project = new Project();
        project.setOrganizationId(TEST_ORG_ID);
        project.setApplicationId(application.getId());
        project.setName("graph-sync-project");
        Project created = await(runAsOrganization(() -> projectService.createProjectIfNotExist(project)));
        RelationshipTuple projectInApplication = new RelationshipTuple(AuthzNameUtil.object(AuthzConstants.APPLICATION_TYPE, AuthzGraphUtil.authzApplicationId(application.getOrganizationId(), application.getId())),
                                                                       AuthzConstants.APPLICATION_TYPE,
                                                                       AuthzNameUtil.object(ProjectService.RESOURCE_TYPE, AuthzGraphUtil.authzId(ProjectService.RESOURCE_TYPE, TEST_ORG_ID, created.getId())));
        assertTrue(holds(projectInApplication), "the project is in its application");

        EntityDefinition definition = definition(application.getId(), created.getId(), suffix);
        EntityDefinition saved = await(runAsOrganization(() -> entityDefinitionService.create(definition)));
        RelationshipTuple definitionInApplication = new RelationshipTuple(AuthzNameUtil.object(AuthzConstants.APPLICATION_TYPE, AuthzGraphUtil.authzApplicationId(application.getOrganizationId(), application.getId())),
                                                                          AuthzConstants.APPLICATION_TYPE,
                                                                          AuthzNameUtil.object(EntityDefinitionService.RESOURCE_TYPE, saved.getId()));
        assertTrue(holds(definitionInApplication), "the entity definition is in its application");

        await(runAsOrganization(() -> entityDefinitionService.deleteById(saved.getId())));
        assertFalse(holds(definitionInApplication), "a deleted entity definition leaves the graph");
        await(runAsOrganization(() -> projectService.deleteById(created.getId())));
        assertFalse(holds(projectInApplication), "a deleted project leaves the graph");
    }

    @Test
    public void anOrganizationCreatedUnderADeletedOnesIdStartsWithNoneOfItsUsers() throws Exception {
        String name = "Left Org " + suffix();
        Organization first = await(organizationService.createSync(new Organization().setName(name).setDescription("graph sync")));
        OrganizationParticipantIdentity founder = member(first.getId(), "left-founder");
        // a sign-up rolled back while the engine fails leaves this: a founder whose organization's record is gone
        await(organizationService.deleteByIdSync(first.getId()));
        assertNotNull(await(identityService.findById(founder.getId())));

        Organization second = await(organizationService.createSync(new Organization().setName(name).setDescription("graph sync")));

        assertEquals(first.getId(), second.getId());
        assertNull(await(identityService.findById(founder.getId())), "the deleted organization's user is a user of the new one");
        assertTrue(holds(new RelationshipTuple(AuthzNameUtil.SYSTEM_OBJECT, AuthzConstants.SYSTEM_TYPE,
                                               AuthzNameUtil.object(AuthzConstants.ORGANIZATION_TYPE, second.getId()))),
                   "the organization is under the system");
        assertInstanceOf(AlreadyExistsException.class,
                         assertThrows(ExecutionException.class,
                                      () -> await(organizationService.createSync(new Organization().setName(name)))).getCause());
    }

    @Test
    public void aProjectDeletedAndCreatedAtOnceIsStoredOnlyWithItsPlaceInTheGraph() throws Exception {
        String suffix = suffix();
        Application application = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist("Graph Race " + suffix, "graph sync", null)));
        for (int i = 0; i < 5; i++) {
            String name = "graph-race-" + suffix + "-" + i;
            Project created = await(runAsOrganization(() -> projectService.createSync(project(application, name))));
            RelationshipTuple projectInApplication = new RelationshipTuple(AuthzNameUtil.object(AuthzConstants.APPLICATION_TYPE, AuthzGraphUtil.authzApplicationId(application.getOrganizationId(), application.getId())),
                                                                           AuthzConstants.APPLICATION_TYPE,
                                                                           AuthzNameUtil.object(ProjectService.RESOURCE_TYPE, AuthzGraphUtil.authzId(ProjectService.RESOURCE_TYPE, TEST_ORG_ID, created.getId())));

            Future<Void> deletion = runAsOrganization(() -> projectService.deleteByIdSync(created.getId()));
            // refused when it finds the project still stored
            Future<Project> creation = runAsOrganization(() -> projectService.createSync(project(application, name)));
            await(deletion);
            await(creation.otherwiseEmpty());

            boolean stored = await(runAsOrganization(() -> projectService.findById(created.getId()))) != null;
            assertEquals(stored, holds(projectInApplication), "a stored project is in its application, and a deleted one is not");
        }
    }

    @Test
    public void aProjectFoundWhileItsIdMovesToAnotherApplicationIsPlacedOnlyWhereItIsStored() throws Exception {
        String suffix = suffix();
        Application first = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist("Graph Move A " + suffix, "graph sync", null)));
        Application second = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist("Graph Move B " + suffix, "graph sync", null)));
        for (int i = 0; i < 5; i++) {
            String name = "graph-move-" + suffix + "-" + i;
            Project created = await(runAsOrganization(() -> projectService.createSync(project(first, name))));
            String object = AuthzNameUtil.object(ProjectService.RESOURCE_TYPE, AuthzGraphUtil.authzId(ProjectService.RESOURCE_TYPE, TEST_ORG_ID, created.getId()));

            // refused when it finds the project stored by the second application
            Future<Project> found = runAsOrganization(() -> projectService.createProjectIfNotExist(project(first, name)));
            Project underTheSameId = project(second, name);
            underTheSameId.setId(created.getId());
            Future<Project> moved = runAsOrganization(() -> projectService.deleteByIdSync(created.getId()))
                    .compose(v -> runAsOrganization(() -> projectService.createSync(underTheSameId)));
            await(found.otherwiseEmpty());
            await(moved.otherwiseEmpty());

            Project stored = await(runAsOrganization(() -> projectService.findById(created.getId())));
            for (Application application : List.of(first, second)) {
                RelationshipTuple inApplication = new RelationshipTuple(AuthzNameUtil.object(AuthzConstants.APPLICATION_TYPE, AuthzGraphUtil.authzApplicationId(application.getOrganizationId(), application.getId())),
                                                                        AuthzConstants.APPLICATION_TYPE,
                                                                        object);
                assertEquals(stored != null && stored.getApplicationId().equals(application.getId()), holds(inApplication),
                             "a project is in the application storing it and in no other");
            }
        }
    }

    private static Project project(Application application, String name) {
        Project ret = new Project();
        ret.setOrganizationId(TEST_ORG_ID);
        ret.setApplicationId(application.getId());
        ret.setName(name);
        return ret;
    }

    @Test
    public void aNewApplicationUserJoinsItsApplication() throws Exception {
        // an application user takes its application's tenant policy, so the application must exist; the system gives
        // each of its users a tenant of its own
        Application application = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist("Graph Sync Users " + suffix(), "graph sync", TenantManagement.SYSTEM)));
        UserParticipantIdentity endUser = await(identityService.createUser(user(TEST_ORG_ID, application.getId()), "Graph-sync-1"));
        String store = AuthzGraphUtil.authzApplicationId(application.getOrganizationId(), application.getId());
        assertTrue(await(relationships.holds(store, AuthzGraphUtil.groupMember(endUser.getId(), AuthzGraphUtil.defaultGroupId(TEST_ORG_ID, application.getId())))),
                   "an application user is a member of its application's default group, in the application's own store");
    }

    @Test
    public void anApplicationWhoseUsersShareATenantIsProvisionedWithThem() throws Exception {
        String name = "Graph Sync Tenants " + suffix();
        Application application = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist(name, "graph sync", null)));
        String store = AuthzGraphUtil.authzApplicationId(application.getOrganizationId(), application.getId());
        String tenant = AuthzNameUtil.object(AuthzConstants.TENANT_TYPE, "tenant-" + suffix());
        List<String> users = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            ApplicationParticipantIdentity user = (ApplicationParticipantIdentity) user(TEST_ORG_ID, application.getId());
            user.setTenantId(AuthzNameUtil.idOf(tenant));
            users.add(AuthzGraphUtil.authzUser(await(identityService.createUser(user, "Graph-sync-1")).getId()));
        }
        // taken out of the store, the users are held by their records alone, as those a migration seeds are, and
        // an application whose store has no record is one still to be provisioned
        for (String user : users) {
            await(relationships.remove(store, List.of(new RelationshipTuple(user, AuthzConstants.MEMBER_RELATION, tenant))));
        }
        await(stores.deleteByIdSync(store));

        // both users place the one tenant under the application
        await(runAsOrganization(() -> applicationService.createApplicationIfNotExist(name, "graph sync", null)));

        for (String user : users) {
            assertTrue(await(relationships.holds(store, new RelationshipTuple(user, AuthzConstants.MEMBER_RELATION, tenant))),
                       "a user the application holds is a member of its tenant");
        }
    }

    @Test
    public void anApplicationProvisionedWithPriorAccessGrantsEveryUserTheRowsOfItsDefinitions() throws Exception {
        String suffix = suffix();
        String name = "Graph Prior Access " + suffix;
        Application application = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist(name, "graph sync", null)));
        String appId = application.getId();
        Project project = await(runAsOrganization(() -> projectService.createSync(project(application, "graph-prior-" + suffix))));
        EntityDefinition person = await(runAsOrganization(() -> entityDefinitionService.create(definition(appId, project.getId(), suffix))));
        Participant bob = endUser(appId, "tenant-" + suffix);
        List<Object> row = List.of(person.getId(), "row-1");
        assertFalse(admitted(ENTITIES_SERVICE, "findById", bob, row), "a user holding no role read a row");
        // an application whose store has no record is one still to be provisioned, as one stored before the graph is
        await(stores.deleteByIdSync(AuthzGraphUtil.authzApplicationId(TEST_ORG_ID, appId)));

        authzProperties.getAuthz().setSeedPriorAccess(true);
        try {
            await(runAsOrganization(() -> applicationService.createApplicationIfNotExist(name, "graph sync", null)));
        } finally {
            authzProperties.getAuthz().setSeedPriorAccess(false);
        }

        // the user it held, and one who signs up afterwards, each read, edit and delete rows within its own tenant
        assertTrue(awaitUntil(() -> admitted(ENTITIES_SERVICE, "findById", bob, row)), "the application's user was never admitted to its rows");
        authorize(ENTITIES_SERVICE, "bulkUpdate", bob, List.of(person.getId(), List.of(Map.of("id", "row-1"))));
        authorize(ENTITIES_SERVICE, "deleteById", bob, row);
        Participant carol = endUser(appId, "tenant-later-" + suffix);
        assertTrue(awaitUntil(() -> admitted(ENTITIES_SERVICE, "findById", carol, row)), "a user created afterwards was never admitted to its rows");
        // one grant to the application's default group, which its administrator finds on the application and revokes
        Resource onApplication = new Resource(AuthzConstants.APPLICATION_TYPE, appId);
        List<Grant> grants = await(runAsOrganization(() -> access.findGrants(appId, onApplication)));
        assertEquals(1, grants.size());
        assertEquals(new Subject(SubjectType.GROUP, AuthzGraphUtil.defaultGroupId(TEST_ORG_ID, appId)), grants.getFirst().subject());
        assertEquals(AuthzNameUtil.roleId(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.ADMIN), grants.getFirst().roleId());
        await(runAsOrganization(() -> access.revoke(appId, onApplication, grants.getFirst().id())));
        assertTrue(awaitUntil(() -> !admitted(ENTITIES_SERVICE, "findById", bob, row)), "the user was still admitted after the revoke");
    }

    @Test
    public void anApplicationCreatedWhilePriorAccessIsKeptStartsWithNoGrant() throws Exception {
        String suffix = suffix();
        authzProperties.getAuthz().setSeedPriorAccess(true);
        Application first;
        Application second;
        try {
            // what the CLI and a coding agent create an application with, and what the portal does
            first = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist("Graph New " + suffix, "graph sync", null)));
            Application portal = new Application("Graph New Sync " + suffix, "graph sync");
            portal.setOrganizationId(TEST_ORG_ID);
            portal.setTenantManagement(TenantManagement.TENANT_ADMINISTRATORS);
            second = await(runAsOrganization(() -> applicationService.createSync(portal)));
        } finally {
            authzProperties.getAuthz().setSeedPriorAccess(false);
        }

        for (Application application : List.of(first, second)) {
            String appId = application.getId();
            Resource onApplication = new Resource(AuthzConstants.APPLICATION_TYPE, appId);
            assertEquals(List.of(), await(runAsOrganization(() -> access.findGrants(appId, onApplication))),
                         "an application starts with no grant");
            Project project = await(runAsOrganization(() -> projectService.createSync(project(application, "graph-new-" + appId))));
            EntityDefinition person = await(runAsOrganization(() -> entityDefinitionService.create(definition(appId, project.getId(), suffix))));
            Participant bob = endUser(appId, "tenant-" + suffix);
            assertFalse(admitted(ENTITIES_SERVICE, "findById", bob, List.of(person.getId(), "row-1")), "a user of a new application read a row");
        }
    }

    @Test
    public void anApplicationBeingDeletedIsGivenNoStoreAgain() throws Exception {
        String suffix = suffix();
        Application application = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist("Graph Deleting " + suffix, "graph sync", null)));
        String store = AuthzGraphUtil.authzApplicationId(TEST_ORG_ID, application.getId());
        Project project = await(runAsOrganization(() -> projectService.createSync(project(application, "graph-deleting-" + suffix))));
        EntityDefinition person = await(runAsOrganization(() -> entityDefinitionService.create(definition(application.getId(), project.getId(), suffix))));
        endUser(application.getId(), "tenant-" + suffix);
        // one a server without the graph failed to delete is marked, holds what the delete left and has no store
        await(applicationRepository.markDeleting(new ApplicationKey(TEST_ORG_ID, application.getId())));
        await(storeService.deleteStore(store));
        await(stores.deleteByIdSync(store));
        RelationshipTuple placement = ApplicationStoreProvisioner.containment(TEST_ORG_ID, application.getId());
        await(relationships.remove(AuthzStoreService.SYSTEM, List.of(placement)));
        Application stored = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist("Graph Stored " + suffix, "graph sync", null)));
        String storedStore = AuthzGraphUtil.authzApplicationId(TEST_ORG_ID, stored.getId());
        await(stores.deleteByIdSync(storedStore));

        await(jobService.run(organizationGraphSeedJob.createJobDefinition(), JobOwner.system()).completion());

        assertNotNull(await(stores.findById(storedStore)), "the job gives an application with no store one");
        assertNull(await(stores.findById(store)), "the job gave an application being deleted a store");
        // a delete that failed is run again by an administrator, who is checked on the application through its organization
        assertTrue(holds(placement), "the application being deleted is under its organization");
        await(runAsOrganization(() -> applicationService.deleteById(application.getId())));
        assertNull(await(applicationRepository.findById(application.getId(), TEST_ORG_ID)));
        assertNull(await(entityDefinitionRepository.findById(person.getId(), TEST_ORG_ID)));
    }

    @Test
    public void anOrganizationPlacedWithPriorAccessIsAdministeredByEveryEnabledMember() throws Exception {
        String suffix = suffix();
        OrganizationParticipant founder = signedUp(suffix);
        String organizationId = founder.getOrganizationId();
        OrganizationParticipantIdentity joined = new OrganizationParticipantIdentity();
        joined.setOrganizationId(organizationId);
        joined.setEmail("graph-member-" + suffix + "@kinotic.test");
        joined.setDisplayName("Graph Member");
        String member = AuthzGraphUtil.authzUser(await(identityService.createUser(joined, "Graph-sync-1")).getId());
        String organization = AuthzNameUtil.object(AuthzConstants.ORGANIZATION_TYPE, organizationId);
        RelationshipTuple memberEditsApplications = new RelationshipTuple(member, "application_can_edit", organization);
        assertFalse(await(accessChecks.check(AuthzStoreService.SYSTEM, memberEditsApplications, Consistency.HIGHER_CONSISTENCY)));
        // taken off the system, the organization is held by its record alone, as one stored before the graph is
        await(relationships.remove(AuthzStoreService.SYSTEM, List.of(AuthzGraphUtil.organizationContainment(organizationId))));

        authzProperties.getAuthz().setSeedPriorAccess(true);
        try {
            await(jobService.run(organizationGraphSeedJob.createJobDefinition(), JobOwner.system()).completion());
        } finally {
            authzProperties.getAuthz().setSeedPriorAccess(false);
        }

        assertTrue(holds(AuthzGraphUtil.organizationContainment(organizationId)), "the organization is under the system again");
        assertTrue(await(accessChecks.check(AuthzStoreService.SYSTEM, memberEditsApplications, Consistency.HIGHER_CONSISTENCY)),
                   "a member the organization held administers it");
        assertTrue(await(accessChecks.check(AuthzStoreService.SYSTEM,
                                            new RelationshipTuple(AuthzGraphUtil.authzUser(founder.getId()), "application_can_edit", organization),
                                            Consistency.HIGHER_CONSISTENCY)));
    }

    @Test
    public void builtInRolesBundleWhatTheSystemModelHas() throws Exception {
        AuthzModel model = modelFromDirectory();
        assertTrue(awaitUntil(() -> reconciledTo(model.hash())), "the system store never reconciled to the directory's model");

        assertTrue(model.roles().get("project.editor").contains("project_can_edit"));
        assertTrue(model.roles().get(AuthzConstants.ORGANIZATION_ADMIN_ROLE).containsAll(
                Set.of("project_can_delete", "entity_definition_can_delete", "application_can_edit")));
        for (Map.Entry<String, Set<String>> role : model.roles().entrySet()) {
            Set<String> bundled = await(rolePermissions.findRolePermissions(AuthzStoreService.SYSTEM, role.getKey())).permissions();
            assertEquals(role.getValue(), bundled, "role " + role.getKey() + " bundles what the model has");
        }
    }

    @Test
    public void signingUpMakesTheCreatorTheOrganizationsAdmin() throws Exception {
        String suffix = suffix();
        AuthzModel model = modelFromDirectory();
        assertTrue(awaitUntil(() -> reconciledTo(model.hash())), "the system store never reconciled to the directory's model");
        await(storeService.ensureModel(AuthzStoreService.SYSTEM, model));

        OrganizationParticipant admin = signedUp(suffix);
        String organizationId = admin.getOrganizationId();
        String user = AuthzGraphUtil.authzUser(admin.getId());
        String organization = AuthzNameUtil.object(AuthzConstants.ORGANIZATION_TYPE, organizationId);

        assertTrue(holds(new RelationshipTuple(AuthzNameUtil.SYSTEM_OBJECT, AuthzConstants.SYSTEM_TYPE, organization)),
                   "the organization is under the system");

        // the binding of the organization admin role reaches the organization and everything created inside it
        assertTrue(await(accessChecks.check(AuthzStoreService.SYSTEM, new RelationshipTuple(user, "application_can_edit", organization), Consistency.HIGHER_CONSISTENCY)));
        Application application = await(runAs(admin, () -> applicationService.createApplicationIfNotExist("Graph Admin App", "graph sync", null)));
        String applicationObject = AuthzNameUtil.object(AuthzConstants.APPLICATION_TYPE, AuthzGraphUtil.authzApplicationId(application.getOrganizationId(), application.getId()));
        assertTrue(await(accessChecks.check(AuthzStoreService.SYSTEM, new RelationshipTuple(user, "application_can_edit", applicationObject), Consistency.HIGHER_CONSISTENCY)));
        assertTrue(await(accessChecks.check(AuthzStoreService.SYSTEM, new RelationshipTuple(user, "project_can_delete", applicationObject), Consistency.HIGHER_CONSISTENCY)));
        // and nothing outside the organization
        assertFalse(await(accessChecks.check(AuthzStoreService.SYSTEM, new RelationshipTuple(user, "application_can_edit",
                                                                    AuthzNameUtil.object(AuthzConstants.ORGANIZATION_TYPE, TEST_ORG_ID)), Consistency.HIGHER_CONSISTENCY)));
    }

    @Test
    public void aDefinitionNamingAnotherOrganizationIsRefusedWithThatOrganizationsLeftAsItIs() throws Exception {
        String suffix = suffix();
        Application application = await(runAsOrganization(() -> applicationService.createApplicationIfNotExist("Graph Cross " + suffix, "graph sync", null)));
        Project project = await(runAsOrganization(() -> projectService.createSync(project(application, "graph-cross-" + suffix))));
        EntityDefinition saved = await(runAsOrganization(() -> entityDefinitionService.create(definition(application.getId(), project.getId(), suffix))));
        RelationshipTuple definitionInApplication = new RelationshipTuple(AuthzNameUtil.object(AuthzConstants.APPLICATION_TYPE, AuthzGraphUtil.authzApplicationId(TEST_ORG_ID, application.getId())),
                                                                          AuthzConstants.APPLICATION_TYPE,
                                                                          AuthzNameUtil.object(EntityDefinitionService.RESOURCE_TYPE, saved.getId()));
        assertTrue(holds(definitionInApplication));
        String definitionObject = AuthzNameUtil.object(EntityDefinitionService.RESOURCE_TYPE, saved.getId());
        await(relationships.bind(AuthzStoreService.SYSTEM, "entity_definition.viewer",
                                 AuthzNameUtil.object(AuthzConstants.USER_TYPE, "graph-cross-reader-" + suffix), definitionObject));
        assertEquals(1, await(relationships.findGrants(AuthzStoreService.SYSTEM, definitionObject)).size());

        // another organization's administrator, with an application and a project of the same ids in its own
        OrganizationParticipant outsider = signedUp(suffix);
        await(runAs(outsider, () -> applicationService.createApplicationIfNotExist("Graph Cross " + suffix, "graph sync", null)));
        Project theirs = project(application, "graph-cross-" + suffix);
        theirs.setOrganizationId(outsider.getOrganizationId());
        Project theirProject = await(runAs(outsider, () -> projectService.createSync(theirs)));

        // names the first organization, whose definition of the id it would otherwise take out of the graph
        EntityDefinition crossing = definition(application.getId(), theirProject.getId(), suffix);
        assertInstanceOf(AuthorizationException.class,
                         assertThrows(ExecutionException.class, () -> await(runAs(outsider, () -> entityDefinitionService.create(crossing)))).getCause());
        assertTrue(holds(definitionInApplication), "the definition is still in its application");
        assertEquals(1, await(relationships.findGrants(AuthzStoreService.SYSTEM, definitionObject)).size(),
                     "the grant made on the definition is still held");
    }

    // The administrator of an organization signed up for the test
    private OrganizationParticipant signedUp(String suffix) throws Exception {
        String token = UUID.randomUUID().toString();
        PendingSignUp pending = new PendingSignUp();
        pending.setId(UUID.randomUUID().toString());
        pending.setVerificationToken(token);
        pending.setCreated(new Date());
        pending.setExpiresAt(new Date(System.currentTimeMillis() + 3_600_000));
        pending.setEmail("graph-admin-" + suffix + "@kinotic.test");
        pending.setAuthType(AuthType.PASSWORD);
        await(pendingSignUps.saveSync(pending));
        OrganizationParticipant admin = (OrganizationParticipant) await(signUpService.completeLocalSignUp(token, "Graph Admin", "Graph Org " + suffix, "graph sync", "Graph-sync-1"));
        return new DefaultOrganizationParticipant(admin.getId(), admin.getOrganizationId(),
                                                  Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY, ParticipantConstants.PARTICIPANT_TYPE_USER),
                                                  List.of("ADMIN"));
    }

    private boolean holds(RelationshipTuple relationship) throws Exception {
        return await(relationships.holds(AuthzStoreService.SYSTEM, relationship));
    }

    private AuthzModel modelFromDirectory() throws Exception {
        return modelGenerator.systemModel(await(serviceDirectory.findSystemDefinitions()));
    }

    private boolean reconciledTo(String hash) throws Exception {
        AuthzStore store = await(stores.findById(AuthzStoreService.SYSTEM));
        ReconcileState<AuthzModelRevision> state = store.getState();
        return state.isReconciled() && state.getObserved() != null && hash.equals(state.getObserved().hash());
    }

    private EntityDefinition definition(String applicationId, String projectId, String suffix) {
        ObjectC3Type schema = testDataService.createPersonSchema(MultiTenancyType.SHARED)
                                             .addProperty(TENANT_ID_FIELD, new StringC3Type(), List.of(new TenantIdDecorator()));
        EntityDefinition definition = new EntityDefinition();
        definition.setName("GraphPerson" + suffix);
        definition.setOrganizationId(TEST_ORG_ID);
        definition.setApplicationId(applicationId);
        definition.setProjectId(projectId);
        definition.setDescription("A person the graph sync test defines and deletes");
        definition.setSchema(schema);
        return definition;
    }

    // A user of the application created in the given tenant, as the gateway presents it
    private Participant endUser(String applicationId, String tenantId) throws Exception {
        ApplicationParticipantIdentity user = (ApplicationParticipantIdentity) user(TEST_ORG_ID, applicationId);
        user.setTenantId(tenantId);
        return new DefaultApplicationParticipant(await(identityService.createUser(user, "Graph-sync-1")).getId(), TEST_ORG_ID, applicationId, tenantId,
                                                 Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY, ParticipantConstants.PARTICIPANT_TYPE_USER),
                                                 List.of("USER"));
    }

    private static UserParticipantIdentity user(String organizationId, String applicationId) {
        ApplicationParticipantIdentity user = new ApplicationParticipantIdentity();
        user.setEmail("graph-" + suffix() + "@kinotic.test");
        user.setDisplayName("Graph User");
        user.setOrganizationId(organizationId);
        user.setApplicationId(applicationId);
        return user;
    }
}
