package org.kinotic.management.internal.api.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.authz.api.config.AuthzProperties;
import org.kinotic.authz.api.config.KinoticAuthzProperties;
import org.kinotic.authz.api.model.AuthzModel;
import org.kinotic.authz.api.model.AuthzNameUtil;
import org.kinotic.authz.api.model.RelationshipTuple;
import org.kinotic.authz.api.model.Resource;
import org.kinotic.authz.api.model.Subject;
import org.kinotic.authz.api.model.SubjectType;
import org.kinotic.authz.api.services.AuthzModelGenerator;
import org.kinotic.authz.api.services.AuthzStoreService;
import org.kinotic.authz.api.services.RelationshipService;
import org.kinotic.authz.api.services.RolePermissionsService;
import org.kinotic.core.api.crud.CursorPageable;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.core.api.directory.ServiceDirectory;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.AuthzModelRevision;
import org.kinotic.domain.api.model.AuthzStore;
import org.kinotic.domain.api.model.Tenant;
import org.kinotic.domain.api.model.security.identity.MachineType;
import org.kinotic.domain.api.repositories.AuthzStoreRepository;
import org.kinotic.domain.api.repositories.EntityDefinitionRepository;
import org.kinotic.domain.api.repositories.GroupRepository;
import org.kinotic.domain.api.repositories.RoleRepository;
import org.kinotic.domain.api.services.security.AuthzModelService;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.api.services.security.GroupService;
import org.kinotic.domain.api.services.security.RoleService;
import org.kinotic.domain.api.utils.AuthzGraphUtil;
import org.kinotic.domain.api.utils.CursorPaging;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.kinotic.management.api.model.deployment.MicroserviceDeployment;
import org.kinotic.management.api.repositories.MicroserviceDeploymentRepository;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.kinotic.authz.api.services.AuthzStoreService.SYSTEM;

/**
 * Places an application in the authorization graph: under its organization in the system's store, and in a
 * store of its own, running the kernel model, the system's tenant services included, with its roles so the
 * application's users and tenants can be placed in it and granted on at once, its default group, which every user
 * of the application joins, and the store's record, which the reconciler keeps in step with the application's
 * entity definitions and registered services from then on. Whatever the application already holds, its projects,
 * entity definitions and users, is placed with it, the users in the default group, and the machines of its running
 * microservices are granted what a deployment grants them. Where {@link AuthzProperties#isSeedPriorAccess()} is
 * set, the default group of an application stored before it had a store is granted the rows of the application's
 * entity definitions.
 * The store's record is written last, so an application whose store has no record is one still to be provisioned,
 * and provisioning it again completes what an earlier attempt left.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ApplicationStoreProvisioner {

    /**
     * The role holding the rows of every entity definition of the application it is granted on, to read, edit and
     * delete.
     */
    public static final String ROWS_ROLE = AuthzNameUtil.roleId(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.ADMIN);

    private static final int PAGE_SIZE = 500;

    private final AuthzStoreService stores;
    private final AuthzModelGenerator generator;
    private final RelationshipService relationships;
    private final RolePermissionsService rolePermissions;
    private final AuthzStoreRepository records;
    private final ServiceDirectory directory;
    private final ProjectRepository projects;
    private final EntityDefinitionRepository entityDefinitions;
    private final ParticipantIdentityService identities;
    private final RoleRepository roles;
    private final GroupRepository groups;
    private final GroupService groupService;
    private final MicroserviceDeploymentRepository microserviceDeployments;
    private final AuthzModelService models;
    private final RoleService roleService;
    private final KinoticAuthzProperties properties;

    /**
     * Places an application just created in the graph and gives it its store, whose default group holds no role.
     * The caller holds the application's lock,
     * {@link org.kinotic.authz.api.services.ObjectLockService#exclusively}, and has found no record of the store
     * under it: the store of an application that has one runs the model of the application's services, which
     * provisioning would write the kernel model over.
     *
     * @param application the application, as stored
     * @return the application
     */
    public Future<Application> provision(Application application) {
        return provision(application, false);
    }

    /**
     * Places an application stored without a store in the graph and gives it its store, as
     * {@link #provision(Application)} does for one just created. Where {@link AuthzProperties#isSeedPriorAccess()} is
     * set, the application's default group is granted the rows of its entity definitions, so its users keep the access
     * they had. The caller holds the application's lock and has found no record of the store under it.
     *
     * @param application the application, as stored
     * @return the application
     */
    public Future<Application> provisionStored(Application application) {
        return provision(application, properties.getAuthz().isSeedPriorAccess());
    }

    private Future<Application> provision(Application application, boolean keepPriorAccess) {
        String organizationId = application.getOrganizationId();
        return relationships.ensure(SYSTEM, List.of(containment(organizationId, application.getId())))
                            .compose(v -> directory.findSystemDefinitions())
                            .map(system -> generator.applicationModel(system, List.of()))
                            .compose(kernel -> provision(application, kernel, keepPriorAccess))
                            .map(application);
    }

    /**
     * Takes an application out of the graph with every grant made on it, and deletes its store with everything in
     * it, the rows of the roles and of the groups it held and the store's record, so an application created under
     * the same id afterwards starts with no grant, no role or group of its own and an empty store. The caller holds
     * the application's lock, {@link org.kinotic.authz.api.services.ObjectLockService#exclusively}.
     *
     * @param organizationId the application's organization
     * @param applicationId  the application
     * @return a future completing once the graph holds nothing of the application
     */
    public Future<Void> release(String organizationId, String applicationId) {
        String store = AuthzGraphUtil.authzApplicationId(organizationId, applicationId);
        return relationships.removeObject(SYSTEM, AuthzGraphUtil.authzApplication(organizationId, applicationId))
                            .compose(v -> stores.deleteStore(store))
                            .compose(v -> roles.deleteAllForApplication(applicationId, organizationId))
                            .compose(v -> groups.deleteAllForApplication(applicationId, organizationId))
                            .compose(v -> records.deleteByIdSync(store));
    }

    /**
     * Takes a tenant out of its application's store: every grant made on it, on a definition within it or to its
     * users as a whole, the memberships of its users and its place under the application, so a tenant created again
     * under its id starts with none of them.
     *
     * @param tenant the tenant, as stored
     * @return a future completing once the store holds nothing of the tenant
     */
    public Future<Void> removeTenant(Tenant tenant) {
        String store = AuthzGraphUtil.authzApplicationId(tenant.getOrganizationId(), tenant.getApplicationId());
        String tenantObject = AuthzNameUtil.object(AuthzConstants.TENANT_TYPE, tenant.getId());
        // a definition within the tenant holds the tenant's edge once it is granted on, so the ones granted on are
        // read from the store
        return relationships.removeObjectsOf(store, tenantObject, AuthzConstants.TENANT_DEFINITION_TYPE)
                .compose(v -> relationships.removeSubject(store, AuthzNameUtil.userset(new Subject(SubjectType.TENANT, tenant.getId()))))
                .compose(v -> relationships.removeObject(store, tenantObject));
    }

    /**
     * The tuple placing an application under its organization in the system's store.
     *
     * @param organizationId the application's organization
     * @param applicationId  the application
     * @return the containment tuple
     */
    public static RelationshipTuple containment(String organizationId, String applicationId) {
        return AuthzGraphUtil.containment(AuthzNameUtil.object(AuthzConstants.ORGANIZATION_TYPE, organizationId),
                                          AuthzGraphUtil.authzApplication(organizationId, applicationId));
    }

    private Future<Void> provision(Application application, AuthzModel kernel, boolean keepPriorAccess) {
        String store = AuthzGraphUtil.authzApplicationId(application.getOrganizationId(), application.getId());
        AuthzStore created = new AuthzStore().setId(store)
                                             .setOrganizationId(application.getOrganizationId())
                                             .setApplicationId(application.getId());
        // The kernel model and its roles admit the membership tuples written at user creation and the grants made
        // before any service of the application registers. The record is written last, with the kernel model as
        // its intent: a service registered before the worker's first run stamps a record that exists, the master
        // reconciles the record to the model the services imply on its next look, and a placement that failed
        // leaves the application without a record, for createApplicationIfNotExist or OrganizationGraphSeedJob to
        // provision again
        return stores.ensureStore(store)
                     .compose(id -> rolePermissions.ensureModelWithRoles(store, kernel))
                     .compose(engine -> relationships.ensure(store, List.of(placement(store))))
                     .compose(v -> groupService.ensureDefaultGroup(application))
                     .compose(v -> placeHoldings(application))
                     .compose(v -> keepPriorAccess ? grantRowsToEveryUser(application) : Future.succeededFuture())
                     .compose(v -> records.updateDesired(store, new AuthzModelRevision(kernel.hash()), created, "application created"))
                     .onSuccess(v -> log.info("Provisioned the authorization store of application {}", store))
                     .mapEmpty();
    }

    // An application stored without a store, by a migration or by a deployment that had no stores yet, holds
    // projects, definitions, users and running microservices that were never placed; one created by the service
    // holds none yet
    private Future<Void> placeHoldings(Application application) {
        String organizationId = application.getOrganizationId();
        String applicationId = application.getId();
        String store = AuthzGraphUtil.authzApplicationId(organizationId, applicationId);
        return eachPage(pageable -> projects.findAllForApplication(applicationId, organizationId, pageable),
                        page -> relationships.ensure(SYSTEM, page.stream().map(DefaultProjectService::containment).toList()))
                .compose(v -> eachPage(pageable -> entityDefinitions.findAllForApplication(applicationId, organizationId, pageable),
                                       page -> {
                                           List<RelationshipTuple> placed = page.stream().map(DefaultEntityDefinitionService::containment).toList();
                                           return relationships.ensure(SYSTEM, placed).compose(w -> relationships.ensure(store, placed));
                                       }))
                .compose(v -> eachPage(pageable -> identities.findApplicationUsers(organizationId, applicationId, pageable),
                                       page -> relationships.ensure(store, page.stream()
                                                                                   .flatMap(user -> AuthzGraphUtil.applicationUserTuples(user).stream())
                                                                                   .toList())))
                .compose(v -> microserviceDeployments.findAllForApplication(applicationId, organizationId))
                .compose(this::bindRuntimeMachines);
    }

    // One grant to the application's default group, which the users it has are in and the ones that sign up later
    // join, each holding it within its own tenant: what a user could do with the rows of the application's
    // definitions while nothing decided it. An administrator revokes it once the application's own roles are granted
    private Future<Void> grantRowsToEveryUser(Application application) {
        String defaultGroup = AuthzGraphUtil.defaultGroupId(application.getOrganizationId(), application.getId());
        return roleService.grant(application,
                                 new Subject(SubjectType.GROUP, defaultGroup),
                                 ROWS_ROLE,
                                 new Resource(AuthzConstants.APPLICATION_TYPE, application.getId()))
                          .mapEmpty();
    }

    // A microservice's machine is bound when its VM is created and a later deployment restarts the process inside
    // that VM, so the machine of a VM created while the application had no store is bound here. Services of other
    // servers declare some of the roles, which the system's model has once those servers have registered
    private Future<Void> bindRuntimeMachines(List<MicroserviceDeployment> deployments) {
        List<MicroserviceDeployment> withMachine = deployments.stream()
                                                              .filter(deployment -> deployment.getMachineIdentityId() != null)
                                                              .toList();
        Future<Void> ret = Future.succeededFuture();
        if (!withMachine.isEmpty()) {
            MicroserviceDeployment first = withMachine.getFirst();
            ret = models.awaitSystemModel(runtimeGrants(first).keySet()).mapEmpty();
            for (MicroserviceDeployment deployment : withMachine) {
                String machine = AuthzGraphUtil.authzUser(deployment.getMachineIdentityId());
                for (Map.Entry<String, String> grant : runtimeGrants(deployment).entrySet()) {
                    ret = ret.compose(v -> relationships.bind(SYSTEM, grant.getKey(), machine, grant.getValue()).mapEmpty());
                }
            }
        }
        return ret;
    }

    private static Map<String, String> runtimeGrants(MicroserviceDeployment deployment) {
        return AuthzGraphUtil.deployMachineGrants(MachineType.APP_RUNTIME, deployment.getOrganizationId(),
                                                  deployment.getApplicationId(), deployment.getProjectId());
    }

    // Pages in id order, which orders the documents uniquely
    private static <T> Future<Void> eachPage(Function<CursorPageable, Future<Page<T>>> listing, Function<List<T>, Future<Void>> action) {
        return CursorPaging.forEachPage(listing, PAGE_SIZE, Sort.by("id"), action);
    }

    // The one tuple the application holds in its own store: everyone is placed on it, which the placement of each
    // definition under it is read through
    private static RelationshipTuple placement(String store) {
        return new RelationshipTuple(AuthzConstants.EVERYONE, AuthzConstants.PLACED_RELATION, AuthzNameUtil.object(AuthzConstants.APPLICATION_TYPE, store));
    }
}
