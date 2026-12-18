package org.kinotic.authz.internal.api.services;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import dev.openfga.sdk.api.model.CheckRequest;
import dev.openfga.sdk.api.model.CheckRequestTupleKey;
import dev.openfga.sdk.api.model.CheckResponse;
import dev.openfga.sdk.api.model.ConsistencyPreference;
import dev.openfga.sdk.api.model.ContextualTupleKeys;
import dev.openfga.sdk.api.model.ListObjectsRequest;
import dev.openfga.sdk.api.model.TupleKey;
import dev.openfga.sdk.errors.ApiException;
import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.authz.api.model.AccessExplanation;
import org.kinotic.authz.api.model.AuthzModel;
import org.kinotic.authz.api.model.AuthzNameUtil;
import org.kinotic.authz.api.model.Consistency;
import org.kinotic.authz.api.model.Grant;
import org.kinotic.authz.api.model.RelationshipTuple;
import org.kinotic.authz.api.model.Resource;
import org.kinotic.authz.api.model.Subject;
import org.kinotic.authz.api.model.SubjectType;
import org.kinotic.authz.api.services.AccessCheckService;
import org.kinotic.authz.api.services.AuthzStoreService;
import org.kinotic.authz.api.services.RolePermissionsService;
import org.kinotic.core.api.annotations.KinoticConsumer;
import org.kinotic.core.api.event.EventDelivery;
import org.kinotic.core.api.utils.KinoticUtil;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.function.Supplier;

@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultAccessCheckService implements AccessCheckService {

    private static final long HELD_ROLES_CAPACITY = 100_000;
    private static final Duration HELD_ROLES_RETENTION = Duration.ofMinutes(5);
    // how long after a listing of held roles began a check still shares it
    private static final long SHARED_LISTING_NANOS = TimeUnit.MILLISECONDS.toNanos(DefaultRelationshipService.ANNOUNCE_DEADLINE_MILLIS);

    private final OpenFgaService fga;
    private final DefaultAuthzStoreService stores;
    private final RolePermissionsService rolePermissions;
    // The ids of the roles a user holds on anything in a store, as last listed, by heldRolesKey. A check names them
    // so the engine reads the bindings of those roles alone. A membership that gives a user roles drops the user's
    // list on every server (handleHeldRolesChanged), and a role the user no longer holds names a binding the user
    // is no member of
    private final Cache<String, Set<String>> heldRoles = Caffeine.newBuilder()
                                                                 .maximumSize(HELD_ROLES_CAPACITY)
                                                                 .expireAfterWrite(HELD_ROLES_RETENTION)
                                                                 .build();
    // The listings of held roles under way, by heldRolesKey, each key's in the order they began: the checks of a
    // user made before its list is kept share the newest. A listing is kept when it ends among those under way for
    // its key, which it no longer is after a drop, since it may predate the membership, or after a listing begun
    // later was kept. Guarded by heldRolesLock, as are the puts and drops of heldRoles
    private final Map<String, Deque<HeldRolesListing>> heldRolesListings = new HashMap<>();
    private final Object heldRolesLock = new Object();

    // What a user holds when it is one of those a grant to a group, a tenant or an application stands for
    private static RelationshipTuple oneOf(String user, Subject subject) {
        return new RelationshipTuple(user, subject.type().getRelation(), AuthzNameUtil.object(subject.type().getObjectType(), subject.id()));
    }

    @Override
    public Future<AccessExplanation> explain(String store,
                                             AuthzModel model,
                                             RelationshipTuple holds,
                                             List<RelationshipTuple> context,
                                             List<Grant> grants) {
        // a permission of an application's own services is asked as the relation standing for them all, by its name
        boolean ofService = model.servicePermissions().containsKey(holds.relation());
        RelationshipTuple asked = ofService
                ? new RelationshipTuple(holds.user(), DefaultAuthzModelGenerator.SERVICE_PERMISSION, holds.object())
                : holds;
        String named = ofService ? holds.relation() : definitionOf(holds.object());
        List<RelationshipTuple> contextual = new ArrayList<>(context);
        contextual.addAll(holdingByDeclaration(store, model.rolesHolding(holds.relation())));
        // a role's permissions are held by users, so the engine answers no for a group or a tenant asked about as a
        // whole, which holds the permission when a grant made to it gives it
        boolean aUser = AuthzConstants.USER_TYPE.equals(AuthzNameUtil.typeOf(holds.user()));
        Subject subject = AuthzNameUtil.subjectOf(holds.user());
        // a role has a relation only for the permissions of its home and of the types inside it, and the engine
        // refuses a check for any other, so a grant of a role that cannot hold the permission is left out unasked,
        // as is one made to another user
        List<Grant> candidates = grants.stream()
                                       .filter(grant -> grant.subject().equals(subject) || aUser && grant.subject().type() != SubjectType.USER)
                                       .filter(grant -> model.hasRelation(AuthzNameUtil.typeOf(DefaultRolePermissionsService.roleObject(store, grant.roleId())), asked.relation()))
                                       .toList();
        // the groups and tenants the candidates were made to, each asked about once however many grants it has
        List<Subject> standingFor = candidates.stream().map(Grant::subject).filter(of -> !of.equals(subject)).distinct().toList();
        return stores.modelId(store).compose(modelId -> {
            // an administrator asks after changing access, so the answer must not predate the change: the roles the
            // user holds are listed for it, once for every check it makes, whatever list of them is kept
            Future<Set<String>> listed = aUser ? listHeldRoles(store, modelId, holds.user()) : Future.succeededFuture(Set.of());
            return listed.compose(heldRoleIds -> {
                Future<Boolean> allowed = aUser
                        ? check(store, modelId, checkRequest(asked, Consistency.HIGHER_CONSISTENCY, contextual, named, heldRoleIds), asked)
                        : Future.succeededFuture(false);
                return OpenFgaService.requestEach(standingFor, of -> {
                    RelationshipTuple oneOf = oneOf(holds.user(), of);
                    return check(store, modelId, checkRequest(oneOf, Consistency.HIGHER_CONSISTENCY, List.of(), "", heldRoleIds), oneOf);
                }).compose(memberships -> {
                    List<Grant> reaching = candidates.stream()
                                                     .filter(grant -> grant.subject().equals(subject) || memberships.get(standingFor.indexOf(grant.subject())))
                                                     .toList();
                    // a role is asked about once however many of the grants reaching the subject give it
                    List<String> roleIds = reaching.stream().map(Grant::roleId).distinct().toList();
                    return OpenFgaService.requestEach(roleIds, roleId -> bundles(store, modelId, roleId, asked, contextual, named))
                                         .compose(bundling -> allowed.map(holding -> {
                                             List<Grant> giving = reaching.stream()
                                                                          .filter(grant -> bundling.get(roleIds.indexOf(grant.roleId())))
                                                                          .toList();
                                             return aUser ? explanationOfUser(store, holds, holding, giving, grants.size())
                                                          : new AccessExplanation(!giving.isEmpty(), giving);
                                         }));
                });
            });
        });
    }

    // A user's explanation from the engine's answer and the grants found to give the permission. A permission is
    // only ever held through a grant made on the object or above it, so the two agree unless what they were read
    // from is inconsistent, which is logged with the causes to look into
    private AccessExplanation explanationOfUser(String store, RelationshipTuple holds, boolean holding, List<Grant> giving, int given) {
        AccessExplanation ret;
        if (!holding && !giving.isEmpty()) {
            // The engine refuses what a grant would give, and its refusal is the answer. One of:
            // - a grant given does not reach the object: the caller's lineage of the object is wrong
            // - a grant was revoked after the caller listed the grants and before the engine was asked
            // - the model the caller generated differs from the version the engine runs, so a role's relation
            //   answers differently in each
            log.warn("The store {} refuses {} what the grants {} would give it: a grant that does not reach the object, "
                             + "one revoked as this was asked, or a model other than the version the store runs",
                     store, KinoticUtil.singleLine(String.valueOf(holds)),
                     KinoticUtil.singleLine(String.valueOf(giving.stream().map(Grant::id).toList())));
            ret = new AccessExplanation(false, List.of());
        } else if (holding && giving.isEmpty()) {
            // The engine allows what no grant given explains. One of:
            // - a grant was made after the caller listed the grants and before the engine was asked
            // - the caller gave too few grants: its lineage of the object misses a resource a grant was made on
            // - the model the caller generated differs from the version the engine runs, so a grant was left out
            //   as one whose role cannot hold the permission, or its role answered no
            log.warn("The store {} allows {} what none of the {} grants given explains: a grant made as this was asked, "
                             + "one on a resource the grants given leave out, or a model other than the version the store runs",
                     store, KinoticUtil.singleLine(String.valueOf(holds)), given);
            ret = new AccessExplanation(true, List.of());
        } else {
            ret = new AccessExplanation(holding, giving);
        }
        return ret;
    }

    // Whether the role bundles the permission asked about, or one implying it
    private Future<Boolean> bundles(String store,
                                    String modelId,
                                    String roleId,
                                    RelationshipTuple asked,
                                    List<RelationshipTuple> context,
                                    String named) {
        // the role's relation also holds every permission a bundled one implies, and one bundled for what the
        // question names, which only a check evaluates
        RelationshipTuple bundles = new RelationshipTuple(AuthzConstants.EVERYONE, asked.relation(), DefaultRolePermissionsService.roleObject(store, roleId));
        return check(store, modelId, bundles, Consistency.HIGHER_CONSISTENCY, context, named);
    }

    @Override
    public Future<Boolean> check(String store, RelationshipTuple relationship, Consistency consistency, List<RelationshipTuple> context) {
        return stores.modelId(store).compose(modelId -> check(store, modelId, relationship, consistency, context, definitionOf(relationship.object())));
    }

    @Override
    public Future<Boolean> checkServicePermission(String store,
                                                  String user,
                                                  String permission,
                                                  String object,
                                                  Set<String> roles,
                                                  Consistency consistency) {
        RelationshipTuple relationship = new RelationshipTuple(user, DefaultAuthzModelGenerator.SERVICE_PERMISSION, object);
        List<RelationshipTuple> contextual = holdingByDeclaration(store, roles);
        return stores.modelId(store).compose(modelId -> check(store, modelId, relationship, consistency, contextual, permission));
    }

    // A built-in role of a type of an application's own services holds its permissions by the contracts declaring
    // them and by no stored tuple, so a check of one such permission takes each role holding it as holding every
    // permission of the services, for this check alone
    private static List<RelationshipTuple> holdingByDeclaration(String store, Set<String> roles) {
        List<RelationshipTuple> ret = new ArrayList<>();
        for (String roleId : roles) {
            ret.add(new RelationshipTuple(AuthzConstants.EVERYONE, DefaultAuthzModelGenerator.SERVICE_PERMISSION, DefaultRolePermissionsService.roleObject(store, roleId)));
        }
        return ret;
    }

    // The definition a question about an object is asked for: the object when it is one, the one of a definition
    // within a tenant, and the empty one, which no role names, for any other object
    private static String definitionOf(String about) {
        String ret = AuthzNameUtil.definitionOf(new Resource(AuthzNameUtil.typeOf(about), AuthzNameUtil.idOf(about)));
        return ret == null ? "" : ret;
    }

    /**
     * A check's request, for whichever version answers it.
     *
     * @param named what the question is asked for, a definition or a permission of the application's services,
     *              which a role bundling a permission for what its parts name is compared with; the engine refuses
     *              a check that reaches such a part with nothing to compare, so a question about anything else
     *              names the empty string
     * @param heldRoleIds the ids of the roles the user asked about holds in the store, whose bindings the engine reads
     */
    private static CheckRequest checkRequest(RelationshipTuple relationship,
                                             Consistency consistency,
                                             List<RelationshipTuple> context,
                                             String named,
                                             Set<String> heldRoleIds) {
        CheckRequest ret = new CheckRequest().consistency(preference(consistency))
                                             .tupleKey(new CheckRequestTupleKey().user(relationship.user())
                                                                                 .relation(relationship.relation())
                                                                                 ._object(relationship.object()));
        if (!context.isEmpty()) {
            List<TupleKey> contextual = new ArrayList<>();
            for (RelationshipTuple tuple : context) {
                contextual.add(new TupleKey().user(tuple.user()).relation(tuple.relation())._object(tuple.object()));
            }
            ret.contextualTuples(new ContextualTupleKeys().tupleKeys(contextual));
        }
        return ret.context(conditionContext(named, heldRoleIds));
    }

    // What the model's conditions compare a tuple with: the definition or service permission asked for, with its
    // hash, and the roles the user asked about holds
    private static Map<String, Object> conditionContext(String named, Set<String> heldRoleIds) {
        Map<String, Boolean> byRole = new TreeMap<>();
        heldRoleIds.forEach(roleId -> byRole.put(roleId, true));
        return Map.of(DefaultAuthzModelGenerator.CHECKED_DEFINITION, named,
                      DefaultAuthzModelGenerator.CHECKED_DEFINITION_HASH, DefaultRolePermissionsService.definitionHash(named),
                      DefaultAuthzModelGenerator.HELD_ROLES, byRole);
    }

    // Asks with the roles the user is known to hold
    private Future<Boolean> check(String store,
                                  String modelId,
                                  RelationshipTuple asked,
                                  Consistency consistency,
                                  List<RelationshipTuple> context,
                                  String named) {
        return knownHeldRoles(store, modelId, asked.user())
                .compose(heldRoleIds -> check(store, modelId, checkRequest(asked, consistency, context, named, heldRoleIds), asked));
    }

    // The roles kept for the user, or with none kept the ones the listing under way answers, begun when there is none
    private Future<Set<String>> knownHeldRoles(String store, String modelId, String user) {
        String key = heldRolesKey(store, user);
        Set<String> kept = heldRoles.getIfPresent(key);
        Future<Set<String>> ret;
        if (kept != null) {
            ret = Future.succeededFuture(kept);
        } else {
            synchronized (heldRolesLock) {
                Deque<HeldRolesListing> ofUser = heldRolesListings.get(key);
                HeldRolesListing underWay = ofUser == null ? null : ofUser.peekLast();
                // A write answers once its announcement has dropped the listings under way or
                // ANNOUNCE_DEADLINE_MILLIS has passed, so a listing begun less than that ago predates no write
                // that answered before this check. An older one is left to end and another begun, which also
                // keeps a listing the engine never ends from holding up the checks after it.
                // Each caller bridges the stage onto its own context
                ret = underWay != null && System.nanoTime() - underWay.startedNanos() < SHARED_LISTING_NANOS
                        ? KinoticUtil.toFuture(underWay.roles())
                        : listHeldRoles(store, modelId, user);
            }
        }
        return ret;
    }

    /**
     * Drops the roles kept for the users of a store whose memberships changed, so their next check lists them.
     */
    @KinoticConsumer(delivery = EventDelivery.CONFIRMED)
    public void handleHeldRolesChanged(HeldRolesChangedEvent event) {
        synchronized (heldRolesLock) {
            if (event.isEveryUser()) {
                String prefix = heldRolesKey(event.getStore(), "");
                heldRoles.asMap().keySet().removeIf(key -> key.startsWith(prefix));
                heldRolesListings.keySet().removeIf(key -> key.startsWith(prefix));
            } else {
                event.getUsers().forEach(user -> {
                    heldRoles.invalidate(heldRolesKey(event.getStore(), user));
                    heldRolesListings.remove(heldRolesKey(event.getStore(), user));
                });
            }
        }
    }

    private Future<Boolean> check(String store, String modelId, CheckRequest request, RelationshipTuple asked) {
        return requestCheck(store, modelId, request)
                .recover(e -> onNewestModel(store, modelId, e, newest -> requestCheck(store, newest, request), false, asked));
    }

    private static String heldRolesKey(String store, String user) {
        return store + "|" + user;
    }

    // Lists the roles the user holds on anything in the store as they are now, directly or as a member of what a
    // role was granted to, and keeps the list. The listing becomes the one under way for the user, which the
    // user's checks share until it ends. Everyone together is granted no role, so is listed none
    private Future<Set<String>> listHeldRoles(String store, String modelId, String user) {
        Future<Set<String>> ret;
        if (AuthzConstants.EVERYONE.equals(user)) {
            ret = Future.succeededFuture(Set.of());
        } else {
            String key = heldRolesKey(store, user);
            HeldRolesListing listing = new HeldRolesListing(new CompletableFuture<>(), System.nanoTime());
            synchronized (heldRolesLock) {
                heldRolesListings.computeIfAbsent(key, k -> new ArrayDeque<>()).addLast(listing);
            }
            // composed, so a listing that throws as it begins fails like any other and the checks sharing it are
            // answered. The list is kept until a membership drops it, so it must hold a grant made a moment before
            Future.succeededFuture().compose(begun -> listObjects(store, modelId, user, DefaultAuthzModelGenerator.HOLDER, DefaultAuthzModelGenerator.ROLE_HOLDERS,
                                                                  ConsistencyPreference.HIGHER_CONSISTENCY, Set.of())).<Set<String>>map(listed -> {
                Set<String> roles = new TreeSet<>();
                listed.forEach(object -> roles.add(AuthzNameUtil.idOf(object)));
                return roles;
            }).onComplete(listed -> {
                synchronized (heldRolesLock) {
                    Deque<HeldRolesListing> ofUser = heldRolesListings.get(key);
                    if (ofUser != null && ofUser.contains(listing)) {
                        if (listed.succeeded()) {
                            // the listings begun before this one would replace its list with an earlier one
                            HeldRolesListing begunBefore;
                            do {
                                begunBefore = ofUser.pollFirst();
                            } while (begunBefore != listing);
                            heldRoles.put(key, listed.result());
                        } else {
                            ofUser.remove(listing);
                        }
                        if (ofUser.isEmpty()) {
                            heldRolesListings.remove(key);
                        }
                    }
                }
                if (listed.succeeded()) {
                    listing.roles().complete(listed.result());
                } else {
                    listing.roles().completeExceptionally(listed.cause());
                }
            });
            ret = KinoticUtil.toFuture(listing.roles());
        }
        return ret;
    }

    // The engine refuses a request for what it names: a version of the store deleted and re-created under its name
    // since the caller read it, or a relation the version lacked when it was read and the newest has; the newest
    // version is read and answers once
    private <T> Future<T> onNewestModel(String store,
                                        String modelId,
                                        Throwable refusal,
                                        Function<String, Future<T>> request,
                                        T heldByNone,
                                        Object asked) {
        Future<T> ret;
        if (isValidationError(refusal)) {
            ret = stores.refreshModelId(store)
                        .compose(newest -> newest.equals(modelId) ? Future.failedFuture(refusal) : request.apply(newest))
                        // a relation or type the newest version lacks is held by no one: a permission of a type
                        // another store models, or of a service whose model the reconciler has yet to write
                        .recover(refused -> {
                            Future<T> answer;
                            if (isValidationError(refused)) {
                                // a relation or type a caller named reaches here as it was sent, and comes back
                                // in the engine's refusal
                                log.warn("The model of store {} cannot answer {}: {}", store,
                                         KinoticUtil.singleLine(String.valueOf(asked)), KinoticUtil.singleLine(refused.getMessage()));
                                answer = Future.succeededFuture(heldByNone);
                            } else {
                                answer = Future.failedFuture(refused);
                            }
                            return answer;
                        });
        } else {
            ret = Future.failedFuture(refusal);
        }
        return ret;
    }

    // A request the engine refused as invalid: the 400 it answers with for a version, type or relation the store
    // lacks. The SDK's FgaApiValidationError also covers the 422 of a request the engine throttled until it timed
    // out, which says nothing about the model
    private static boolean isValidationError(Throwable e) {
        return e instanceof ApiException api && api.getStatusCode() == 400;
    }

    private Future<Boolean> requestCheck(String store, String modelId, CheckRequest request) {
        request.authorizationModelId(modelId);
        return stores.storeIdOf(store).compose(id -> fga.check(id, request)).map(CheckResponse::getAllowed);
    }

    @Override
    public Future<List<String>> listObjects(String store, String user, String relation, String type, Consistency consistency) {
        // a listing names the roles the user holds as they are now
        return stores.modelId(store).compose(modelId -> listHeldRoles(store, modelId, user)
                .compose(heldRoleIds -> listObjects(store, modelId, user, relation, type, preference(consistency), heldRoleIds)
                        .compose(listed -> listNamedDefinitions(store, modelId, new RelationshipTuple(user, relation, type), consistency, heldRoleIds)
                                .map(named -> {
                                    Set<String> objects = new LinkedHashSet<>(listed);
                                    objects.addAll(named);
                                    return List.copyOf(objects);
                                }))));
    }

    // A role bundling a permission for the definitions it names holds it under a condition comparing the one
    // definition asked about, and a listing asks about none, so each definition a role the user holds names is
    // checked on its own: for whichever permission the role names it, since another permission may imply the one
    // listed. Only an application's roles name definitions
    private Future<List<String>> listNamedDefinitions(String store,
                                                      String modelId,
                                                      RelationshipTuple listed,
                                                      Consistency consistency,
                                                      Set<String> heldRoleIds) {
        Future<List<String>> ret;
        if (AuthzConstants.ENTITY_DEFINITION_TYPE.equals(listed.object()) && !AuthzStoreService.SYSTEM.equals(store)) {
            // the requests are begun sixteen at a time, and none is begun past the deadline
            long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(OpenFgaService.LIST_TIMEOUT_MILLIS);
            ret = OpenFgaService.requestEach(List.copyOf(heldRoleIds),
                                             roleId -> beforeDeadline(deadline, listed, () -> rolePermissions.findRolePermissions(store, roleId)))
                                .compose(ofRoles -> {
                                    Set<String> named = new TreeSet<>();
                                    ofRoles.forEach(ofRole -> named.addAll(ofRole.definitionPermissions().keySet()));
                                    return OpenFgaService.requestEach(List.copyOf(named), definition -> {
                                        RelationshipTuple asked = new RelationshipTuple(listed.user(), listed.relation(),
                                                                                        AuthzNameUtil.object(listed.object(), definition));
                                        return beforeDeadline(deadline, listed,
                                                              () -> check(store, modelId, checkRequest(asked, consistency, List.of(), definition, heldRoleIds), asked))
                                                .map(held -> held ? asked.object() : null);
                                    });
                                })
                                .map(held -> held.stream().filter(Objects::nonNull).toList());
        } else {
            ret = Future.succeededFuture(List.of());
        }
        return ret;
    }

    private static <T> Future<T> beforeDeadline(long deadline, RelationshipTuple listed, Supplier<Future<T>> request) {
        return System.nanoTime() < deadline
                ? request.get()
                : Future.failedFuture(new IllegalStateException("The definitions %s holds %s on through the roles naming them were not all checked within %d ms"
                                                                        .formatted(listed.user(), listed.relation(), OpenFgaService.LIST_TIMEOUT_MILLIS)));
    }

    private Future<List<String>> listObjects(String store,
                                             String modelId,
                                             String user,
                                             String relation,
                                             String type,
                                             ConsistencyPreference consistency,
                                             Set<String> heldRoleIds) {
        return requestListObjects(store, modelId, user, relation, type, consistency, heldRoleIds)
                .recover(e -> onNewestModel(store, modelId, e,
                                            newest -> requestListObjects(store, newest, user, relation, type, consistency, heldRoleIds),
                                            List.of(), user + " " + relation + " " + type));
    }

    private Future<List<String>> requestListObjects(String store,
                                                    String modelId,
                                                    String user,
                                                    String relation,
                                                    String type,
                                                    ConsistencyPreference consistency,
                                                    Set<String> heldRoleIds) {
        ListObjectsRequest request = new ListObjectsRequest()
                .authorizationModelId(modelId)
                .consistency(consistency)
                .user(user)
                .relation(relation)
                .type(type)
                .context(conditionContext("", heldRoleIds));
        return stores.storeIdOf(store).compose(id -> fga.listObjects(id, request));
    }

    private static ConsistencyPreference preference(Consistency consistency) {
        return consistency == Consistency.HIGHER_CONSISTENCY
                ? ConsistencyPreference.HIGHER_CONSISTENCY
                : ConsistencyPreference.MINIMIZE_LATENCY;
    }
}
