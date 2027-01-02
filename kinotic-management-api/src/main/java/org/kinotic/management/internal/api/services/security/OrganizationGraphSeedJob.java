package org.kinotic.management.internal.api.services.security;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.authz.api.config.AuthzProperties;
import org.kinotic.authz.api.config.KinoticAuthzProperties;
import org.kinotic.authz.api.model.RelationshipTuple;
import org.kinotic.authz.api.services.ObjectLockService;
import org.kinotic.authz.api.services.RelationshipService;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.model.security.identity.OrganizationParticipantIdentity;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.repositories.AuthzStoreRepository;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.domain.api.services.security.AuthzModelService;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.api.utils.AuthzGraphUtil;
import org.kinotic.domain.api.utils.CursorPaging;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.Tasks;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.kinotic.management.api.services.security.AuthzGraphSeedJob;
import org.kinotic.management.internal.api.services.ApplicationStoreProvisioner;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.kinotic.authz.api.services.AuthzStoreService.SYSTEM;

/**
 * Places every organization and application stored without a place in the authorization graph. An organization
 * not yet on the system is placed with its enabled users as its members and its creator, while an enabled user of
 * it, as its administrator, or with every enabled user as its administrator where
 * {@link AuthzProperties#isSeedPriorAccess()} is set; an application without a store is provisioned one, so its
 * users are answered by a store of its own. A sign-up and an application's creation do the same for what they create, and this gives the
 * records a migration seeds the tuples those services would have written. An organization on the system and an
 * application with a store, whatever was granted or revoked since, are left as they are. A run that leaves an
 * organization or an application unplaced fails.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrganizationGraphSeedJob implements AuthzGraphSeedJob {

    private static final int PAGE_SIZE = 100;

    private final AuthzModelService models;
    private final OrganizationService organizations;
    private final ParticipantIdentityService identities;
    private final ApplicationRepository applications;
    private final AuthzStoreRepository records;
    private final ApplicationStoreProvisioner provisioner;
    private final RelationshipService relationships;
    private final ObjectLockService locks;
    private final KinoticAuthzProperties properties;

    @Override
    public JobDefinition createJobDefinition() {
        return JobDefinition.create("Places the organizations and applications stored without a place in the authorization graph")
                            .name("seed-organization-graph")
                            .version("1")
                            // an application's store is provisioned with the model the system's services imply
                            // then, and the role every user may be granted the rows by is granted in it at once
                            .task(Tasks.fromCallable("Wait for the system model",
                                                     () -> models.awaitSystemModel(List.of(AuthzConstants.ORGANIZATION_ADMIN_ROLE,
                                                                                           ApplicationStoreProvisioner.ROWS_ROLE))))
                            .task(Tasks.fromCallable("Place organizations and applications", this::placeAll));
    }

    private Future<Void> placeAll() {
        AtomicInteger placed = new AtomicInteger();
        AtomicInteger failed = new AtomicInteger();
        return CursorPaging.forEachPage(organizations::findAll, PAGE_SIZE, Sort.by("id"), page -> {
            Future<Void> ret = Future.succeededFuture();
            for (Organization organization : page) {
                // one organization that fails leaves the others to be placed, and its applications
                ret = ret.compose(v -> counted(place(organization), placed, failed, "Organization " + organization.getId()))
                         .compose(v -> placeApplications(organization.getId(), placed, failed));
            }
            return ret;
        }).map(v -> {
            log.info("Placed {} organization(s) and application(s) in the authorization graph", placed.get());
            if (failed.get() > 0) {
                throw new IllegalStateException(failed.get() + " organization(s) and application(s) could not be placed in the authorization graph");
            }
            return null;
        });
    }

    private Future<Void> placeApplications(String organizationId, AtomicInteger placed, AtomicInteger failed) {
        return CursorPaging.forEachPage(pageable -> applications.findAll(organizationId, pageable), PAGE_SIZE, Sort.by("id"), page -> {
            Future<Void> ret = Future.succeededFuture();
            for (Application application : page) {
                ret = ret.compose(v -> counted(provision(application), placed, failed,
                                               "Application " + application.getId() + " of " + organizationId));
            }
            return ret;
        });
    }

    // Counts what was placed, and what failed so the run fails once the rest is placed
    private static Future<Void> counted(Future<Boolean> placement, AtomicInteger placed, AtomicInteger failed, String what) {
        return placement.map(did -> {
                            if (did) {
                                placed.incrementAndGet();
                            }
                            return (Void) null;
                        })
                        .recover(e -> {
                            log.warn("{} could not be placed in the authorization graph: {}", what, e.getMessage());
                            failed.incrementAndGet();
                            return Future.succeededFuture();
                        });
    }

    // Under the lock a caller creating or deleting the application holds, so one of the two creates its store. The
    // application is read again there: the one listed may be a create still provisioning, which has its record once
    // the lock is free, or which failed and deleted the application again
    private Future<Boolean> provision(Application listed) {
        String organizationId = listed.getOrganizationId();
        String applicationId = listed.getId();
        return locks.exclusively(AuthzGraphUtil.authzApplication(organizationId, applicationId),
                                 () -> applications.findById(applicationId, organizationId).compose(application -> {
                                     Future<Boolean> ret;
                                     if (application == null) {
                                         ret = Future.succeededFuture(false);
                                     } else if (application.isDeleting()) {
                                         // the delete job releases the application's store, so one made here would outlive
                                         // it and be taken over by an application created under its id. Its place under
                                         // its organization is what lets an administrator run a failed delete again
                                         ret = relationships.ensure(SYSTEM, List.of(ApplicationStoreProvisioner.containment(organizationId, applicationId)))
                                                            .map(false);
                                     } else {
                                         ret = records.findById(AuthzGraphUtil.authzApplicationId(organizationId, applicationId))
                                                      .compose(record -> record != null
                                                              ? Future.succeededFuture(false)
                                                              : provisioner.provisionStored(application).map(true));
                                     }
                                     return ret;
                                 }));
    }

    private Future<Boolean> place(Organization organization) {
        RelationshipTuple containment = AuthzGraphUtil.organizationContainment(organization.getId());
        return relationships.holds(SYSTEM, containment)
                            .compose(held -> held ? Future.succeededFuture(false) : placed(organization, containment));
    }

    // The containment is written last, so a run cut short leaves the organization for the next run to place again,
    // and an administrator's grant made twice is held once
    private Future<Boolean> placed(Organization organization, RelationshipTuple containment) {
        Set<String> enabled = new HashSet<>();
        return members(organization.getId(), enabled)
                .compose(v -> {
                    Set<String> administrators = new HashSet<>();
                    if (properties.getAuthz().isSeedPriorAccess()) {
                        // every member administered the organization while nothing decided what a member may do
                        administrators.addAll(enabled);
                    } else if (organization.getCreatedBy() != null && enabled.contains(organization.getCreatedBy())) {
                        // the creator administers the organization while it is an enabled member of it
                        administrators.add(organization.getCreatedBy());
                    }
                    Future<Void> ret = Future.succeededFuture();
                    for (String administrator : administrators) {
                        ret = ret.compose(w -> relationships.bind(SYSTEM, AuthzConstants.ORGANIZATION_ADMIN_ROLE,
                                                                  AuthzGraphUtil.authzUser(administrator), containment.object())
                                                            .mapEmpty());
                    }
                    return ret;
                })
                .compose(v -> relationships.ensure(SYSTEM, List.of(containment)))
                .map(true);
    }

    // Collects the ids of the organization's enabled users
    private Future<Void> members(String organizationId, Set<String> enabled) {
        return CursorPaging.forEachPage(pageable -> identities.findOrganizationUsers(organizationId, pageable), PAGE_SIZE, Sort.by("id"), page -> {
            for (OrganizationParticipantIdentity member : page) {
                if (member.isEnabled()) {
                    enabled.add(member.getId());
                }
            }
            return Future.succeededFuture();
        });
    }
}
