package org.kinotic.test.tests.system;

import io.vertx.core.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kinotic.authz.api.model.AccessExplanation;
import org.kinotic.authz.api.model.AuthzModel;
import org.kinotic.authz.api.model.AuthzNameUtil;
import org.kinotic.authz.api.model.Grant;
import org.kinotic.authz.api.model.RoleDefinition;
import org.kinotic.authz.api.model.Subject;
import org.kinotic.authz.api.model.SubjectType;
import org.kinotic.authz.api.services.AuthzModelGenerator;
import org.kinotic.authz.api.services.AuthzStoreService;
import org.kinotic.authz.api.services.RelationshipService;
import org.kinotic.core.api.directory.ServiceDirectory;
import org.kinotic.core.api.exceptions.AuthorizationException;
import org.kinotic.core.api.security.Participant;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.domain.api.model.AuthzModelRevision;
import org.kinotic.domain.api.model.AuthzStore;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.model.ReconcileState;
import org.kinotic.domain.api.model.security.identity.MachineType;
import org.kinotic.domain.api.model.security.identity.MachineParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.OrganizationParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.SystemParticipantIdentity;
import org.kinotic.domain.api.model.security.participant.DefaultSystemParticipant;
import org.kinotic.domain.api.repositories.AuthzStoreRepository;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.kinotic.management.api.model.telemetry.ServerLogQuery;
import org.kinotic.management.api.services.telemetry.LogService;
import org.kinotic.system.api.model.workload.VmNodeRegistration;
import org.kinotic.system.api.services.SystemAccessService;
import org.kinotic.system.api.services.workload.VmNodeOrchestrationService;
import org.kinotic.system.api.services.workload.VmNodeService;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.kinotic.test.support.system.NodeFixtures;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.kinotic.authz.api.services.AuthzStoreService.SYSTEM;

/**
 * Verifies the system tier is authorized as the gateway authorizes it, against the system store: the
 * system's seeded administrator and vm-manager are bound once; a support system user reads every organization,
 * the cluster and the servers' logs and is refused the system's writes; a maintainer manages workloads and is
 * refused access, machines and a node's removal; a machine granted the registrar role registers itself as a node and
 * removes none, and a deregistered node leaves the graph; a system grant names only the system's own staff; and the
 * telemetry tenant a system participant may read follows its grant.
 */
@SpringBootTest
public class SystemTierTests extends KinoticTestBase {

    private static final String ORGANIZATION_SERVICE = "system-api~org.kinotic.system.api.services.SystemOrganizationService";
    private static final String MEMBER_SERVICE = "system-api~org.kinotic.system.api.services.SystemMemberService";
    private static final String CLUSTER_SERVICE = "system-api~org.kinotic.system.api.services.KinoticClusterInfoService";
    private static final String CLUSTER_VULNERABILITY_SERVICE = "system-api~org.kinotic.system.api.services.ClusterVulnerabilityService";
    private static final String LICENSE_SERVICE = "system-api~org.kinotic.system.api.services.LicenseService";
    private static final String ACCESS_SERVICE = "system-api~org.kinotic.system.api.services.SystemAccessService";
    private static final String ALERT_SERVICE = "system-api~org.kinotic.system.api.services.SystemAlertService";
    private static final String ACTIVITY_SERVICE = "system-api~org.kinotic.system.api.services.OrganizationActivityService";
    private static final String DIRECTORY_BROWSER_SERVICE = "system-api~org.kinotic.system.api.services.ServiceDirectoryBrowserService";
    private static final String USE_REVIEW_SERVICE = "system-api~org.kinotic.system.api.services.SystemUseReviewService";
    private static final String NODE_SERVICE = "system-api~org.kinotic.system.api.services.workload.VmNodeOrchestrationService";
    private static final String NODE_RECORD_SERVICE = "system-api~org.kinotic.system.api.services.workload.VmNodeService";
    private static final String WORKLOAD_SERVICE = "system-api~org.kinotic.system.api.services.workload.WorkloadOrchestrationService";
    private static final String LOG_SERVICE = "management-api~org.kinotic.management.api.services.telemetry.LogService";
    // the system user and the vm-manager V2__kinotic_test_users seeds
    private static final String SEEDED_ADMIN_ID = "00000000-0000-0000-0000-000000000001";
    private static final String SEEDED_VM_MANAGER_ID = "00000000-0000-0000-0000-000000000011";
    private static final Map<String, Object> PAGE = Map.of("pageNumber", 0, "pageSize", 10);

    @Autowired
    private SystemAccessService access;

    @Autowired
    private ParticipantIdentityService identityService;

    @Autowired
    private OrganizationService organizationService;

    @Autowired
    private VmNodeOrchestrationService nodeOrchestration;

    @Autowired
    private VmNodeService vmNodeService;

    @Autowired
    private LogService logService;

    @Autowired
    private RelationshipService relationships;

    @Autowired
    private AuthzStoreService storeService;

    @Autowired
    private AuthzStoreRepository stores;

    @Autowired
    private AuthzModelGenerator modelGenerator;

    @Autowired
    private ServiceDirectory serviceDirectory;

    private final List<String> nodes = new ArrayList<>();

    @BeforeEach
    public void awaitSystemModel() throws Exception {
        AuthzModel model = modelGenerator.systemModel(await(serviceDirectory.findSystemDefinitions()));
        assertTrue(awaitUntil(() -> reconciledTo(model.hash())), "the system store never reconciled to the directory's model");
    }

    @AfterEach
    public void removeNodes() throws Exception {
        for (String nodeId : nodes) {
            if (await(vmNodeService.findById(nodeId)) != null) {
                await(vmNodeService.deleteById(nodeId));
            }
        }
        nodes.clear();
    }

    @Test
    public void theSeededStaffAreBoundOnce() throws Exception {
        // SystemGraphSeedJob binds the seeded staff once the store runs a model, shortly after the servers start
        assertTrue(awaitUntil(() -> grantsOf(SEEDED_ADMIN_ID, AuthzConstants.SYSTEM_ADMIN_ROLE) == 1), "the seeded system user never administered the system");
        assertTrue(awaitUntil(() -> grantsOf(SEEDED_VM_MANAGER_ID, VmNodeOrchestrationService.REGISTRAR_ROLE) == 1), "the seeded vm-manager never registered nodes");

        // the administrator holds everything on the system and inside it
        Participant admin = userParticipant(SEEDED_ADMIN_ID);
        authorize(MEMBER_SERVICE, "createMachine", admin, List.of("a machine"));
        authorize(MEMBER_SERVICE, "addUser", admin, Arrays.asList("newcomer@kinotic.test", null));
        authorize(ACCESS_SERVICE, "grant", admin, List.of(new Subject(SubjectType.USER, SEEDED_ADMIN_ID), AuthzConstants.SYSTEM_SUPPORT_ROLE));
        authorize(ORGANIZATION_SERVICE, "findMembers", admin, Arrays.asList(organization().getId(), null, PAGE));
        authorize(NODE_SERVICE, "registerNode", admin, List.of(NodeFixtures.registration("any-node", 1, 1024, 1024)));
    }

    @Test
    public void theLastAdministratorIsKept() throws Exception {
        assertTrue(awaitUntil(() -> grantsOf(SEEDED_ADMIN_ID, AuthzConstants.SYSTEM_ADMIN_ROLE) == 1), "the seeded system user never administered the system");
        List<Grant> administrators = await(access.findGrants()).stream()
                                                               .filter(grant -> AuthzConstants.SYSTEM_ADMIN_ROLE.equals(grant.roleId()))
                                                               .toList();
        assertEquals(1, administrators.size(), administrators.toString());
        SystemParticipantIdentity second = systemUser("second-admin");
        Grant secondGrant = await(access.grant(new Subject(SubjectType.USER, second.getId()), AuthzConstants.SYSTEM_ADMIN_ROLE));

        // either of two administrators may go, and the one left stays
        await(access.revoke(secondGrant.id()));
        assertInstanceOf(IllegalStateException.class, failure(() -> access.revoke(administrators.getFirst().id())));
        assertEquals(1, grantsOf(SEEDED_ADMIN_ID, AuthzConstants.SYSTEM_ADMIN_ROLE));

        // a disabled administrator's grant may go while an enabled one stays
        SystemParticipantIdentity disabled = systemUser("disabled-admin");
        Grant disabledGrant = await(access.grant(new Subject(SubjectType.USER, disabled.getId()), AuthzConstants.SYSTEM_ADMIN_ROLE));
        await(identityService.saveSync(disabled.setEnabled(false)));
        await(access.revoke(disabledGrant.id()));
        assertEquals(1, grantsOf(SEEDED_ADMIN_ID, AuthzConstants.SYSTEM_ADMIN_ROLE));
    }

    @Test
    public void supportReadsTheSystemAndIsRefusedItsWrites() throws Exception {
        SystemParticipantIdentity support = systemUser("system-user");
        Subject subject = new Subject(SubjectType.USER, support.getId());
        Participant caller = userParticipant(support.getId());
        // a system user granted no role reads none of the conversations applications are built in
        assertRefused(USE_REVIEW_SERVICE, "findProblems", caller, List.of(0), "system_can_read_conversations");
        Grant grant = await(access.grant(subject, AuthzConstants.SYSTEM_SUPPORT_ROLE));
        Organization organization = organization();

        assertTrue(awaitUntil(() -> admitted(ORGANIZATION_SERVICE, "findOrganizations", caller, List.of(PAGE))), "support never saw the organizations");
        // a read of one organization is checked on it, which the system grant reaches through the graph
        authorize(ORGANIZATION_SERVICE, "findApplications", caller, List.of(organization.getId(), PAGE));
        authorize(ORGANIZATION_SERVICE, "findMembers", caller, Arrays.asList(organization.getId(), null, PAGE));
        authorize(CLUSTER_SERVICE, "getClusterInfo", caller, List.of());
        authorize(CLUSTER_VULNERABILITY_SERVICE, "findAll", caller, List.of());
        // the License page reads the license and the cluster's id, and only installing a key manages the cluster
        authorize(LICENSE_SERVICE, "findCurrent", caller, List.of());
        authorize(LICENSE_SERVICE, "findClusterId", caller, List.of());
        assertRefused(LICENSE_SERVICE, "install", caller, List.of("a key"), "system_can_manage_cluster");
        authorize(ALERT_SERVICE, "findAll", caller, List.of(PAGE));
        authorize(ALERT_SERVICE, "countUnacknowledged", caller, List.of());
        assertRefused(ALERT_SERVICE, "acknowledge", caller, List.of("an-alert"), "system_can_manage_alerts");
        // how far each organization has come is read with the organizations, the directory with the cluster, and
        // the conversations applications are built in by who reads conversations
        authorize(ACTIVITY_SERVICE, "findAll", caller, Arrays.asList(null, null, PAGE));
        authorize(ACTIVITY_SERVICE, "findSummary", caller, Arrays.asList((Object) null));
        authorize(ACTIVITY_SERVICE, "findHistory", caller, List.of(organization.getId(), 0));
        authorize(DIRECTORY_BROWSER_SERVICE, "findAll", caller, List.of(PAGE));
        authorize(USE_REVIEW_SERVICE, "findReviews", caller, Arrays.asList(null, null, PAGE));
        authorize(USE_REVIEW_SERVICE, "readConversation", caller, List.of(organization.getId(), "a-conversation"));
        authorize(USE_REVIEW_SERVICE, "findTurnTranscript", caller, List.of(organization.getId(), "a-conversation", 0));
        // a check on the caller's organization, which a system user has none of, is made on the system
        authorize(LOG_SERVICE, "serverHistory", caller, List.of(Map.of("telemetryServiceName", "kinotic-test")));
        assertRefused(MEMBER_SERVICE, "createMachine", caller, List.of("a machine"), "system_can_manage_machines");
        assertRefused(WORKLOAD_SERVICE, "stopWorkload", caller, List.of("wl-1"), "system_can_manage_workloads");
        assertRefused(ACCESS_SERVICE, "grant", caller, List.of(subject, AuthzConstants.SYSTEM_SUPPORT_ROLE), "system_can_manage_access");

        AccessExplanation explanation = await(access.explain(subject, "can_read_cluster"));
        assertTrue(explanation.allowed());
        assertEquals(List.of(grant.id()), explanation.through().stream().map(Grant::id).toList());
        assertFalse(await(access.explain(subject, "can_manage_machines")).allowed());
        assertTrue(await(access.findGrants()).contains(grant));

        await(access.revoke(grant.id()));
        assertTrue(awaitUntil(() -> !admitted(CLUSTER_SERVICE, "getClusterInfo", caller, List.of())), "support still read the cluster after its revocation");
        assertFalse(await(access.findGrants()).contains(grant));
    }

    @Test
    public void aMaintainerRunsTheSystemAndIsRefusedItsAuthorityAndANodesReports() throws Exception {
        SystemParticipantIdentity maintainer = systemUser("system-user");
        await(access.grant(new Subject(SubjectType.USER, maintainer.getId()), AuthzConstants.SYSTEM_MAINTAINER_ROLE));
        Participant caller = userParticipant(maintainer.getId());

        assertTrue(awaitUntil(() -> admitted(WORKLOAD_SERVICE, "stopWorkload", caller, List.of("wl-1"))), "the maintainer never managed workloads");
        authorize(ALERT_SERVICE, "acknowledge", caller, List.of("an-alert"));
        // granting roles or holding a machine's credentials would let the maintainer make itself an administrator
        assertRefused(ACCESS_SERVICE, "grant", caller, List.of(new Subject(SubjectType.USER, maintainer.getId()), AuthzConstants.SYSTEM_ADMIN_ROLE),
                      "system_can_manage_access");
        assertRefused(MEMBER_SERVICE, "createMachine", caller, List.of("a machine"), "system_can_manage_machines");
        assertRefused(MEMBER_SERVICE, "rotateSecret", caller, List.of(SEEDED_VM_MANAGER_ID), "system_can_manage_machines");
        // so would an administrator's new password
        assertRefused(MEMBER_SERVICE, "resetUserPassword", caller, List.of(SEEDED_ADMIN_ID), "system_can_manage_members");
        assertRefused(MEMBER_SERVICE, "addUser", caller, Arrays.asList("newcomer@kinotic.test", null), "system_can_manage_members");
        authorize(ORGANIZATION_SERVICE, "findOrganizations", caller, List.of(PAGE));
        // a listing of nodes with room is a read of nodes, checked on the system
        authorize(NODE_SERVICE, "findAvailableNode", caller, List.of(1, 1024, 1024));
        assertRefused(NODE_SERVICE, "registerNode", caller, List.of(NodeFixtures.registration("any-node", 1, 1024, 1024)), "vm_node_can_register_node");
    }

    @Test
    public void aRegistrarRegistersItselfAsANodeAndRemovesNone() throws Exception {
        MachineParticipantIdentity registrar = machine("tier registrar");
        MachineParticipantIdentity other = machine("tier bystander");
        SystemParticipantIdentity maintainer = systemUser("system-user");
        await(access.grant(new Subject(SubjectType.USER, registrar.getId()), VmNodeOrchestrationService.REGISTRAR_ROLE));
        await(access.grant(new Subject(SubjectType.USER, maintainer.getId()), AuthzConstants.SYSTEM_MAINTAINER_ROLE));
        Participant registrarCaller = machineParticipant(registrar.getId());
        Participant otherCaller = machineParticipant(other.getId());
        // a node is its machine, so the node the registrar registers carries the registrar's id
        String nodeId = registrar.getId();
        VmNodeRegistration node = NodeFixtures.registration(nodeId, 4, 4096, 10240);
        nodes.add(nodeId);
        String nodeObject = AuthzNameUtil.object(VmNodeService.RESOURCE_TYPE, nodeId);

        // the registrar role admits a machine to register itself and to report as itself
        assertTrue(awaitUntil(() -> admitted(NODE_SERVICE, "registerNode", registrarCaller, List.of(node))), "the registrar never registered");
        authorize(NODE_SERVICE, "heartbeat", registrarCaller, List.of(List.of()));
        authorize(NODE_SERVICE, "reportWorkloadStatus", registrarCaller, List.of(List.of()));
        assertRefused(NODE_SERVICE, "registerNode", otherCaller, List.of(node), "vm_node_can_register_node");
        assertRefused(NODE_SERVICE, "heartbeat", otherCaller, List.of(List.of()), "vm_node_can_register_node");

        // registered by the machine, the node is on the system, where the administrator reaches it and a
        // maintainer reads it and removes nothing
        await(runAs(registrarCaller, () -> nodeOrchestration.registerNode(node)));
        assertTrue(awaitUntil(() -> admitted(NODE_SERVICE, "deregisterNode", userParticipant(SEEDED_ADMIN_ID), List.of(nodeId))), "the administrator never reached the node");
        assertTrue(awaitUntil(() -> admitted(NODE_RECORD_SERVICE, "findHistory", userParticipant(maintainer.getId()), List.of(nodeId, PAGE))), "the maintainer never read the node");
        assertRefused(NODE_SERVICE, "deregisterNode", userParticipant(maintainer.getId()), List.of(nodeId), "vm_node_can_delete");
        // the registration grants the machine nothing on its node, so it removes none, its own included
        assertTrue(await(relationships.findGrants(SYSTEM, nodeObject)).isEmpty());
        assertRefused(NODE_SERVICE, "deregisterNode", registrarCaller, List.of(nodeId), "vm_node_can_delete");
        // only a machine is a node
        assertInstanceOf(AuthorizationException.class,
                         failure(() -> runAs(userParticipant(SEEDED_ADMIN_ID), () -> nodeOrchestration.registerNode(node))));

        // the deregistration's finalizer takes the node out of the graph
        await(nodeOrchestration.deregisterNode(nodeId));
        assertTrue(awaitUntil(() -> await(vmNodeService.findById(nodeId)) == null), "the node was never finalized");
        assertTrue(awaitUntil(() -> storedOn(SYSTEM, nodeObject).isEmpty()), "the node is still in the graph");
    }

    @Test
    public void aSystemGrantNamesOnlyTheSystemsStaff() throws Exception {
        OrganizationParticipantIdentity member = member(TEST_ORG_ID, "member");
        SystemParticipantIdentity user = systemUser("system-user");

        assertInstanceOf(IllegalArgumentException.class,
                         failure(() -> access.grant(new Subject(SubjectType.USER, member.getId()), AuthzConstants.SYSTEM_SUPPORT_ROLE)));
        assertInstanceOf(IllegalArgumentException.class,
                         failure(() -> access.grant(new Subject(SubjectType.GROUP, user.getId()), AuthzConstants.SYSTEM_SUPPORT_ROLE)));
        assertInstanceOf(IllegalArgumentException.class,
                         failure(() -> access.grant(new Subject(SubjectType.USER, user.getId()), "project.editor-of-nothing")));
        assertInstanceOf(IllegalArgumentException.class, failure(() -> access.revoke("no-such-grant")));
        // the roles a system grant can name are the system's own and those of the types on it, none of an
        // organization's or a tenant's
        List<RoleDefinition> defined = await(access.findRoles());
        List<String> roles = defined.stream().map(RoleDefinition::id).toList();
        assertTrue(roles.containsAll(List.of(AuthzConstants.SYSTEM_ADMIN_ROLE, AuthzConstants.SYSTEM_MAINTAINER_ROLE, AuthzConstants.SYSTEM_SUPPORT_ROLE,
                                             VmNodeOrchestrationService.REGISTRAR_ROLE)), roles.toString());
        Set<String> organizationTree = Set.of(AuthzConstants.ORGANIZATION_TYPE, AuthzConstants.APPLICATION_TYPE, AuthzConstants.PROJECT_TYPE,
                                              AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.TENANT_TYPE);
        assertTrue(defined.stream().noneMatch(role -> organizationTree.contains(role.resourceType())), roles.toString());
        assertTrue(defined.stream().allMatch(role -> role.grantableOn().contains(AuthzConstants.SYSTEM_TYPE)), roles.toString());
        assertInstanceOf(IllegalArgumentException.class,
                         failure(() -> access.grant(new Subject(SubjectType.USER, user.getId()), AuthzConstants.ORGANIZATION_ADMIN_ROLE)));
    }

    @Test
    public void theTelemetryTenantFollowsTheSystemGrant() throws Exception {
        SystemParticipantIdentity newcomer = systemUser("system-user");
        SystemParticipantIdentity support = systemUser("system-user");
        await(access.grant(new Subject(SubjectType.USER, support.getId()), AuthzConstants.SYSTEM_SUPPORT_ROLE));
        ServerLogQuery query = new ServerLogQuery().setTelemetryServiceName("kinotic-test").setStart(0).setEnd(1).setLimit(1);
        List<Object> request = List.of(Map.of("telemetryServiceName", "kinotic-test"));

        // the gateway admits a system user to the system's logs through a system grant alone, and the service
        // refuses the system's tenant to an organization's member
        assertRefused(LOG_SERVICE, "serverHistory", userParticipant(newcomer.getId()), request, "organization_can_read_telemetry");
        assertInstanceOf(AuthorizationException.class, failure(() -> runAsOrganization(() -> logService.serverHistory(query))));
        assertTrue(awaitUntil(() -> admitted(LOG_SERVICE, "serverHistory", userParticipant(support.getId()), request)),
                   "support was never admitted to the system's logs");
    }

    // How many grants of the role the system holds for the subject
    private long grantsOf(String subjectId, String roleId) throws Exception {
        Subject subject = new Subject(SubjectType.USER, subjectId);
        return await(access.findGrants()).stream().filter(grant -> roleId.equals(grant.roleId()) && subject.equals(grant.subject())).count();
    }

    private static Throwable failure(java.util.function.Supplier<Future<?>> call) {
        Throwable ret;
        try {
            await(call.get());
            ret = null;
        } catch (ExecutionException e) {
            ret = e.getCause();
        } catch (Exception e) {
            ret = e;
        }
        return ret;
    }

    private static Participant userParticipant(String id) {
        return new DefaultSystemParticipant(id, Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY, ParticipantConstants.PARTICIPANT_TYPE_USER), List.of());
    }

    private static Participant machineParticipant(String id) {
        return new DefaultSystemParticipant(id, Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY, ParticipantConstants.PARTICIPANT_TYPE_MACHINE), List.of());
    }



    // A system machine is a machine with no organization, as the console provisions one
    private MachineParticipantIdentity machine(String displayName) throws Exception {
        MachineParticipantIdentity machine = new MachineParticipantIdentity();
        machine.setMachineType(MachineType.CLIENT).setDisplayName(displayName);
        return await(identityService.createMachine(machine)).machine();
    }

    private Organization organization() throws Exception {
        Organization organization = new Organization();
        organization.setName("Tier " + suffix()).setDescription("system tier");
        return await(organizationService.createSync(organization));
    }

    private boolean reconciledTo(String hash) throws Exception {
        AuthzStore store = await(stores.findById(AuthzStoreService.SYSTEM));
        ReconcileState<AuthzModelRevision> state = store.getState();
        return state.isReconciled() && state.getObserved() != null && hash.equals(state.getObserved().hash());
    }
}
