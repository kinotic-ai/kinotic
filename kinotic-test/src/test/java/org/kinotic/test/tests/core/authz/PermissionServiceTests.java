package org.kinotic.test.tests.core.authz;

import io.vertx.core.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kinotic.authz.api.model.AccessExplanation;
import org.kinotic.authz.api.model.AuthzModel;
import org.kinotic.authz.api.model.AuthzNameUtil;
import org.kinotic.authz.api.model.Consistency;
import org.kinotic.authz.api.model.Grant;
import org.kinotic.authz.api.model.RelationshipTuple;
import org.kinotic.authz.api.model.Resource;
import org.kinotic.authz.api.model.RoleDefinition;
import org.kinotic.authz.api.model.Subject;
import org.kinotic.authz.api.model.SubjectType;
import org.kinotic.authz.api.services.AccessCheckService;
import org.kinotic.authz.api.services.AuthzModelGenerator;
import org.kinotic.authz.api.services.AuthzStoreService;
import org.kinotic.authz.api.services.RelationshipService;
import org.kinotic.authz.api.services.RolePermissionsService;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.directory.ServiceDirectory;
import org.kinotic.core.api.event.CRI;
import org.kinotic.core.api.event.ZoneRulesResolver;
import org.kinotic.core.api.security.Participant;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.AuthzModelRevision;
import org.kinotic.domain.api.model.AuthzStore;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.model.ReconcileState;
import org.kinotic.domain.api.model.security.Group;
import org.kinotic.domain.api.model.security.identity.MachineParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.MachineType;
import org.kinotic.domain.api.model.security.identity.OrganizationParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.UserParticipantIdentity;
import org.kinotic.domain.api.model.security.participant.DefaultOrganizationParticipant;
import org.kinotic.domain.api.repositories.AuthzStoreRepository;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.api.utils.AuthzGraphUtil;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.kinotic.idl.api.utils.AuthzUtil;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.services.ApplicationService;
import org.kinotic.management.api.services.ProjectService;
import org.kinotic.management.api.services.security.MemberService;
import org.kinotic.management.api.services.security.PermissionService;
import org.kinotic.test.support.kinotic.ConnectionRevocationRecorder;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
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
 * Verifies the console's access control over the system store: custom roles defined from the model's catalog
 * and deleted once unused, grants reaching down the containment tree and stopping when revoked, groups granting
 * through their members, a grant revoked from a machine ending the machine's connections, and the caller's own
 * access listed and explained.
 */
@SpringBootTest
public class PermissionServiceTests extends KinoticTestBase {

    @Autowired
    private PermissionService permissions;

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private ProjectService projectService;

    @Autowired
    private ParticipantIdentityService identityService;

    @Autowired
    private OrganizationService organizationService;

    @Autowired
    private MemberService memberService;

    @Autowired
    private RelationshipService relationships;

    @Autowired
    private AccessCheckService accessChecks;

    @Autowired
    private RolePermissionsService rolePermissions;

    @Autowired
    private AuthzStoreRepository stores;

    @Autowired
    private AuthzModelGenerator modelGenerator;

    @Autowired
    private ServiceDirectory serviceDirectory;

    @Autowired
    private ZoneRulesResolver zoneRulesResolver;

    @Autowired
    private ConnectionRevocationRecorder connectionRevocations;

    // The master ticks every two seconds, then writes the model and brings the built-in roles in step, which
    // every grant below binds on
    @BeforeEach
    public void awaitSystemModel() throws Exception {
        AuthzModel model = modelGenerator.systemModel(await(serviceDirectory.findSystemDefinitions()));
        assertTrue(awaitUntil(() -> reconciledTo(model.hash())), "the system store never reconciled to the directory's model");
    }

    @Test
    public void customRolesAreDefinedFromTheCatalogAndDeletedOnceUnused() throws Exception {
        Map<String, Set<String>> catalog = await(runAsOrganization(permissions::findPermissions));
        assertTrue(catalog.get(ProjectService.RESOURCE_TYPE).contains("project_can_edit"));

        RoleDefinition saved = await(runAsOrganization(() -> permissions.saveRole(
                new RoleDefinition(null, "Release Manager " + suffix(), "ships projects", false, ProjectService.RESOURCE_TYPE, null,
                                   Set.of("project_can_edit", "project_can_read"), Map.of(), false))));
        assertNotNull(saved.id());
        assertEquals(ProjectService.RESOURCE_TYPE, AuthzNameUtil.roleHome(saved.id()));
        assertFalse(saved.builtIn());
        List<RoleDefinition> roles = await(runAsOrganization(permissions::findRoles));
        RoleDefinition editor = roles.stream().filter(role -> role.id().equals("project.editor")).findFirst().orElseThrow();
        assertTrue(editor.builtIn());
        assertEquals("Project Editor", editor.name());
        assertTrue(editor.permissions().contains("project_can_edit"));
        RoleDefinition listed = roles.stream().filter(role -> role.id().equals(saved.id())).findFirst().orElseThrow();
        assertEquals(Set.of("project_can_edit", "project_can_read"), listed.permissions());

        // a permission the model does not have, one from above the role's home, a home outside the organization's
        // tier, and a built-in role, are refused
        assertThrows(ExecutionException.class, () -> await(runAsOrganization(() -> permissions.saveRole(
                new RoleDefinition(null, "Pilot", null, false, ProjectService.RESOURCE_TYPE, null, Set.of("project_can_fly"), Map.of(), false)))));
        assertThrows(ExecutionException.class, () -> await(runAsOrganization(() -> permissions.saveRole(
                new RoleDefinition(null, "Climber", null, false, ProjectService.RESOURCE_TYPE, null, Set.of("application_can_edit"), Map.of(), false)))));
        assertThrows(ExecutionException.class, () -> await(runAsOrganization(() -> permissions.saveRole(
                new RoleDefinition(null, "Reader", null, false, AuthzConstants.SYSTEM_TYPE, null, Set.of("project_can_read"), Map.of(), false)))));
        assertThrows(ExecutionException.class, () -> await(runAsOrganization(() -> permissions.saveRole(
                new RoleDefinition("project.editor", "Project Editor", null, true, ProjectService.RESOURCE_TYPE, null, Set.of("project_can_edit"), Map.of(), false)))));

        // reshaping the role changes what it bundles
        await(runAsOrganization(() -> permissions.saveRole(new RoleDefinition(saved.id(), saved.name(), null, false, null, null, Set.of("project_can_read"), Map.of(), false))));
        assertEquals(Set.of("project_can_read"), bundled(saved.id()));

        // a role a grant holds stays until the grant is revoked
        Application application = application();
        Resource onApplication = new Resource(AuthzConstants.APPLICATION_TYPE, application.getId());
        Subject holder = user(member(TEST_ORG_ID, "permission"));
        Grant grant = await(runAsOrganization(() -> permissions.grant(holder, saved.id(), onApplication)));
        assertThrows(ExecutionException.class, () -> await(runAsOrganization(() -> permissions.deleteRole(saved.id()))));
        await(runAsOrganization(() -> permissions.revoke(onApplication, grant.id())));
        await(runAsOrganization(() -> permissions.deleteRole(saved.id())));
        assertTrue(bundled(saved.id()).isEmpty());
        assertFalse(await(runAsOrganization(permissions::findRoles)).stream().anyMatch(role -> role.id().equals(saved.id())));
    }

    @Test
    public void theOrganizationsTierOffersAndAcceptsOnlyItsOwnRoles() throws Exception {
        Set<String> tier = Set.of(AuthzConstants.ORGANIZATION_TYPE, AuthzConstants.APPLICATION_TYPE, ProjectService.RESOURCE_TYPE, AuthzConstants.ENTITY_DEFINITION_TYPE);
        Map<String, Set<String>> catalog = await(runAsOrganization(permissions::findPermissions));
        assertTrue(tier.containsAll(catalog.keySet()), catalog.keySet().toString());
        List<RoleDefinition> roles = await(runAsOrganization(permissions::findRoles));
        for (RoleDefinition role : roles) {
            assertTrue(tier.contains(role.resourceType()), "role " + role.id() + " is homed outside the organization's tier");
            assertTrue(tier.containsAll(role.grantableOn()), "role " + role.id() + " is grantable outside the organization's tier");
        }
        List<String> ids = roles.stream().map(RoleDefinition::id).toList();
        assertFalse(ids.contains(AuthzConstants.SYSTEM_SUPPORT_ROLE), ids.toString());
        assertFalse(ids.contains(AuthzNameUtil.roleId(AuthzConstants.TENANT_TYPE, AuthzConstants.ADMIN)), ids.toString());
        assertFalse(ids.stream().anyMatch(id -> id.startsWith("vm_node.")), ids.toString());
        RoleDefinition projectEditor = roles.stream().filter(role -> role.id().equals("project.editor")).findFirst().orElseThrow();
        assertEquals(Set.of(AuthzConstants.ORGANIZATION_TYPE, AuthzConstants.APPLICATION_TYPE, ProjectService.RESOURCE_TYPE), projectEditor.grantableOn());

        // a role homed above the resource, and a system role, are refused by the service
        Project project = project(application());
        Resource onProject = new Resource(ProjectService.RESOURCE_TYPE, project.getId());
        Resource onOrganization = new Resource(AuthzConstants.ORGANIZATION_TYPE, TEST_ORG_ID);
        Subject subject = user(member(TEST_ORG_ID, "tier"));
        assertThrows(ExecutionException.class, () -> await(runAsOrganization(() -> permissions.grant(subject, AuthzConstants.ORGANIZATION_ADMIN_ROLE, onProject))));
        assertThrows(ExecutionException.class, () -> await(runAsOrganization(() -> permissions.grant(subject, AuthzConstants.SYSTEM_SUPPORT_ROLE, onOrganization))));

        // and by the engine for a writer that skips the service
        String user = AuthzGraphUtil.authzUser(subject.id());
        assertThrows(ExecutionException.class, () -> await(relationships.bind(AuthzStoreService.SYSTEM, AuthzConstants.ORGANIZATION_ADMIN_ROLE, user,
                                                                              AuthzGraphUtil.authzObject(TEST_ORG_ID, onProject))));
        assertThrows(ExecutionException.class, () -> await(relationships.bind(AuthzStoreService.SYSTEM, AuthzConstants.SYSTEM_SUPPORT_ROLE, user,
                                                                              AuthzGraphUtil.authzObject(TEST_ORG_ID, onOrganization))));
    }

    @Test
    public void theOrganizationKeepsAnAdministratorWhoCanSignIn() throws Exception {
        Organization organization = await(organizationService.createSync(new Organization().setName("Permission " + suffix()).setDescription("administrators")));
        String organizationId = organization.getId();
        Participant caller = new DefaultOrganizationParticipant("caller-" + suffix(), organizationId,
                                                                Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY,
                                                                       ParticipantConstants.PARTICIPANT_TYPE_USER),
                                                                List.of());
        Resource onOrganization = new Resource(AuthzConstants.ORGANIZATION_TYPE, organizationId);
        OrganizationParticipantIdentity first = member(organizationId, "first-admin");
        OrganizationParticipantIdentity disabled = member(organizationId, "disabled-admin");
        Grant firstGrant = await(runAs(caller, () -> permissions.grant(user(first), AuthzConstants.ORGANIZATION_ADMIN_ROLE, onOrganization)));
        Grant disabledGrant = await(runAs(caller, () -> permissions.grant(user(disabled), AuthzConstants.ORGANIZATION_ADMIN_ROLE, onOrganization)));
        await(identityService.saveSync(disabled.setEnabled(false)));
        // a pending user has yet to sign in, and its invitation may lapse unclaimed
        OrganizationParticipantIdentity pending = member(organizationId, "pending-admin");
        await(identityService.saveSync(pending.setPending(true)));
        await(runAs(caller, () -> permissions.grant(user(pending), AuthzConstants.ORGANIZATION_ADMIN_ROLE, onOrganization)));

        // the last administrator who can sign in keeps the grant and stays an enabled member, and a disabled
        // administrator's grant may go
        assertRefusedAsLastAdministrator(() -> runAs(caller, () -> permissions.revoke(onOrganization, firstGrant.id())));
        assertRefusedAsLastAdministrator(() -> runAs(caller, () -> memberService.setMemberEnabled(first.getId(), false)));
        assertRefusedAsLastAdministrator(() -> runAs(caller, () -> memberService.removeMember(first.getId())));
        await(runAs(caller, () -> permissions.revoke(onOrganization, disabledGrant.id())));

        // once another enabled member administers the organization, the first may go
        OrganizationParticipantIdentity second = member(organizationId, "second-admin");
        await(runAs(caller, () -> permissions.grant(user(second), AuthzConstants.ORGANIZATION_ADMIN_ROLE, onOrganization)));
        await(runAs(caller, () -> memberService.setMemberEnabled(first.getId(), false)));
        await(runAs(caller, () -> memberService.setMemberEnabled(first.getId(), true)));
        await(runAs(caller, () -> permissions.revoke(onOrganization, firstGrant.id())));
    }

    @Test
    public void administratorsRevokedTogetherLeaveOne() throws Exception {
        Organization organization = await(organizationService.createSync(new Organization().setName("Permission " + suffix()).setDescription("administrators")));
        Participant caller = new DefaultOrganizationParticipant("caller-" + suffix(), organization.getId(),
                                                                Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY,
                                                                       ParticipantConstants.PARTICIPANT_TYPE_USER),
                                                                List.of());
        Resource onOrganization = new Resource(AuthzConstants.ORGANIZATION_TYPE, organization.getId());
        Subject firstAdmin = user(member(organization.getId(), "first-admin"));
        Subject secondAdmin = user(member(organization.getId(), "second-admin"));
        Grant first = await(runAs(caller, () -> permissions.grant(firstAdmin, AuthzConstants.ORGANIZATION_ADMIN_ROLE, onOrganization)));
        Grant second = await(runAs(caller, () -> permissions.grant(secondAdmin, AuthzConstants.ORGANIZATION_ADMIN_ROLE, onOrganization)));

        Future<Void> firstRevoked = runAs(caller, () -> permissions.revoke(onOrganization, first.id()));
        Future<Void> secondRevoked = runAs(caller, () -> permissions.revoke(onOrganization, second.id()));

        // each revocation counts the administrators the other left, so the later one finds its grant the last
        assertRefusedAsLastAdministrator(() -> Future.join(firstRevoked, secondRevoked));
        assertTrue(firstRevoked.succeeded() != secondRevoked.succeeded(), "one of the two revocations is refused");
        List<Grant> left = await(runAs(caller, () -> permissions.findGrants(onOrganization)));
        assertEquals(List.of(firstRevoked.succeeded() ? second : first), left);
    }

    @Test
    public void grantsReachDownTheTreeAndStopWhenRevoked() throws Exception {
        Application application = application();
        Project project = project(application);
        OrganizationParticipantIdentity member = member(TEST_ORG_ID, "permission");
        Subject subject = user(member);
        Resource onApplication = new Resource(AuthzConstants.APPLICATION_TYPE, application.getId());
        Resource onProject = new Resource(ProjectService.RESOURCE_TYPE, project.getId());

        Grant grant = await(runAsOrganization(() -> permissions.grant(subject, "project.editor", onApplication)));
        assertTrue(held(member, "project_can_edit", onProject), "an editor of the application's projects edits one inside it");

        // the grant reaches the project from the application, which is where the listing says it was made; the
        // organization's administrator binding reaches it from the organization
        List<Grant> reaching = await(runAsOrganization(() -> permissions.findGrants(onProject)));
        assertTrue(reaching.contains(grant), reaching.toString());
        assertTrue(reaching.stream().allMatch(listed -> listed.equals(grant) || AuthzConstants.ORGANIZATION_TYPE.equals(listed.resource().type())),
                   reaching.toString());
        AccessExplanation edits = await(runAsOrganization(() -> permissions.explain(subject, AuthzConstants.CAN_EDIT, onProject)));
        assertTrue(edits.allowed());
        assertEquals(List.of(grant), edits.through());
        AccessExplanation deletes = await(runAsOrganization(() -> permissions.explain(subject, AuthzConstants.CAN_DELETE, onProject)));
        assertFalse(deletes.allowed());
        assertTrue(deletes.through().isEmpty());

        // a resource outside the organization, and a grant revoked anywhere but where it was made, are refused
        assertThrows(ExecutionException.class, () -> await(runAsOrganization(() -> permissions.grant(
                subject, "project.editor", new Resource(ProjectService.RESOURCE_TYPE, "elsewhere-" + suffix())))));
        assertThrows(ExecutionException.class, () -> await(runAsOrganization(() -> permissions.revoke(onProject, grant.id()))));

        await(runAsOrganization(() -> permissions.revoke(onApplication, grant.id())));
        assertFalse(held(member, "project_can_edit", onProject));
        assertFalse(await(runAsOrganization(() -> permissions.findGrants(onProject))).contains(grant));
    }

    @Test
    public void aGrantRevokedFromAMachineEndsItsConnections() throws Exception {
        Application application = application();
        Resource onApplication = new Resource(AuthzConstants.APPLICATION_TYPE, application.getId());
        MachineParticipantIdentity machine = new MachineParticipantIdentity();
        machine.setMachineType(MachineType.APP_RUNTIME).setOrganizationId(TEST_ORG_ID).setDisplayName("Permission runtime " + suffix());
        String machineId = await(identityService.createMachine(machine)).machine().getId();
        Participant runtime = new DefaultOrganizationParticipant(machineId, TEST_ORG_ID,
                                                                 Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY,
                                                                        ParticipantConstants.PARTICIPANT_TYPE_MACHINE),
                                                                 List.of());
        OrganizationParticipantIdentity member = member(TEST_ORG_ID, "permission");
        CRI hosted = CRI.create("srv://" + DomainUtil.applicationZone(TEST_ORG_ID, application.getId()) + "~ReportService#1.0.0");
        Grant toMachine = await(runAsOrganization(() -> permissions.grant(new Subject(SubjectType.USER, machineId),
                                                                          AuthzConstants.APPLICATION_RUNTIME_ROLE, onApplication)));
        Grant toMember = await(runAsOrganization(() -> permissions.grant(user(member), "project.editor", onApplication)));
        assertTrue(await(zoneRulesResolver.resolve(runtime).subscribeAllowed(hosted)), "the granted runtime hosts the application's services");

        await(runAsOrganization(() -> permissions.revoke(onApplication, toMember.id())));
        await(runAsOrganization(() -> permissions.revoke(onApplication, toMachine.id())));

        // a machine connecting again right after the revocation hosts nothing in the application's zone
        assertFalse(await(zoneRulesResolver.resolve(runtime).subscribeAllowed(hosted)));
        assertTrue(awaitUntil(() -> connectionRevocations.isRevoked(machineId)), "the machine's connections were never ended");
        // a person's requests are each checked, so the grant revoked before the machine's ended no connection
        assertFalse(connectionRevocations.isRevoked(member.getId()));
    }

    @Test
    public void theGrantsOfADeploymentsMachineAreNotListed() throws Exception {
        Application application = application();
        Resource onApplication = new Resource(AuthzConstants.APPLICATION_TYPE, application.getId());
        MachineParticipantIdentity machine = new MachineParticipantIdentity();
        machine.setMachineType(MachineType.APP_RUNTIME).setOrganizationId(TEST_ORG_ID).setDisplayName("Listed runtime " + suffix());
        String machineId = await(identityService.createMachine(machine)).machine().getId();
        OrganizationParticipantIdentity member = member(TEST_ORG_ID, "listed");
        Grant toMachine = await(runAsOrganization(() -> permissions.grant(new Subject(SubjectType.USER, machineId),
                                                                          AuthzConstants.APPLICATION_RUNTIME_ROLE, onApplication)));
        Grant toMember = await(runAsOrganization(() -> permissions.grant(user(member), "project.editor", onApplication)));

        List<Grant> listed = await(runAsOrganization(() -> permissions.findGrants(onApplication)));

        assertTrue(listed.contains(toMember));
        assertFalse(listed.contains(toMachine), "the runtime's grant is the deployment's own");
        // the machine holds what it was granted all the same
        assertTrue(await(relationships.findGrants(AuthzStoreService.SYSTEM, AuthzGraphUtil.authzApplication(TEST_ORG_ID, application.getId())))
                           .stream().anyMatch(grant -> grant.id().equals(toMachine.id())));
    }

    @Test
    public void aRoleThatLosesAPermissionEndsTheConnectionsOfItsMachines() throws Exception {
        Application application = application();
        Resource onApplication = new Resource(AuthzConstants.APPLICATION_TYPE, application.getId());
        MachineParticipantIdentity machine = new MachineParticipantIdentity();
        machine.setMachineType(MachineType.APP_RUNTIME).setOrganizationId(TEST_ORG_ID).setDisplayName("Role runtime " + suffix());
        String machineId = await(identityService.createMachine(machine)).machine().getId();
        Participant runtime = new DefaultOrganizationParticipant(machineId, TEST_ORG_ID,
                                                                 Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY,
                                                                        ParticipantConstants.PARTICIPANT_TYPE_MACHINE),
                                                                 List.of());
        CRI hosted = CRI.create("srv://" + DomainUtil.applicationZone(TEST_ORG_ID, application.getId()) + "~ReportService#1.0.0");
        String canRegisterServices = AuthzUtil.permissionName(AuthzConstants.APPLICATION_TYPE, AuthzConstants.CAN_REGISTER_SERVICES);
        RoleDefinition hosting = await(runAsOrganization(() -> permissions.saveRole(
                new RoleDefinition(null, "Hosting " + suffix(), null, false, AuthzConstants.APPLICATION_TYPE, null,
                                   Set.of(canRegisterServices, "application_can_read"), Map.of(), false))));
        await(runAsOrganization(() -> permissions.grant(new Subject(SubjectType.USER, machineId), hosting.id(), onApplication)));
        assertTrue(await(zoneRulesResolver.resolve(runtime).subscribeAllowed(hosted)), "the granted runtime hosts the application's services");

        // an edit that takes no permission from the role leaves the machine connected
        await(runAsOrganization(() -> permissions.saveRole(
                new RoleDefinition(hosting.id(), hosting.name(), "hosts services", false, null, null, hosting.permissions(), Map.of(), false))));
        assertTrue(await(zoneRulesResolver.resolve(runtime).subscribeAllowed(hosted)));
        assertFalse(connectionRevocations.isRevoked(machineId));

        await(runAsOrganization(() -> permissions.saveRole(
                new RoleDefinition(hosting.id(), hosting.name(), "hosts services", false, null, null, Set.of("application_can_read"), Map.of(), false))));
        assertFalse(await(zoneRulesResolver.resolve(runtime).subscribeAllowed(hosted)));
        assertTrue(awaitUntil(() -> connectionRevocations.isRevoked(machineId)), "the machine's connections were never ended");
    }

    @Test
    public void groupsGrantThroughTheirMembers() throws Exception {
        Group group = await(runAsOrganization(() -> permissions.saveGroup(new Group().setName("QA " + suffix()).setDescription("tests everything"))));
        OrganizationParticipantIdentity member = member(TEST_ORG_ID, "permission");
        await(runAsOrganization(() -> permissions.addGroupMember(group.getId(), member.getId())));
        List<OrganizationParticipantIdentity> members = await(runAsOrganization(() -> permissions.findGroupMembers(group.getId())));
        assertEquals(List.of(member.getId()), members.stream().map(OrganizationParticipantIdentity::getId).toList());
        assertEquals(List.of(group.getId()), await(runAsOrganization(() -> permissions.findUserGroups(member.getId()))));
        assertTrue(await(runAsOrganization(() -> permissions.findGroups(Pageable.ofSize(1000)))).getContent()
                           .stream().anyMatch(listed -> listed.getId().equals(group.getId())));

        Project project = project(application());
        Resource onProject = new Resource(ProjectService.RESOURCE_TYPE, project.getId());
        Grant grant = await(runAsOrganization(() -> permissions.grant(new Subject(SubjectType.GROUP, group.getId()), "project.viewer", onProject)));
        assertTrue(held(member, "project_can_read", onProject), "a member reads what the group was granted");
        AccessExplanation reads = await(runAsOrganization(() -> permissions.explain(user(member), AuthzConstants.CAN_READ, onProject)));
        assertTrue(reads.allowed());
        assertEquals(List.of(grant), reads.through());
        // the group's roles are listed for the group, and a member's for the member, each where it was granted
        assertEquals(List.of(grant), await(runAsOrganization(() -> permissions.findSubjectGrants(new Subject(SubjectType.GROUP, group.getId())))));
        Grant direct = await(runAsOrganization(() -> permissions.grant(user(member), "project.editor", onProject)));
        List<Grant> ofTheMember = await(runAsOrganization(() -> permissions.findSubjectGrants(user(member))));
        assertTrue(ofTheMember.contains(direct));
        assertFalse(ofTheMember.contains(grant));
        await(runAsOrganization(() -> permissions.revoke(onProject, direct.id())));

        await(runAsOrganization(() -> permissions.removeGroupMember(group.getId(), member.getId())));
        assertEquals(List.of(), await(runAsOrganization(() -> permissions.findUserGroups(member.getId()))));
        assertFalse(held(member, "project_can_read", onProject));

        // a group a grant holds stays until the grant is revoked
        assertThrows(ExecutionException.class, () -> await(runAsOrganization(() -> permissions.deleteGroup(group.getId()))));
        await(runAsOrganization(() -> permissions.revoke(onProject, grant.id())));
        await(runAsOrganization(() -> permissions.deleteGroup(group.getId())));
        assertFalse(await(runAsOrganization(() -> permissions.findGroups(Pageable.ofSize(1000)))).getContent()
                            .stream().anyMatch(listed -> listed.getId().equals(group.getId())));
    }

    @Test
    public void aGroupOrARoleGrantedAsItIsDeletedIsKeptWithItsGrantOrDeletedWithNone() throws Exception {
        Project project = project(application());
        Resource onProject = new Resource(ProjectService.RESOURCE_TYPE, project.getId());
        Subject holder = user(member(TEST_ORG_ID, "permission"));
        for (int i = 0; i < 5; i++) {
            Group group = await(runAsOrganization(() -> permissions.saveGroup(new Group().setName("Raced " + suffix()))));
            Subject asGroup = new Subject(SubjectType.GROUP, group.getId());
            Future<Grant> groupGranted = runAsOrganization(() -> permissions.grant(asGroup, "project.viewer", onProject));
            Future<Void> groupDeleted = runAsOrganization(() -> permissions.deleteGroup(group.getId()));
            await(groupGranted.otherwiseEmpty());
            await(groupDeleted.otherwiseEmpty());

            RoleDefinition role = await(runAsOrganization(() -> permissions.saveRole(
                    new RoleDefinition(null, "Raced " + suffix(), null, false, ProjectService.RESOURCE_TYPE, null, Set.of("project_can_read"), Map.of(), false))));
            Future<Grant> roleGranted = runAsOrganization(() -> permissions.grant(holder, role.id(), onProject));
            Future<Void> roleDeleted = runAsOrganization(() -> permissions.deleteRole(role.id()));
            await(roleGranted.otherwiseEmpty());
            await(roleDeleted.otherwiseEmpty());

            assertTrue(groupGranted.succeeded() != groupDeleted.succeeded(), "the group is granted the role or deleted, never both");
            assertTrue(roleGranted.succeeded() != roleDeleted.succeeded(), "the role is granted or deleted, never both");
            List<Grant> grants = await(runAsOrganization(() -> permissions.findGrants(onProject)));
            assertEquals(groupGranted.succeeded(), grants.stream().anyMatch(grant -> grant.subject().equals(asGroup)));
            assertEquals(roleGranted.succeeded(), grants.stream().anyMatch(grant -> grant.roleId().equals(role.id())));
        }
    }

    @Test
    public void aRoleEditedAsItIsDeletedStaysDeleted() throws Exception {
        for (int i = 0; i < 5; i++) {
            RoleDefinition role = await(runAsOrganization(() -> permissions.saveRole(
                    new RoleDefinition(null, "Raced " + suffix(), null, false, ProjectService.RESOURCE_TYPE, null, Set.of("project_can_read"), Map.of(), false))));
            Future<Void> deleted = runAsOrganization(() -> permissions.deleteRole(role.id()));
            Future<RoleDefinition> edited = runAsOrganization(() -> permissions.saveRole(
                    new RoleDefinition(role.id(), "Edited " + suffix(), null, false, null, null, Set.of("project_can_read", "project_can_edit"), Map.of(), false)));
            await(deleted.otherwiseEmpty());
            await(edited.otherwiseEmpty());

            assertTrue(deleted.succeeded(), "a role no one was granted is deleted");
            assertFalse(await(runAsOrganization(permissions::findRoles)).stream().anyMatch(listed -> listed.id().equals(role.id())),
                        "the edit wrote the deleted role again");
        }
    }

    @Test
    public void theCallerListsWhatItHolds() throws Exception {
        Application application = application();
        Project granted = project(application);
        project(application);
        OrganizationParticipantIdentity member = member(TEST_ORG_ID, "permission");
        await(runAsOrganization(() -> permissions.grant(user(member), "project.viewer", new Resource(ProjectService.RESOURCE_TYPE, granted.getId()))));

        DefaultOrganizationParticipant caller = new DefaultOrganizationParticipant(member.getId(), TEST_ORG_ID,
                                                                                   Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY,
                                                                                          ParticipantConstants.PARTICIPANT_TYPE_USER),
                                                                                   List.of());
        // the listing accepts the engine's cache window, so a grant just made may take a moment to show
        assertTrue(awaitUntil(() -> List.of(granted.getId()).equals(
                           await(runAs(caller, () -> permissions.listAccessible(ProjectService.RESOURCE_TYPE, AuthzConstants.CAN_READ))))),
                   "the caller never listed the project it was granted");
    }

    @Test
    public void everyPermissionOfTheOrganizationHeldIsHeldThroughAGrant() throws Exception {
        AuthzModel model = modelGenerator.systemModel(await(serviceDirectory.findSystemDefinitions()));
        Application application = application();
        Resource onOrganization = new Resource(AuthzConstants.ORGANIZATION_TYPE, TEST_ORG_ID);
        List<Resource> resources = List.of(onOrganization,
                                           new Resource(AuthzConstants.APPLICATION_TYPE, application.getId()),
                                           new Resource(ProjectService.RESOURCE_TYPE, project(application).getId()));
        // a member of the organization and of one of its groups, neither granted a role
        OrganizationParticipantIdentity ungranted = member(TEST_ORG_ID, "ungranted");
        Group group = await(runAsOrganization(() -> permissions.saveGroup(new Group().setName("Ungranted " + suffix()).setDescription("holds no role"))));
        await(runAsOrganization(() -> permissions.addGroupMember(group.getId(), ungranted.getId())));
        Subject administrator = await(runAsOrganization(() -> permissions.findGrants(onOrganization)))
                .stream()
                .filter(grant -> grant.roleId().equals(AuthzNameUtil.roleId(AuthzConstants.ORGANIZATION_TYPE, AuthzConstants.ADMIN)))
                .map(Grant::subject)
                .filter(subject -> subject.type() == SubjectType.USER)
                .findFirst()
                .orElseThrow();

        List<String> heldByTheUngranted = new ArrayList<>();
        List<String> heldByTheAdministrator = new ArrayList<>();
        List<String> heldThroughNoGrant = new ArrayList<>();
        for (Resource resource : resources) {
            for (String permission : model.permissions().getOrDefault(resource.type(), Set.of())) {
                String asked = permission + " on " + resource.type();
                if (await(runAsOrganization(() -> permissions.explain(user(ungranted), permission, resource))).allowed()) {
                    heldByTheUngranted.add(asked);
                }
                AccessExplanation ofTheAdministrator = await(runAsOrganization(() -> permissions.explain(administrator, permission, resource)));
                if (ofTheAdministrator.allowed()) {
                    heldByTheAdministrator.add(asked);
                    if (ofTheAdministrator.through().isEmpty()) {
                        heldThroughNoGrant.add(asked);
                    }
                }
            }
        }

        assertEquals(List.of(), heldByTheUngranted, "being a member of the organization or of a group gives no permission");
        assertFalse(heldByTheAdministrator.isEmpty());
        assertEquals(List.of(), heldThroughNoGrant, "every permission an administrator holds is explained by a grant");
        await(runAsOrganization(() -> permissions.deleteGroup(group.getId())));
    }

    private boolean held(UserParticipantIdentity member, String permission, Resource resource) throws Exception {
        return await(accessChecks.check(AuthzStoreService.SYSTEM, new RelationshipTuple(AuthzGraphUtil.authzUser(member.getId()), permission,
                                                               AuthzGraphUtil.authzObject(TEST_ORG_ID, resource)),
                                         Consistency.HIGHER_CONSISTENCY));
    }

    private Set<String> bundled(String roleId) throws Exception {
        return await(rolePermissions.findRolePermissions(AuthzStoreService.SYSTEM, roleId)).permissions();
    }

    private Application application() throws Exception {
        return await(runAsOrganization(() -> applicationService.createApplicationIfNotExist("Permission " + suffix(), "permissions", null)));
    }

    private Project project(Application application) throws Exception {
        Project project = new Project();
        project.setName("Permission Project " + suffix());
        project.setOrganizationId(TEST_ORG_ID);
        project.setApplicationId(application.getId());
        return await(runAsOrganization(() -> projectService.createProjectIfNotExist(project)));
    }


    private static void assertRefusedAsLastAdministrator(Supplier<Future<?>> call) {
        ExecutionException refused = assertThrows(ExecutionException.class, () -> await(call.get()));
        assertInstanceOf(IllegalStateException.class, refused.getCause());
    }

    private static Subject user(UserParticipantIdentity member) {
        return new Subject(SubjectType.USER, member.getId());
    }

    private boolean reconciledTo(String hash) throws Exception {
        AuthzStore store = await(stores.findById(AuthzStoreService.SYSTEM));
        ReconcileState<AuthzModelRevision> state = store.getState();
        return state.isReconciled() && state.getObserved() != null && hash.equals(state.getObserved().hash());
    }
}
