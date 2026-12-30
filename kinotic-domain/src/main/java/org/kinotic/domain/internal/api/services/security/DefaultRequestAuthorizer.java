package org.kinotic.domain.internal.api.services.security;

import com.github.benmanes.caffeine.cache.AsyncCache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.json.JsonObject;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.authz.api.model.AuthzNameUtil;
import org.kinotic.authz.api.model.Consistency;
import org.kinotic.authz.api.model.RelationshipTuple;
import org.kinotic.authz.api.model.Resource;
import org.kinotic.authz.api.services.AccessCheckService;
import org.kinotic.authz.api.services.AuthzStoreService;
import org.kinotic.core.api.annotations.KinoticConsumer;
import org.kinotic.core.api.directory.ServiceDirectory;
import org.kinotic.core.api.event.CRI;
import org.kinotic.core.api.event.EventConstants;
import org.kinotic.core.api.event.EventDelivery;
import org.kinotic.core.api.exceptions.AuthorizationException;
import org.kinotic.core.api.security.Participant;
import org.kinotic.core.api.security.RequestAuthorizer;
import org.kinotic.core.api.security.SecurityExceptionFactory;
import org.kinotic.core.api.utils.KinoticUtil;
import org.kinotic.domain.api.cache.CacheEvictionEvent;
import org.kinotic.domain.api.cache.EvictionSourceType;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.model.persistence.idl.decorators.MultiTenancyType;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.model.security.participant.ScopedParticipant;
import org.kinotic.domain.api.repositories.EntityDefinitionRepository;
import org.kinotic.domain.api.services.security.AuthzModelService;
import org.kinotic.domain.api.services.security.NamedQueryAuthorizer;
import org.kinotic.domain.api.services.security.RequestPermissionResolver;
import org.kinotic.domain.api.utils.AuthzGraphUtil;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.domain.internal.api.model.CheckedCall;
import org.kinotic.domain.internal.api.model.FunctionSpec;
import org.kinotic.domain.internal.api.model.ParameterReference;
import org.kinotic.domain.internal.api.model.ServiceType;
import org.kinotic.idl.api.schema.FunctionDefinition;
import org.kinotic.idl.api.schema.ParameterDefinition;
import org.kinotic.idl.api.schema.decorators.AuthzCheckC3Decorator;
import org.kinotic.idl.api.schema.decorators.AuthzPermissionChoice;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.kinotic.idl.api.utils.AuthzUtil;
import org.kinotic.sql.domain.Statement;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

import static org.kinotic.authz.api.services.AuthzStoreService.SYSTEM;

/**
 * The {@link RequestAuthorizer} over the authorization stores: a request is checked for the permission its function's
 * contract declares, on the object the contract names in the request, for the caller or the owner a delegate acts for.
 * <ul>
 *   <li>A function its contract marks unchecked is served; a function no contract covers is refused.</li>
 *   <li>An organization's machine calling an application's own service is served every function a contract covers when
 *       it is a runtime of the application, without holding the permission the contract declares, and refused every
 *       function, the unchecked too, when it is not.</li>
 *   <li>A check naming a permission resolver is made for the permission the resolver decides from the request; a
 *       request it decides nothing for is refused.</li>
 *   <li>An organization's members and the system's staff are checked in the system's store, an application's users
 *       and machines in the application's store.</li>
 *   <li>Where a check names the caller's scope, the caller is checked on the innermost level its scope names: its
 *       tenant, its application, its organization, or the system itself.</li>
 *   <li>A definition's rows are checked on the definition within the caller's tenant for an application's user where
 *       each tenant has its own, and on the definition itself where they belong to the application, for every other
 *       caller, and for a function its contract declares acting across tenants.</li>
 *   <li>A resource of a type an application's own services declare is checked where the type is declared, whatever
 *       the request carries. A type inside the tenant is checked on the caller's own tenant, or on the application for
 *       a caller in no tenant, and a request carrying the {@code tenantId} of any other tenant is refused; the service
 *       decides which of the type's resources belong to the tenant. Any other type is checked on the application.</li>
 * </ul>
 * A refusal is answered "Not authorized", followed by its reason when {@code kinotic.debug} is on.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultRequestAuthorizer implements RequestAuthorizer, NamedQueryAuthorizer {

    // a service's contract is read from the directory once and kept until the directory announces it written again;
    // the retention bounds how long a node that missed the announcement keeps an old check
    private static final Duration DEFINITION_RETENTION = Duration.ofMinutes(5);
    // the functions kept, whatever the number of services they are of: what is kept of a function is a few hundred
    // bytes, and an application runs thousands of services
    private static final long FUNCTION_CAPACITY = 250_000;
    private static final long SERVICE_TYPE_CAPACITY = 50_000;
    private static final long MULTI_TENANCY_CAPACITY = 50_000;

    private static final Resource CALLERS_TENANT = new Resource(AuthzConstants.TENANT_TYPE, "{" + AuthzConstants.TENANT_ID_REFERENCE + "}");
    private static final Resource CALLERS_APPLICATION = new Resource(AuthzConstants.APPLICATION_TYPE, "{" + AuthzConstants.APPLICATION_ID_REFERENCE + "}");
    // the scope levels a check can be made on, each named by the template of its id, innermost first: a caller
    // missing one is checked on the next, and one missing them all on the system
    private static final List<Resource> SCOPE_LEVELS = List.of(CALLERS_TENANT,
                                                               CALLERS_APPLICATION,
                                                               new Resource(AuthzConstants.ORGANIZATION_TYPE, "{" + AuthzConstants.ORGANIZATION_ID_REFERENCE + "}"));
    private static final String CAN_REGISTER_SERVICES = AuthzUtil.permissionName(AuthzConstants.APPLICATION_TYPE, AuthzConstants.CAN_REGISTER_SERVICES);
    private static final Resource SYSTEM_LEVEL = new Resource(AuthzConstants.SYSTEM_TYPE, AuthzConstants.SYSTEM_OBJECT_ID);
    // the check of a named query's statement names its definition as a function's check names a parameter
    private static final String STATEMENT_DEFINITION_PARAMETER = "entityDefinitionId";
    private static final String STATEMENT_DEFINITION_ID = "{" + STATEMENT_DEFINITION_PARAMETER + "}";
    private static final List<ParameterReference> STATEMENT_DEFINITION_REFERENCES =
            List.of(new ParameterReference(STATEMENT_DEFINITION_PARAMETER, STATEMENT_DEFINITION_PARAMETER, 0, List.of()));

    private final ObjectProvider<ServiceDirectory> directoryProvider;
    private final ObjectProvider<RequestPermissionResolver> permissionResolvers;
    private final AccessCheckService accessChecks;
    private final AuthzModelService models;
    private final EntityDefinitionRepository entityDefinitions;
    private final JsonMapper jsonMapper;
    private final Vertx vertx;
    private final SecurityExceptionFactory securityExceptions;
    private final AsyncCache<String, Map<String, FunctionSpec>> definitions = Caffeine.newBuilder()
                                                                                    .maximumWeight(FUNCTION_CAPACITY)
                                                                                    // a service kept with no function, as one the directory lacks is, still holds an entry
                                                                                    .weigher((String entryId, Map<String, FunctionSpec> functions) -> Math.max(1, functions.size()))
                                                                                    .expireAfterWrite(DEFINITION_RETENTION)
                                                                                    .buildAsync();
    // Each type of an application's own services, by serviceTypeKey: all a check needs of the model the services
    // deciding the type make, which is tens of kilobytes for each type. Read once and kept until the directory
    // announces the type decided again, with the retention a contract is kept by
    private final AsyncCache<String, ServiceType> serviceTypes = Caffeine.newBuilder()
                                                                         .maximumSize(SERVICE_TYPE_CAPACITY)
                                                                         .expireAfterWrite(DEFINITION_RETENTION)
                                                                         .buildAsync();
    // whether each tenant has rows of its own of a definition, by multiTenancyKey, dropped when the definition changes
    private final AsyncCache<String, MultiTenancyType> multiTenancies = Caffeine.newBuilder()
                                                                                .maximumSize(MULTI_TENANCY_CAPACITY)
                                                                                .expireAfterWrite(DEFINITION_RETENTION)
                                                                                .buildAsync();

    /**
     * Listens for the directory announcing a contract written, and drops what is kept of it, so a function's
     * check changes for this node as soon as the directory holds the change.
     */
    @PostConstruct
    void listenForContractChanges() {
        // TODO: remove this and similar cache eviction logic infavor of more advanced cache eviction done in the kinotic-persistence module
        vertx.eventBus().<String>consumer(ServiceDirectory.CONTRACT_CHANGED_ADDRESS, message -> forget(message.body()));
        vertx.eventBus().<JsonObject>consumer(AuthzModelService.TYPES_CHANGED_ADDRESS, message -> {
            String store = message.body().getString("store");
            message.body().getJsonArray("types").forEach(type -> serviceTypes.synchronous().invalidate(serviceTypeKey(store, (String) type)));
        });
    }

    /**
     * Drops what is kept of an entity definition that changed.
     */
    @KinoticConsumer(delivery = EventDelivery.CONFIRMED)
    public void handleCacheEviction(CacheEvictionEvent event) {
        if (event.getEvictionSourceType() == EvictionSourceType.ENTITY_DEFINITION) {
            multiTenancies.synchronous().invalidate(multiTenancyKey(event.getApplicationKey().organizationId(), event.getEntityDefinitionId()));
        }
    }

    private void forget(String entryId) {
        definitions.synchronous().invalidate(entryId);
    }

    @Override
    public Future<Void> authorize(CRI cri, Participant participant, String contentType, byte[] body) {
        return authorize(cri, participant, reference -> located(contentType, body, reference), () -> tenantsIn(contentType, body));
    }

    @Override
    public Future<Void> authorize(CRI cri, Participant participant, ObjectNode arguments) {
        Validate.notNull(arguments, "arguments cannot be null");
        return authorize(cri, participant, reference -> named(arguments, reference), () -> tenantsIn(jsonMapper.treeAsTokens(arguments)));
    }

    @Override
    public Future<Void> authorize(ScopedParticipant participant, String entityDefinitionId, Statement statement, boolean acrossTenants) {
        Validate.notBlank(entityDefinitionId, "entityDefinitionId cannot be blank");
        Validate.notNull(statement, "statement cannot be null");
        AuthzCheckC3Decorator check = new AuthzCheckC3Decorator().setResourceType(AuthzConstants.ENTITY_DEFINITION_TYPE)
                                                                 .setPermissionResource(AuthzConstants.ENTITY_DEFINITION_TYPE)
                                                                 .setResourceId(STATEMENT_DEFINITION_ID)
                                                                 .setAcrossTenants(acrossTenants);
        FunctionSpec spec = new FunctionSpec(check, STATEMENT_DEFINITION_REFERENCES, null, List.of(), false);
        return withStore(participant, (scoped, store) -> check(new CheckedCall(spec, scoped, store, reference -> entityDefinitionId, Set::of),
                                                                NamedQueryPermissionResolver.permissionOf(statement)));
    }

    // Authorizes the request, reading a parameter the check names and the tenants its objects carry with the given functions
    private Future<Void> authorize(CRI cri, Participant participant, Function<ParameterReference, String> arguments, Supplier<Set<String>> tenants) {
        Validate.notNull(cri, "cri cannot be null");
        return withStore(participant, (scoped, store) -> spec(cri).compose(spec -> {
            Future<Void> ret;
            ApplicationKey application = DomainUtil.applicationOfZone(cri.zone());
            if (application != null && scoped instanceof OrganizationParticipant && DomainUtil.isMachineParticipant(scoped)) {
                ret = authorizeRuntime(scoped, application, spec, cri);
            } else if (spec.check() == null) {
                ret = Future.succeededFuture();
            } else {
                // Kinotic's own services decide themselves what a tenant given to them means
                CheckedCall call = new CheckedCall(spec, scoped, store, arguments, application == null ? Set::of : tenants);
                ret = permissionOf(call).compose(permission -> check(call, permission));
            }
            return ret;
        }));
    }

    // Serves an organization's machine every function of the services of an application it runs, and refuses it every
    // function of any other application's, the unchecked too. A machine runs an application when it may register the
    // application's services, which is what lets it host them
    private Future<Void> authorizeRuntime(ScopedParticipant machine, ApplicationKey application, FunctionSpec spec, CRI cri) {
        Consistency consistency = spec.check() != null && spec.check().isConsistent() ? Consistency.HIGHER_CONSISTENCY : Consistency.MINIMIZE_LATENCY;
        String object = AuthzGraphUtil.authzApplication(application.organizationId(), application.applicationId());
        return accessChecks.check(SYSTEM, new RelationshipTuple(AuthzGraphUtil.authzUser(machine), CAN_REGISTER_SERVICES, object), consistency)
                           .compose(runs -> runs
                                   ? Future.succeededFuture()
                                   : Future.failedFuture(securityExceptions.notAuthorized("Machine {} may not call {}: it is not a microservice of the application {}",
                                                                                          machine.getId(), cri.resourceName(), application.applicationId())));
    }

    // Runs the authorization with the store answering for the caller: an application's own user's is the
    // application's store, every other caller's the system's
    private Future<Void> withStore(Participant participant, BiFunction<ScopedParticipant, String, Future<Void>> authorization) {
        Validate.notNull(participant, "participant cannot be null");
        Future<Void> ret;
        if (participant instanceof ScopedParticipant scoped) {
            String store = participant instanceof ApplicationParticipant application
                    ? AuthzGraphUtil.authzApplicationId(application.getOrganizationId(), application.getApplicationId())
                    : SYSTEM;
            ret = authorization.apply(scoped, store);
        } else {
            ret = Future.failedFuture(securityExceptions.notAuthorized("No store answers for participant of type {} with id {}",
                                                                       participant.getClass().getSimpleName(), participant.getId()));
        }
        return ret;
    }

    private Future<FunctionSpec> spec(CRI cri) {
        ServiceDirectory directory = directoryProvider.getIfAvailable();
        // an entry is keyed as a registration keys it: the zone and the qualified name, never the scope
        String entryId = cri.hasZone() ? cri.zone() + "~" + cri.resourceName() : cri.resourceName();
        Future<FunctionSpec> ret;
        if (directory == null) {
            ret = Future.failedFuture(securityExceptions.notAuthorized("No service directory holds the contract of {}, so its functions are refused",
                                                                       entryId));
        } else if (!cri.hasPath()) {
            ret = Future.failedFuture(securityExceptions.notAuthorized("The request names no function of {}", entryId));
        } else {
            // the directory holds one entry per id, so the requested version does not pick the contract
            String function = cri.path().substring(1);
            ret = KinoticUtil.toFuture(definitions.get(entryId, (k, executor) -> load(directory, entryId).toCompletionStage().toCompletableFuture()))
                             .map(functions -> {
                                 FunctionSpec spec = functions.get(function);
                                 if (spec == null) {
                                     throw securityExceptions.notAuthorized("No contract covers {} of {}; a function is served with a check,"
                                                                                    + " or marked unchecked", function, entryId);
                                 }
                                 return spec;
                             });
        }
        return ret;
    }

    // The specs of a service's functions by name, the checked and the marked unchecked: a function the contract
    // leaves out or marks neither way is absent, as every function of a service the directory has no definition for
    private Future<Map<String, FunctionSpec>> load(ServiceDirectory directory, String entryId) {
        return directory.findEntry(entryId).map(entry -> {
            Map<String, FunctionSpec> ret = new HashMap<>();
            if (entry == null || entry.getServiceDefinition() == null) {
                log.warn("No definition covers {}; its functions are refused until one is registered", entryId);
            } else {
                for (FunctionDefinition function : entry.getServiceDefinition().getFunctions()) {
                    AuthzCheckC3Decorator check = function.findDecorator(AuthzCheckC3Decorator.class);
                    // a definition registered over the wire may carry a null parameter list for a function without parameters
                    List<String> parameters = function.getParameters() == null
                            ? List.of()
                            : function.getParameters().stream().map(ParameterDefinition::getName).toList();
                    if (check == null) {
                        log.warn("The contract of {} neither checks {} nor marks it unchecked; it is refused", entryId, function.getName());
                    } else {
                        ret.put(function.getName(), check.isUnchecked()
                                ? FunctionSpec.UNCHECKED
                                : specOf(function, check, parameters, entryId + "/" + function.getName()));
                    }
                }
            }
            return Map.copyOf(ret);
        });
    }

    private FunctionSpec specOf(FunctionDefinition definition, AuthzCheckC3Decorator check, List<String> parameters, String function) {
        RequestPermissionResolver resolver = null;
        List<ParameterReference> resolverArguments = List.of();
        if (check.getPermissionResolver() != null) {
            resolver = permissionResolvers.orderedStream()
                                          .filter(candidate -> candidate.name().equals(check.getPermissionResolver()))
                                          .findFirst()
                                          .orElse(null);
            if (resolver == null) {
                log.warn("The contract of {} names the permission resolver {}, which this node does not have; it is refused",
                         function, check.getPermissionResolver());
            } else {
                resolverArguments = argumentsOf(resolver, parameters, function);
            }
        }
        return new FunctionSpec(check, referencesOf(check, parameters, function), resolver, resolverArguments, AuthzUtil.takesTenant(definition));
    }

    // Where each parameter the resolver reads is read from, resolved once per contract rather than per request
    private static List<ParameterReference> argumentsOf(RequestPermissionResolver resolver, List<String> parameters, String function) {
        List<ParameterReference> ret = new ArrayList<>();
        for (String parameter : resolver.parameters()) {
            int position = parameters.indexOf(parameter);
            // the derivation refuses a contract whose resolver reads a parameter the function lacks, so a stored
            // one that does is corrupt
            if (position < 0) {
                throw new IllegalStateException("The permission resolver " + resolver.name() + " of " + function + " reads the parameter "
                                                        + parameter + ", which the function does not carry");
            }
            ret.add(new ParameterReference(parameter, parameter, position, List.of()));
        }
        return ret;
    }

    // Where each parameter reference of the check's id is read from, resolved once per contract rather than per
    // request; a reference to the caller's scope names no parameter
    private static List<ParameterReference> referencesOf(AuthzCheckC3Decorator check, List<String> parameters, String function) {
        List<ParameterReference> ret = new ArrayList<>();
        for (String reference : AuthzUtil.templateReferences(check.getResourceId())) {
            String parameter = AuthzUtil.referencedParameter(reference);
            if (parameter != null) {
                int position = parameters.indexOf(parameter);
                // the derivation refuses a contract referencing a parameter the function lacks, so a stored one
                // that does is corrupt, and its service is refused rather than served with a check that cannot be made
                if (position < 0) {
                    throw new IllegalStateException("The contract of " + function + " references the parameter " + parameter
                                                            + ", which the function does not carry");
                }
                List<String> path = reference.length() > parameter.length()
                        ? Arrays.asList(reference.substring(parameter.length() + 1).split("\\."))
                        : List.of();
                ret.add(new ParameterReference(reference, parameter, position, path));
            }
        }
        return ret;
    }

    // The permission the request needs: the one its check names, else the one its resolver decides from the
    // request, which must be one the contract records the resolver may require
    private Future<AuthzPermissionChoice> permissionOf(CheckedCall call) {
        FunctionSpec spec = call.spec();
        AuthzCheckC3Decorator check = spec.check();
        String name = check.getPermissionResolver();
        Future<AuthzPermissionChoice> ret;
        if (name == null) {
            ret = Future.succeededFuture(new AuthzPermissionChoice(check.getPermission(), null));
        } else if (spec.resolver() == null) {
            ret = Future.failedFuture(securityExceptions.notAuthorized("The check names the permission resolver {}, which this node does not have",
                                                                       name));
        } else {
            try {
                List<String> values = new ArrayList<>();
                for (ParameterReference argument : spec.resolverArguments()) {
                    String value = call.arguments().apply(argument);
                    if (value == null || value.isEmpty()) {
                        throw securityExceptions.notAuthorized("The request names no {}, which its permission resolver needs",
                                                               argument.parameter());
                    }
                    values.add(value);
                }
                // a lookup that fails is refused as one the caller holds no permission for, so the refusal tells
                // nothing about what exists
                ret = spec.resolver()
                          .resolve(call.participant(), values)
                          .recover(e -> Future.failedFuture(e instanceof AuthorizationException
                                  ? e
                                  : securityExceptions.notAuthorized("The permission resolver {} decided nothing: {}", name, e.getMessage())))
                          .compose(choice -> isPossible(check, choice)
                                  ? Future.succeededFuture(choice)
                                  : Future.failedFuture(securityExceptions.notAuthorized("The permission resolver {} decided {}, which is not one it may require",
                                                                                         name, choice == null ? null : choice.getPermission())));
            } catch (AuthorizationException e) {
                ret = Future.failedFuture(e);
            }
        }
        return ret;
    }

    private static boolean isPossible(AuthzCheckC3Decorator check, AuthzPermissionChoice choice) {
        return choice != null && check.getPossiblePermissions().stream().anyMatch(possible -> possible.getPermission().equals(choice.getPermission()));
    }

    private Future<Void> check(CheckedCall call, AuthzPermissionChoice permission) {
        AuthzCheckC3Decorator check = call.spec().check();
        Future<Void> ret;
        try {
            requireWithinTenant(call.participant(), check, permission.getPermission());
            requireWithinCeiling(call.participant(), check.getPermissionResource(), permission.getPermission());
            if (AuthzStoreService.places(call.store(), check.getPermissionResource())) {
                ret = checkPlaced(call, permission);
            } else {
                ret = serviceType(call.participant().getScope(), call.store(), check.getPermissionResource())
                        .compose(type -> checkServiceType(call, permission, type));
            }
        } catch (AuthorizationException e) {
            ret = Future.failedFuture(e);
        }
        return ret;
    }

    // Checks a permission of a type the store has resources of, on the resource the request names
    private Future<Void> checkPlaced(CheckedCall call, AuthzPermissionChoice permission) {
        AuthzCheckC3Decorator check = call.spec().check();
        ParticipantScope scope = call.participant().getScope();
        if (AuthzConstants.ENTITY_DEFINITION_TYPE.equals(check.getPermissionResource())) {
            requireOwnTenant(call);
        }
        Resource checked = scopeLevelOf(new Resource(check.getResourceType(), check.getResourceId()), scope);
        String resourceId = resourceIdOf(checked, call);
        // A caller in no tenant is checked on the definition itself: an application's machine, and an organization's
        // member or runtime, which a function acting on every tenant's rows admits alone
        Future<Boolean> withinTenant = AuthzConstants.ENTITY_DEFINITION_TYPE.equals(checked.type()) && scope.tenantId() != null
                ? tenantsHaveTheirOwn(scope.organizationId(), resourceId)
                : Future.succeededFuture(false);
        return withinTenant.compose(within -> {
            // An application's user is checked on the definition within its tenant, an object no store holds tuples
            // for: its two edges come with the check, the tenant's from the caller's scope and the definition's from
            // the request, and the model reaches it through a grant on the tenant only for a definition placed in the
            // application
            String object = within
                    ? AuthzNameUtil.object(AuthzConstants.TENANT_DEFINITION_TYPE, AuthzNameUtil.tenantDefinitionId(resourceId, scope.tenantId()))
                    : AuthzNameUtil.object(checked.type(), resourceId);
            List<RelationshipTuple> edges = within ? AuthzGraphUtil.tenantDefinitionEdges(resourceId, scope.tenantId()) : List.of();
            RelationshipTuple relationship = relationshipOf(call, permission, object);
            return requireHeld(accessChecks.check(call.store(), relationship, consistencyOf(check), edges), relationship, permission);
        });
    }

    // Whether each tenant has rows of its own of a definition, rather than the application having them all. A
    // definition the organization lacks has no rows, and is checked within the tenant until it is created
    private Future<Boolean> tenantsHaveTheirOwn(String organizationId, String definitionId) {
        return KinoticUtil.toFuture(multiTenancies.get(multiTenancyKey(organizationId, definitionId),
                                                       (key, executor) -> entityDefinitions.findById(definitionId, organizationId)
                                                                                           .map(definition -> definition == null ? null : definition.getMultiTenancyType())
                                                                                           .toCompletionStage()
                                                                                           .toCompletableFuture()))
                          .map(multiTenancy -> multiTenancy != MultiTenancyType.NONE);
    }

    private static String multiTenancyKey(String organizationId, String definitionId) {
        return organizationId + "|" + definitionId;
    }

    // Checks a permission of a type of the application's own services, on the caller's tenant for a type inside the
    // tenant and on the application for any other: each carries every type of the application, and the caller holds the
    // type's permissions there through its grants. An application's store has no relation for such a permission: a role
    // holds it by its name, which the check asks for
    private Future<Void> checkServiceType(CheckedCall call, AuthzPermissionChoice permission, ServiceType type) {
        if (type.ofTenant()) {
            requireOwnTenant(call);
        }
        Resource checked = scopeLevelOf(type.ofTenant() ? CALLERS_TENANT : CALLERS_APPLICATION, call.participant().getScope());
        RelationshipTuple relationship = relationshipOf(call, permission, AuthzNameUtil.object(checked.type(), resourceIdOf(checked, call)));
        Set<String> roles = type.rolesHolding().getOrDefault(relationship.relation(), Set.of());
        return requireHeld(accessChecks.checkServicePermission(call.store(), relationship.user(), relationship.relation(), relationship.object(),
                                                               roles, consistencyOf(call.spec().check())),
                           relationship, permission);
    }

    // A service working in the caller's tenant may keep what an object says its tenant is, so an object of another
    // tenant is refused; one left empty is the service's to fill
    private void requireOwnTenant(CheckedCall call) {
        // the directory refuses a function that takes a tenant, but may hold a contract stored before it did, or before
        // its type moved into the tenant
        if (call.spec().takesTenant()) {
            throw securityExceptions.notAuthorized("The function takes a tenant, but {} is checked in the caller's own",
                                                   call.spec().check().getPermissionResource());
        }
        String own = call.participant().getScope().tenantId();
        for (String tenant : call.tenants().get()) {
            if (!tenant.equals(own)) {
                throw securityExceptions.notAuthorized("The request carries the tenantId {}, but {} is checked in the caller's own tenant, {}",
                                                       tenant, call.spec().check().getPermissionResource(), own);
            }
        }
    }

    private static RelationshipTuple relationshipOf(CheckedCall call, AuthzPermissionChoice permission, String object) {
        return new RelationshipTuple(AuthzGraphUtil.authzUser(call.participant()),
                                     AuthzUtil.permissionName(call.spec().check().getPermissionResource(), permission.getPermission()),
                                     object);
    }

    private static Consistency consistencyOf(AuthzCheckC3Decorator check) {
        return check.isConsistent() ? Consistency.HIGHER_CONSISTENCY : Consistency.MINIMIZE_LATENCY;
    }

    private Future<Void> requireHeld(Future<Boolean> held, RelationshipTuple relationship, AuthzPermissionChoice permission) {
        return held.compose(allowed -> allowed
                ? Future.succeededFuture()
                : Future.failedFuture(refusal(relationship, permission.getReason())));
    }

    // The id the engine knows the checked resource by, read from the request where the check names a parameter
    private String resourceIdOf(Resource checked, CheckedCall call) {
        String ret = authzIdOf(checked.type(), resolve(checked.id(), call), call.participant().getScope());
        if (!AuthzNameUtil.isObjectId(ret)) {
            throw securityExceptions.notAuthorized("The request names the {} '{}', which names no resource", checked.type(), ret);
        }
        return ret;
    }

    // A type of the application's own services, as the contracts of the services deciding it say
    private Future<ServiceType> serviceType(ParticipantScope scope, String store, String type) {
        return KinoticUtil.toFuture(serviceTypes.get(serviceTypeKey(store, type),
                                                     (k, executor) -> models.findApplicationModelOf(scope.organizationId(), scope.applicationId(),
                                                                                                    List.of(type), List.of())
                                                                            .map(model -> new ServiceType(model.rolesHoldingEach(type),
                                                                                                          model.isInside(type, AuthzConstants.TENANT_TYPE)))
                                                                            .toCompletionStage()
                                                                            .toCompletableFuture()));
    }

    private static String serviceTypeKey(String store, String type) {
        return store + "|" + type;
    }

    // A function acting on the rows of the tenants a call names serves an organization's members and the runtimes
    // of its applications; a participant of an application is refused it whatever it is granted, so no grant lets
    // an application's user out of its tenant
    private void requireWithinTenant(Participant participant, AuthzCheckC3Decorator check, String permission) {
        if (check.isAcrossTenants() && participant instanceof ApplicationParticipant) {
            throw securityExceptions.notAuthorized("{} of {} is asked across tenants, which no participant of an application may",
                                                   permission, check.getPermissionResource());
        }
    }

    // A delegate exercises its owner's permissions within its type's ceiling, so a client the owner authorized reaches
    // only what that type of client needs; a delegate naming no type of a known ceiling is refused everything
    private void requireWithinCeiling(Participant participant, String type, String permission) {
        if (!AuthzGraphUtil.withinDelegateCeiling(participant, type, permission)) {
            throw securityExceptions.notAuthorized("{} of {} is beyond what a {} delegate may exercise", permission, type,
                                                   participant.getMetadata().get(DomainUtil.DELEGATE_TYPE_METADATA_KEY));
        }
    }

    // A refusal names the permission, and why the request needs it when a resolver decided it
    private AuthorizationException refusal(RelationshipTuple relationship, String reason) {
        return reason == null
                ? securityExceptions.notAuthorized("{} on {} for {}", relationship.relation(), relationship.object(), relationship.user())
                : securityExceptions.notAuthorized("{} on {} for {}: {}", relationship.relation(), relationship.object(), relationship.user(), reason);
    }

    /**
     * The object a check on the caller's scope is made on: the level the check names, or, for a caller whose
     * scope stops above it, the caller's own level, as an organization member asked for an application's
     * projects is checked on the organization, and a system user asked for either on the system.
     * Every ancestor carries the permissions of the levels below it, so the check keeps its meaning there. A
     * check on anything but a scope level is kept as declared.
     */
    private Resource scopeLevelOf(Resource declared, ParticipantScope scope) {
        Resource ret = declared;
        int level = SCOPE_LEVELS.indexOf(ret);
        if (level >= 0) {
            while (level < SCOPE_LEVELS.size()
                    && scopeValue(AuthzUtil.templateReferences(SCOPE_LEVELS.get(level).id()).getFirst(), scope) == null) {
                level++;
            }
            ret = level < SCOPE_LEVELS.size() ? SCOPE_LEVELS.get(level) : SYSTEM_LEVEL;
        }
        return ret;
    }

    // An application or a project is named within the caller's organization, so a caller outside every
    // organization names none
    private String authzIdOf(String type, String id, ParticipantScope scope) {
        try {
            return AuthzGraphUtil.authzId(type, scope.organizationId(), id);
        } catch (IllegalArgumentException e) {
            throw securityExceptions.notAuthorized("The check names {} {}, which only a caller in an organization addresses",
                                                   type, id);
        }
    }

    private String resolve(String template, CheckedCall call) {
        String ret = template;
        for (String reference : AuthzUtil.templateReferences(template)) {
            ParameterReference parameter = call.spec().reference(reference);
            String value = parameter == null
                    ? scopeValue(reference, call.participant().getScope())
                    : call.arguments().apply(parameter);
            if (value == null || value.isEmpty()) {
                throw securityExceptions.notAuthorized("The request names no {}, which its check needs", reference);
            }
            ret = ret.replace("{" + reference + "}", value);
        }
        return ret;
    }

    private String scopeValue(String reference, ParticipantScope scope) {
        return switch (reference) {
            case AuthzConstants.ORGANIZATION_ID_REFERENCE -> scope.organizationId();
            case AuthzConstants.APPLICATION_ID_REFERENCE -> scope.applicationId();
            case AuthzConstants.TENANT_ID_REFERENCE -> scope.tenantId();
            default -> throw securityExceptions.notAuthorized("The check names the unknown scope value {}", reference);
        };
    }

    /**
     * The scalar at a parameter, or at a property path inside it, read from a positional body with a parse that
     * stops once it has read the parameter: the element at the parameter's position, and the objects the path
     * descends into.
     *
     * @throws AuthorizationException when the body is not a positional JSON body, or an object the path descends
     *                                into names a property twice
     */
    private String located(String contentType, byte[] body, ParameterReference reference) {
        if (body == null || body.length == 0) {
            throw securityExceptions.notAuthorized("The request carries no body, in which its check names {}", reference.parameter());
        }
        if (!EventConstants.CONTENT_TYPE_JSON.equals(contentType)) {
            throw securityExceptions.notAuthorized("The request's body is {}, in which no id can be located", contentType);
        }
        String ret;
        // a service binds the last of a property named twice, which need not be the one read here, so the parser
        // refuses a repeated name and each object the path descends into is read to its end
        try (JsonParser parser = jsonMapper.reader().with(StreamReadFeature.STRICT_DUPLICATE_DETECTION).createParser(body)) {
            boolean found = parser.nextToken() == JsonToken.START_ARRAY && element(parser, reference.position());
            List<String> path = reference.path();
            for (int i = 0; found && i < path.size(); i++) {
                found = parser.currentToken() == JsonToken.START_OBJECT && field(parser, path.get(i));
            }
            ret = found && parser.currentToken() != null && parser.currentToken().isScalarValue()
                    ? parser.getValueAsString()
                    : null;
            if (ret != null) {
                finish(parser, path.size());
            }
        } catch (JacksonException e) {
            // a malformed body and one past the parser's limits on length and nesting are refused alike
            throw securityExceptions.notAuthorized("The request's body cannot be read for its check: {}", e.getOriginalMessage());
        }
        return ret;
    }

    private Set<String> tenantsIn(String contentType, byte[] body) {
        Set<String> ret = Set.of();
        if (body != null && body.length > 0) {
            if (!EventConstants.CONTENT_TYPE_JSON.equals(contentType)) {
                throw securityExceptions.notAuthorized("The request's body is {}, in which no tenant can be located", contentType);
            }
            try {
                ret = tenantsIn(jsonMapper.createParser(body));
            } catch (JacksonException e) {
                throw securityExceptions.notAuthorized("The request's body cannot be read for its check: {}", e.getOriginalMessage());
            }
        }
        return ret;
    }

    // The value of every property named tenantId, at any depth, whatever type the contract gives the object holding
    // it. A property named twice is read each time, since the service binds one of them
    private Set<String> tenantsIn(JsonParser arguments) {
        Set<String> ret = new HashSet<>();
        try (JsonParser parser = arguments) {
            for (JsonToken token = parser.nextToken(); token != null; token = parser.nextToken()) {
                if (token == JsonToken.PROPERTY_NAME && AuthzUtil.TENANT_ID.equals(parser.currentName())) {
                    token = parser.nextToken();
                    if (!token.isScalarValue()) {
                        throw securityExceptions.notAuthorized("The request carries a tenantId that is no single id");
                    }
                    if (token != JsonToken.VALUE_NULL && !parser.getValueAsString().isEmpty()) {
                        ret.add(parser.getValueAsString());
                    }
                }
            }
        }
        return ret;
    }

    // Reads past the end of the given number of objects the parser is inside, the innermost first
    private static void finish(JsonParser parser, int objects) {
        int open = objects;
        JsonToken token = parser.currentToken();
        while (open > 0 && token != null) {
            token = parser.nextToken();
            if (token == JsonToken.END_OBJECT) {
                open--;
            } else if (token == JsonToken.START_OBJECT || token == JsonToken.START_ARRAY) {
                parser.skipChildren();
            }
        }
    }

    // The scalar at a parameter, or at a property path inside it, of a tool call's arguments
    private static String named(ObjectNode arguments, ParameterReference reference) {
        JsonNode node = arguments.get(reference.parameter());
        for (int i = 0; node != null && i < reference.path().size(); i++) {
            node = node.isObject() ? node.get(reference.path().get(i)) : null;
        }
        return node != null && node.isValueNode() && !node.isNull() ? node.asString() : null;
    }

    // Leaves the parser on the value of the named field of the object it has just entered, false when there is none
    private static boolean field(JsonParser parser, String name) {
        boolean ret = false;
        while (!ret && parser.nextToken() == JsonToken.PROPERTY_NAME) {
            if (name.equals(parser.currentName())) {
                parser.nextToken();
                ret = true;
            } else {
                parser.nextToken();
                parser.skipChildren();
            }
        }
        return ret;
    }

    // Leaves the parser on the element at the position of the array it has just entered, false when it is shorter
    private static boolean element(JsonParser parser, int position) {
        boolean ret = true;
        for (int i = 0; ret && i <= position; i++) {
            JsonToken token = parser.nextToken();
            if (token == null || token == JsonToken.END_ARRAY) {
                ret = false;
            } else if (i < position) {
                parser.skipChildren();
            }
        }
        return ret;
    }
}
