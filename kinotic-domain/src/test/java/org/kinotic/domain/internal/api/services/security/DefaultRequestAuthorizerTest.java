package org.kinotic.domain.internal.api.services.security;

import io.vertx.core.Future;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.AfterEach;
import io.vertx.core.Vertx;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kinotic.authz.api.model.AuthzModel;
import org.kinotic.authz.api.model.Consistency;
import org.kinotic.authz.api.model.RelationshipTuple;
import org.kinotic.authz.api.services.AccessCheckService;
import org.kinotic.core.api.config.KinoticProperties;
import org.kinotic.core.api.directory.ServiceDirectory;
import org.kinotic.core.api.directory.ServiceDirectoryEntry;
import org.kinotic.core.api.event.CRI;
import org.kinotic.core.api.event.EventConstants;
import org.kinotic.core.api.exceptions.AuthorizationException;
import org.kinotic.core.api.security.Participant;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.core.api.security.SecurityExceptionFactory;
import org.kinotic.domain.api.model.security.DelegateType;
import org.kinotic.domain.api.model.security.participant.DefaultApplicationParticipant;
import org.kinotic.domain.api.model.security.participant.DefaultOrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.DefaultSystemParticipant;
import org.kinotic.domain.api.model.security.participant.ScopedParticipant;
import org.kinotic.domain.api.cache.CacheEvictionEvent;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.model.persistence.EntityDefinition;
import org.kinotic.domain.api.model.persistence.idl.decorators.MultiTenancyType;
import org.kinotic.domain.api.repositories.EntityDefinitionRepository;
import org.kinotic.domain.api.services.security.AuthzModelService;
import org.kinotic.domain.api.services.security.RequestPermissionResolver;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.idl.api.schema.FunctionDefinition;
import org.kinotic.idl.api.schema.ServiceDefinition;
import org.kinotic.idl.api.schema.StringC3Type;
import org.kinotic.idl.api.schema.decorators.AuthzCheckC3Decorator;
import org.kinotic.idl.api.schema.decorators.AuthzPermissionChoice;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.kinotic.authz.api.services.AuthzStoreService.SYSTEM;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

/**
 * Pins how a request is resolved against its function's contract: the object read from a client's positional
 * body, at the parameter's position and down a property path with a parse that stops there, or from a tool
 * call's arguments by the parameter's name; the caller's scope for a
 * scope reference, at the caller's own level when the check names one below it, and on the system for a
 * system participant, and on its own application's store for an application participant, on its tenant, or on
 * the application when it has none; a definition's rows checked on the definition a request names, within the
 * caller's tenant with the object's two edges supplied, on the definition itself for a user without a tenant, and
 * in the system's store for an organization member; a permission of an application's own service asked by its
 * name on the caller's tenant, or on the application for a caller in no tenant; every function of an application's
 * service, the unchecked too, served to a machine of the organization that runs the application and refused to one
 * that does not, asked past the engine's caches for a function that wants a consistent answer; an application or a project named within the caller's
 * organization, which a system participant cannot name; a
 * delegate checked as its owner, within its type's ceiling and refused beyond it or with no known type; a function its contract marks unchecked passing without the engine; and the
 * refusals: a denied check, a request naming no object, a body no id can be read from or whose object the check
 * reads names a property twice, and the requests no
 * contract covers, of a service the directory holds no definition for, a function the definition leaves out or
 * marks neither way, and a node running no directory; and a check whose permission a resolver decides, made for
 * the permission the resolver decides and refused, with the reason, when the caller lacks it, when the resolver
 * decides a permission the contract does not record or decides nothing, and on a node without the resolver. The authorizer runs in debug mode, so each refusal names
 * its reason.
 */
class DefaultRequestAuthorizerTest {

    private static final String SERVICE = "management-api~org.kinotic.management.api.services.ProjectService";
    private static final String ENTITIES = "app-api~org.kinotic.persistence.api.services.JsonEntitiesRepository";
    private static final String REPORTS = "app.acme.crm~org.acme.crm.ReportService";
    private static final RelationshipTuple RUNS_CRM = new RelationshipTuple("user:runtime", "application_can_register_services", "application:acme.crm");
    private static final String STATEMENT_RESOLVER = "statement";
    private static final AuthzPermissionChoice READ = new AuthzPermissionChoice("can_read", "the query reads rows");
    private static final AuthzPermissionChoice DELETE = new AuthzPermissionChoice("can_delete", "the query is a DELETE");

    private final SecurityExceptionFactory securityExceptions = new SecurityExceptionFactory(new KinoticProperties().setDebug(true));
    private ServiceDirectory directory;
    private AccessCheckService accessChecks;
    private AuthzModelService models;
    private EntityDefinitionRepository entityDefinitions;
    private DefaultRequestAuthorizer authorizer;
    private ServiceDirectoryEntry entry;
    private Vertx vertx;
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        directory = mock(ServiceDirectory.class);
        ObjectProvider<ServiceDirectory> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(directory);
        accessChecks = mock(AccessCheckService.class);
        when(accessChecks.check(eq(SYSTEM), any(), any(), any())).thenReturn(Future.succeededFuture(true));
        when(accessChecks.check(eq("acme.crm"), any(), any(), any())).thenReturn(Future.succeededFuture(true));
        vertx = Vertx.vertx();
        ObjectProvider<RequestPermissionResolver> resolvers = mock(ObjectProvider.class);
        when(resolvers.orderedStream()).thenAnswer(invocation -> Stream.of(new StatementResolver()));
        models = mock(AuthzModelService.class);
        // the report type of acme.crm, whose editor holds generating
        when(models.findApplicationModelOf("acme", "crm", List.of("report"), List.of()))
                .thenReturn(Future.succeededFuture(reportsModel("report.editor")));
        entityDefinitions = mock(EntityDefinitionRepository.class);
        when(entityDefinitions.findById(any(), any())).thenReturn(Future.succeededFuture(new EntityDefinition().setMultiTenancyType(MultiTenancyType.SHARED)));
        authorizer = new DefaultRequestAuthorizer(provider, resolvers, accessChecks, models, entityDefinitions, jsonMapper, vertx, securityExceptions);
        authorizer.listenForContractChanges();

        ServiceDefinition service = new ServiceDefinition().setNamespace("org.kinotic.management.api.services").setName("ProjectService");
        service.addFunction(function("save", check("project", "{entity.id}", "project", "can_edit", false), "entity"));
        // the Participant parameter of deploy is not in the contract, so projectId is the body's first element
        service.addFunction(function("deploy", check("project", "{projectId}", "project", "can_deploy", true), "projectId"));
        service.addFunction(function("findMembers", check("organization", "{@organizationId}", "organization", "can_read_members", false)));
        service.addFunction(function("count", check("application", "{@applicationId}", "project", "can_read", false)));
        service.addFunction(function("listAccessible", unchecked(), "type", "permission"));
        // a function the contract marks neither way
        service.addFunction(function("describe", null, "projectId"));
        entry = new ServiceDirectoryEntry().setId(SERVICE).setServiceDefinition(service);
        when(directory.findEntry(SERVICE)).thenReturn(Future.succeededFuture(entry));

        // the rows of an entity definition, checked on the definition each request names
        ServiceDefinition entities = new ServiceDefinition().setNamespace("org.kinotic.persistence.api.services").setName("JsonEntitiesRepository");
        entities.addFunction(function("findById", check("entity_definition", "{entityDefinitionId}", "entity_definition", "can_read", false), "entityDefinitionId", "id"));
        entities.addFunction(function("save", check("entity_definition", "{entityDefinitionId}", "entity_definition", "can_edit", false), "entityDefinitionId", "entity"));
        entities.addFunction(function("namedQuery", resolved(STATEMENT_RESOLVER), "entityDefinitionId", "queryName", "queryParameters"));
        entities.addFunction(function("namedQueryElsewhere", resolved("elsewhere"), "entityDefinitionId", "queryName", "queryParameters"));
        // the rows of every tenant, checked on the definition itself whatever the caller's tenant
        entities.addFunction(function("count", check("entity_definition", "{entityDefinitionId}", "entity_definition", "can_read", false).setAcrossTenants(true),
                                      "entityDefinitionId", "tenantSelection"));
        when(directory.findEntry(ENTITIES)).thenReturn(Future.succeededFuture(new ServiceDirectoryEntry().setId(ENTITIES).setServiceDefinition(entities)));

        // a service of the application crm, declaring a type of its own
        ServiceDefinition reports = new ServiceDefinition().setNamespace("org.acme.crm").setName("ReportService");
        reports.addFunction(function("generate", check("report", "{reportId}", "report", "can_generate", false), "reportId"));
        reports.addFunction(function("purge", check("report", "{reportId}", "report", "can_generate", true), "reportId"));
        reports.addFunction(function("ping", unchecked()));
        when(directory.findEntry(REPORTS)).thenReturn(Future.succeededFuture(new ServiceDirectoryEntry().setId(REPORTS).setServiceDefinition(reports)));
    }

    @AfterEach
    void tearDown() throws Exception {
        vertx.close().toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
    }

    @Test
    void aContractAnnouncedWrittenIsReadAgain() throws Exception {
        authorize("save", sally(), EventConstants.CONTENT_TYPE_JSON, "[{\"id\":\"proj-a\"}]");
        verify(directory, times(1)).findEntry(SERVICE);
        verify(accessChecks, times(1)).check(any(), any(), any(), any());

        // the contract written again serves save unchecked
        ServiceDefinition changed = new ServiceDefinition().setNamespace("org.kinotic.management.api.services").setName("ProjectService");
        changed.addFunction(function("save", unchecked(), "entity"));
        when(directory.findEntry(SERVICE)).thenReturn(Future.succeededFuture(new ServiceDirectoryEntry().setId(SERVICE).setServiceDefinition(changed)));
        vertx.eventBus().publish(ServiceDirectory.CONTRACT_CHANGED_ADDRESS, SERVICE);

        // the announcement lands on the event loop; from then on a request reads the contract again and asks nothing
        assertTrue(awaitUntil(() -> {
            int checks = mockingDetails(accessChecks).getInvocations().size();
            authorize("save", sally(), EventConstants.CONTENT_TYPE_JSON, "[{\"id\":\"proj-a\"}]");
            return mockingDetails(accessChecks).getInvocations().size() == checks
                    && mockingDetails(directory).getInvocations().size() == 2;
        }), "the contract announced written was never read again");
    }

    @Test
    void aPositionalBodyNamesTheObjectAtTheParametersPosition() throws Exception {
        authorize("save", sally(), EventConstants.CONTENT_TYPE_JSON, "[{\"name\":\"A\",\"id\":\"proj-a\"}]");

        RelationshipTuple checked = checked(Consistency.MINIMIZE_LATENCY);
        assertEquals(new RelationshipTuple("user:sally", "project_can_edit", "project:acme.proj-a"), checked);
    }

    @Test
    void aPositionalBodyIsReadNoFurtherThanTheObjectTheCheckNames() throws Exception {
        // what follows the project's id is never parsed, so it is not refused for what it holds
        authorize("deploy", sally(), EventConstants.CONTENT_TYPE_JSON, "[\"proj-a\",{\"tag\":1,\"tag\":2}, not json");

        assertEquals("project:acme.proj-a", checked(Consistency.HIGHER_CONSISTENCY).object());
    }

    @Test
    void aToolCallNamesTheObjectByTheParametersName() throws Exception {
        ObjectNode arguments = (ObjectNode) jsonMapper.readTree("{\"other\":{\"id\":\"not-this\"},\"entity\":{\"tags\":[1,{\"id\":\"nor-this\"}],\"id\":\"proj-a\"}}");
        authorizer.authorize(cri("save"), sally(), arguments).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        assertEquals("project:acme.proj-a", checked(Consistency.MINIMIZE_LATENCY).object());
    }

    @Test
    void aConsistentCheckAsksTheEngineForAConsistentAnswer() throws Exception {
        authorize("deploy", sally(), EventConstants.CONTENT_TYPE_JSON, "[\"proj-a\"]");

        assertEquals(new RelationshipTuple("user:sally", "project_can_deploy", "project:acme.proj-a"), checked(Consistency.HIGHER_CONSISTENCY));
    }

    @Test
    void aScopeReferenceReadsTheCallersScope() throws Exception {
        authorize("findMembers", sally(), EventConstants.CONTENT_TYPE_JSON, "[]");

        assertEquals(new RelationshipTuple("user:sally", "organization_can_read_members", "organization:acme"), checked(Consistency.MINIMIZE_LATENCY));
    }

    @Test
    void aCheckOnAScopeLevelAboveTheCallersIsMadeOnTheCallersOwn() throws Exception {
        // an organization member has no application in its scope, so the application's projects are its organization's
        authorize("count", sally(), EventConstants.CONTENT_TYPE_JSON, "[]");

        assertEquals(new RelationshipTuple("user:sally", "project_can_read", "organization:acme"), checked(Consistency.MINIMIZE_LATENCY));
    }

    @Test
    void aDelegateIsCheckedAsItsOwner() throws Exception {
        authorize("save", delegate(DelegateType.CLI.name()), EventConstants.CONTENT_TYPE_JSON, "[{\"id\":\"proj-a\"}]");

        assertEquals("user:sally", checked(Consistency.MINIMIZE_LATENCY).user());
    }

    @Test
    void aDelegateIsRefusedWhatItsTypeMayNotExerciseWithoutTheEngine() {
        AuthorizationException refused = refused("deploy", delegate(DelegateType.CLI.name()), EventConstants.CONTENT_TYPE_JSON, "[\"proj-a\"]");

        assertTrue(refused.getMessage().contains("can_deploy"), refused.getMessage());
        verify(accessChecks, never()).check(any(), any(), any(), any());
    }

    @Test
    void aDelegateOfNoKnownTypeIsRefused() {
        refused("save", delegate("SCRIPT"), EventConstants.CONTENT_TYPE_JSON, "[{\"id\":\"proj-a\"}]");

        verify(accessChecks, never()).check(any(), any(), any(), any());
    }

    @Test
    void aDeniedCheckRefusesTheRequest() {
        when(accessChecks.check(eq(SYSTEM), any(), any(), any())).thenReturn(Future.succeededFuture(false));

        AuthorizationException refused = refused("save", sally(), EventConstants.CONTENT_TYPE_JSON, "[{\"id\":\"proj-b\"}]");

        assertTrue(refused.getMessage().contains("project_can_edit"), refused.getMessage());
        assertTrue(refused.getMessage().contains("project:acme.proj-b"), refused.getMessage());
    }

    @Test
    void aRequestNamingNoObjectIsRefusedWithoutTheEngine() {
        AuthorizationException refused = refused("save", sally(), EventConstants.CONTENT_TYPE_JSON, "[{\"name\":\"A\"}]");

        assertTrue(refused.getMessage().contains("entity.id"), refused.getMessage());
        verify(accessChecks, never()).check(any(), any(), any(), any());
    }

    @Test
    void aBodyNoIdCanBeReadFromIsRefused() {
        assertTrue(refused("save", sally(), "application/octet-stream", "[{\"id\":\"proj-a\"}]").getMessage().contains("octet-stream"));
        assertTrue(refused("save", sally(), EventConstants.CONTENT_TYPE_JSON, "").getMessage().contains("no body"));
        // a client's arguments are positional; only a tool call names them
        assertTrue(refused("save", sally(), EventConstants.CONTENT_TYPE_NAMED_JSON, "{\"entity\":{\"id\":\"proj-a\"}}")
                           .getMessage().contains(EventConstants.CONTENT_TYPE_NAMED_JSON));
        // nesting past the parser's limit, before the id the check reads
        String deep = "[".repeat(5_000) + "]".repeat(5_000);
        assertTrue(refused("save", sally(), EventConstants.CONTENT_TYPE_JSON, "[{\"tags\":" + deep + ",\"id\":\"proj-a\"}]")
                           .getMessage().contains("cannot be read"));
        verify(accessChecks, never()).check(any(), any(), any(), any());
    }

    @Test
    void aRepeatedNameInTheObjectTheCheckReadsIsRefusedWithoutTheEngine() {
        // a service binds the last of a repeated name, so the first is never the object checked
        assertTrue(refused("save", sally(), EventConstants.CONTENT_TYPE_JSON,
                           "[{\"id\":\"proj-a\",\"name\":\"A\",\"id\":\"proj-b\"}]").getMessage().contains("id"));
        verify(accessChecks, never()).check(any(), any(), any(), any());
    }

    @Test
    void anUncheckedFunctionPassesWithoutTheEngine() throws Exception {
        authorize("listAccessible", sally(), EventConstants.CONTENT_TYPE_JSON, "[\"project\",\"can_read\"]");

        verify(accessChecks, never()).check(any(), any(), any(), any());
    }

    @Test
    void aServiceWithoutAContractIsRefused() {
        when(directory.findEntry("app.acme.crm~OrderService")).thenReturn(Future.succeededFuture(null));

        ExecutionException failure = assertThrows(ExecutionException.class,
                                                  () -> authorizer.authorize(CRI.create("srv://app.acme.crm~OrderService/create#1.0.0"), sally(),
                                                                             EventConstants.CONTENT_TYPE_JSON, bytes("[{}]"))
                                                                  .toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS));

        AuthorizationException refused = assertInstanceOf(AuthorizationException.class, failure.getCause());
        assertTrue(refused.getMessage().contains("No contract covers create"), refused.getMessage());
        verify(accessChecks, never()).check(any(), any(), any(), any());
    }

    @Test
    void aFunctionTheContractLeavesOutIsRefused() {
        AuthorizationException refused = refused("render", sally(), EventConstants.CONTENT_TYPE_JSON, "[]");

        assertTrue(refused.getMessage().contains("No contract covers render"), refused.getMessage());
        verify(accessChecks, never()).check(any(), any(), any(), any());
    }

    @Test
    void aFunctionMarkedNeitherCheckedNorUncheckedIsRefused() {
        AuthorizationException refused = refused("describe", sally(), EventConstants.CONTENT_TYPE_JSON, "[\"proj-a\"]");

        assertTrue(refused.getMessage().contains("No contract covers describe"), refused.getMessage());
        verify(accessChecks, never()).check(any(), any(), any(), any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void aNodeWithoutADirectoryRefusesEveryRequest() {
        ObjectProvider<ServiceDirectory> none = mock(ObjectProvider.class);
        when(none.getIfAvailable()).thenReturn(null);
        DefaultRequestAuthorizer alone = new DefaultRequestAuthorizer(none, mock(ObjectProvider.class), accessChecks, models, entityDefinitions,
                                                                      JsonMapper.builder().build(), vertx, securityExceptions);

        ExecutionException failure = assertThrows(ExecutionException.class,
                                                  () -> alone.authorize(cri("listAccessible"), sally(), EventConstants.CONTENT_TYPE_JSON, bytes("[]"))
                                                             .toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS));

        AuthorizationException refused = assertInstanceOf(AuthorizationException.class, failure.getCause());
        assertTrue(refused.getMessage().contains("No service directory"), refused.getMessage());
    }

    @Test
    void aDefinitionIsCheckedWhereItsRowsLiveOnceItChanges() throws Exception {
        CRI find = CRI.create("srv://crm@" + ENTITIES + "/findById#1.0.0");
        for (String object : List.of("tenant_definition:acme.crm.person@t1", "tenant_definition:acme.crm.person@t1", "entity_definition:acme.crm.person")) {
            if (object.startsWith("entity_definition")) {
                when(entityDefinitions.findById("acme.crm.person", "acme"))
                        .thenReturn(Future.succeededFuture(new EntityDefinition().setMultiTenancyType(MultiTenancyType.NONE)));
                authorizer.handleCacheEviction(CacheEvictionEvent.entityDefinition(new ApplicationKey("acme", "crm"), "acme.crm.person"));
            }
            clearInvocations(accessChecks);
            authorizer.authorize(find, bob("t1"), EventConstants.CONTENT_TYPE_JSON, bytes("[\"acme.crm.person\",\"row-1\"]"))
                      .toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
            verify(accessChecks).check(eq("acme.crm"), eq(new RelationshipTuple("user:bob", "entity_definition_can_read", object)), any(), any());
        }
        // read once for the two requests before it changed, and once after
        verify(entityDefinitions, times(2)).findById("acme.crm.person", "acme");
    }

    @Test
    void aTenantsUserIsCheckedOnTheDefinitionWithinItsTenantWithItsEdgesSupplied() throws Exception {
        authorizer.authorize(CRI.create("srv://crm@" + ENTITIES + "/findById#1.0.0"), bob("t1"),
                             EventConstants.CONTENT_TYPE_JSON, bytes("[\"acme.crm.person\",\"row-1\"]"))
                  .toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        ArgumentCaptor<RelationshipTuple> tuple = ArgumentCaptor.captor();
        ArgumentCaptor<List<RelationshipTuple>> edges = ArgumentCaptor.captor();
        verify(accessChecks).check(eq("acme.crm"), tuple.capture(), eq(Consistency.MINIMIZE_LATENCY), edges.capture());
        assertEquals(new RelationshipTuple("user:bob", "entity_definition_can_read", "tenant_definition:acme.crm.person@t1"), tuple.getValue());
        // the object no store holds tuples for comes with its two edges, the definition's and the tenant's
        assertEquals(List.of(new RelationshipTuple("entity_definition:acme.crm.person", "definition", "tenant_definition:acme.crm.person@t1"),
                             new RelationshipTuple("tenant:t1", "tenant", "tenant_definition:acme.crm.person@t1")),
                     edges.getValue());
        verify(accessChecks, never()).check(eq(SYSTEM), any(), any(), any());
    }

    @Test
    void aParticipantOfAnApplicationIsRefusedAFunctionActingAcrossTenantsWithoutTheEngine() {
        for (Participant caller : List.of(bob("t1"), bob(null))) {
            ExecutionException failure = assertThrows(ExecutionException.class,
                                                      () -> authorizer.authorize(CRI.create("srv://crm@" + ENTITIES + "/count#1.0.0"), caller,
                                                                                 EventConstants.CONTENT_TYPE_JSON, bytes("[\"acme.crm.person\",[\"*\"]]"))
                                                                      .toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS));

            assertTrue(assertInstanceOf(AuthorizationException.class, failure.getCause()).getMessage().contains("across tenants"));
        }
        verify(accessChecks, never()).check(any(), any(), any(), any());
    }

    @Test
    void aRequestNamingNoFunctionIsRefusedWithoutTheEngine() {
        ExecutionException failure = assertThrows(ExecutionException.class,
                                                  () -> authorizer.authorize(CRI.create("srv://acme@" + SERVICE + "#1.0.0"), sally(),
                                                                             EventConstants.CONTENT_TYPE_JSON, bytes("[]"))
                                                                  .toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS));

        assertTrue(assertInstanceOf(AuthorizationException.class, failure.getCause()).getMessage().contains("names no function"));
        verify(accessChecks, never()).check(any(), any(), any(), any());
    }

    @Test
    void aUserWithoutATenantIsCheckedOnTheDefinitionItself() throws Exception {
        authorizer.authorize(CRI.create("srv://crm@" + ENTITIES + "/findById#1.0.0"), bob(null),
                             EventConstants.CONTENT_TYPE_JSON, bytes("[\"acme.crm.person\",\"row-1\"]"))
                  .toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        assertEquals(new RelationshipTuple("user:bob", "entity_definition_can_read", "entity_definition:acme.crm.person"),
                     checked("acme.crm", Consistency.MINIMIZE_LATENCY));
    }

    @Test
    void aStoredContractTakingATenantBesideAnEntityIsRefusedWithoutTheEngine() {
        // the directory refuses to register this one, and may hold it from before it did
        String exports = "app.acme.crm~org.acme.crm.ExportService";
        ServiceDefinition service = new ServiceDefinition().setNamespace("org.acme.crm").setName("ExportService");
        service.addFunction(function("findExport", check("entity_definition", "{entityDefinitionId}", "entity_definition", "can_read", false),
                                     "entityDefinitionId", "tenantId"));
        when(directory.findEntry(exports)).thenReturn(Future.succeededFuture(new ServiceDirectoryEntry().setId(exports).setServiceDefinition(service)));

        for (String tenant : List.of("t1", "t2")) {
            ExecutionException failure = assertThrows(ExecutionException.class,
                                                      () -> authorizer.authorize(CRI.create("srv://" + exports + "/findExport#1.0.0"), bob("t1"),
                                                                                 EventConstants.CONTENT_TYPE_JSON,
                                                                                 bytes("[\"acme.crm.person\",\"" + tenant + "\"]"))
                                                                      .toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS));
            assertTrue(assertInstanceOf(AuthorizationException.class, failure.getCause()).getMessage().contains("takes a tenant"));
        }
        verify(accessChecks, never()).check(any(), any(), any(), any());
    }

    @Test
    void aPermissionOfAnApplicationsOwnServiceIsAskedByItsNameOnTheCallersTenant() throws Exception {
        when(accessChecks.checkServicePermission(eq("acme.crm"), any(), any(), any(), any(), any())).thenReturn(Future.succeededFuture(true));

        authorizer.authorize(CRI.create("srv://" + REPORTS + "/generate#1.0.0"), bob("t1"), EventConstants.CONTENT_TYPE_JSON, bytes("[\"q3\"]"))
                  .toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        // a caller in no tenant, as the application's machine is, is asked on the application
        authorizer.authorize(CRI.create("srv://" + REPORTS + "/generate#1.0.0"), bob(null), EventConstants.CONTENT_TYPE_JSON, bytes("[\"q3\"]"))
                  .toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        // each check names the built-in roles the type's contracts give the permission, read once for both
        verify(accessChecks).checkServicePermission("acme.crm", "user:bob", "report_can_generate", "tenant:t1", Set.of("report.editor"),
                                                     Consistency.MINIMIZE_LATENCY);
        verify(accessChecks).checkServicePermission("acme.crm", "user:bob", "report_can_generate", "application:acme.crm", Set.of("report.editor"),
                                                     Consistency.MINIMIZE_LATENCY);
        verify(accessChecks, never()).check(any(), any(), any(), any());
        verify(models, times(1)).findApplicationModelOf("acme", "crm", List.of("report"), List.of());
    }

    @Test
    void theRolesHoldingAPermissionAreReadAgainOnceItsTypeIsAnnouncedDecidedAgain() throws Exception {
        when(accessChecks.checkServicePermission(eq("acme.crm"), any(), any(), any(), any(), any())).thenReturn(Future.succeededFuture(true));
        authorizer.authorize(CRI.create("srv://" + REPORTS + "/generate#1.0.0"), bob("t1"), EventConstants.CONTENT_TYPE_JSON, bytes("[\"q3\"]"))
                  .toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        // a contract written again declares a role holding the permission
        when(models.findApplicationModelOf("acme", "crm", List.of("report"), List.of()))
                .thenReturn(Future.succeededFuture(reportsModel("report.editor", "report.publisher")));
        vertx.eventBus().publish(AuthzModelService.TYPES_CHANGED_ADDRESS,
                                 new JsonObject().put("store", "acme.crm").put("types", new JsonArray(List.of("report"))));

        // the announcement lands on the event loop; from then on a check names the role as well
        assertTrue(awaitUntil(() -> {
            authorizer.authorize(CRI.create("srv://" + REPORTS + "/generate#1.0.0"), bob("t1"), EventConstants.CONTENT_TYPE_JSON, bytes("[\"q3\"]"))
                      .toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
            return mockingDetails(accessChecks).getInvocations().stream()
                                                .anyMatch(check -> Set.of("report.editor", "report.publisher").equals(check.getArgument(4)));
        }), "the type announced decided again was never read again");
    }

    @Test
    void aPermissionOfAnApplicationsOwnServiceTheCallerLacksRefusesTheRequest() {
        when(accessChecks.checkServicePermission(eq("acme.crm"), any(), any(), any(), any(), any())).thenReturn(Future.succeededFuture(false));

        ExecutionException failure = assertThrows(ExecutionException.class,
                                                  () -> authorizer.authorize(CRI.create("srv://" + REPORTS + "/generate#1.0.0"), bob("t1"),
                                                                             EventConstants.CONTENT_TYPE_JSON, bytes("[\"q3\"]"))
                                                                  .toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS));

        AuthorizationException refused = assertInstanceOf(AuthorizationException.class, failure.getCause());
        assertTrue(refused.getMessage().contains("report_can_generate on tenant:t1"), refused.getMessage());
    }

    @Test
    void aRuntimeIsServedEveryFunctionOfItsApplicationsServices() throws Exception {
        runtimeOfCrm(true);
        callReports("generate", machine());
        callReports("ping", machine());
        // asked whether it runs the application, never for the permission the function declares
        verify(accessChecks, times(2)).check(SYSTEM, RUNS_CRM, Consistency.MINIMIZE_LATENCY);
        verify(accessChecks, never()).check(any(), any(), any(), any());
    }

    @Test
    void aRuntimeCallingAConsistentFunctionIsLookedUpPastTheEnginesCaches() throws Exception {
        runtimeOfCrm(true);
        callReports("purge", machine());
        verify(accessChecks).check(SYSTEM, RUNS_CRM, Consistency.HIGHER_CONSISTENCY);
        verify(accessChecks, never()).check(any(), any(), eq(Consistency.MINIMIZE_LATENCY));
    }

    @Test
    void aMachineThatDoesNotRunTheApplicationIsRefusedEveryFunctionOfItsServices() {
        runtimeOfCrm(false);
        for (String function : List.of("generate", "purge", "ping")) {
            ExecutionException failure = assertThrows(ExecutionException.class, () -> callReports(function, machine()), function);
            assertInstanceOf(AuthorizationException.class, failure.getCause());
            assertTrue(failure.getCause().getMessage().contains("is not a microservice of the application"), failure.getCause().getMessage());
        }
        // it is refused whatever the engine holds of the permission
        verify(accessChecks, never()).check(any(), any(), any(), any());
    }

    @Test
    void anUncheckedFunctionOfAnApplicationServesItsUserAndAMemberWithoutTheEngine() throws Exception {
        callReports("ping", bob("t-1"));
        callReports("ping", sally());
        verifyNoInteractions(accessChecks);
    }

    @Test
    void anOrganizationMemberIsCheckedOnTheDefinitionInTheSystemsStore() throws Exception {
        authorizer.authorize(CRI.create("srv://crm@" + ENTITIES + "/save#1.0.0"), sally(),
                             EventConstants.CONTENT_TYPE_JSON, bytes("[\"acme.crm.person\",{}]"))
                  .toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        assertEquals(new RelationshipTuple("user:sally", "entity_definition_can_edit", "entity_definition:acme.crm.person"),
                     checked(Consistency.MINIMIZE_LATENCY));
        verify(accessChecks, never()).check(eq("acme.crm"), any(), any(), any());
    }

    @Test
    void anOrganizationMemberIsCheckedOnTheDefinitionItselfForAFunctionActingAcrossTenants() throws Exception {
        authorizer.authorize(CRI.create("srv://crm@" + ENTITIES + "/count#1.0.0"), sally(),
                             EventConstants.CONTENT_TYPE_JSON, bytes("[\"acme.crm.person\",[\"*\"]]"))
                  .toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        assertEquals(new RelationshipTuple("user:sally", "entity_definition_can_read", "entity_definition:acme.crm.person"),
                     checked(Consistency.MINIMIZE_LATENCY));
    }

    @Test
    void aValueThatCanNameNoResourceIsRefusedBeforeTheEngineIsAsked() {
        ExecutionException failure = assertThrows(ExecutionException.class,
                                                  () -> authorizer.authorize(CRI.create("srv://crm@" + ENTITIES + "/findById#1.0.0"), bob("t1"),
                                                                             EventConstants.CONTENT_TYPE_JSON, bytes("[\"acme.crm.person#definition\",\"row-1\"]"))
                                                                  .toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS));

        AuthorizationException refused = assertInstanceOf(AuthorizationException.class, failure.getCause());
        assertTrue(refused.getMessage().contains("names no resource"), refused.getMessage());
        verify(accessChecks, never()).check(any(), any(), any(), any());
    }

    @Test
    void anApplicationParticipantIsRefusedWhatItsStoreDenies() {
        when(accessChecks.check(eq("acme.crm"), any(), any(), any())).thenReturn(Future.succeededFuture(false));

        ExecutionException failure = assertThrows(ExecutionException.class,
                                                  () -> authorizer.authorize(CRI.create("srv://crm@" + ENTITIES + "/findById#1.0.0"), bob("t1"),
                                                                             EventConstants.CONTENT_TYPE_JSON, bytes("[\"acme.crm.person\",\"row-1\"]"))
                                                                  .toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS));

        AuthorizationException refused = assertInstanceOf(AuthorizationException.class, failure.getCause());
        assertTrue(refused.getMessage().contains("entity_definition_can_read on tenant_definition:acme.crm.person@t1"), refused.getMessage());
    }

    @Test
    void aSystemParticipantIsCheckedOnTheSystemAndNamesNoProject() throws Exception {
        Participant systemUser = DefaultSystemParticipant.builder().id("ops").metadata(Map.of()).roles(List.of()).build();

        // a project is named within an organization, which a system user has none of
        AuthorizationException refused = refused("save", systemUser, EventConstants.CONTENT_TYPE_JSON, "[{\"id\":\"proj-b\"}]");
        assertTrue(refused.getMessage().contains("project proj-b"), refused.getMessage());

        // a check on the caller's organization is made on the system
        authorize("findMembers", systemUser, EventConstants.CONTENT_TYPE_JSON, "[]");
        assertEquals(new RelationshipTuple("user:ops", "organization_can_read_members", "system:kinotic"), checked(Consistency.MINIMIZE_LATENCY));
    }

    @Test
    void theContractIsReadOnceAndKept() throws Exception {
        authorize("save", sally(), EventConstants.CONTENT_TYPE_JSON, "[{\"id\":\"proj-a\"}]");
        authorize("deploy", sally(), EventConstants.CONTENT_TYPE_JSON, "[\"proj-a\"]");

        verify(directory, times(1)).findEntry(SERVICE);
    }

    @Test
    void anEngineFailureFailsTheRequestAsItself() {
        IllegalStateException down = new IllegalStateException("engine unreachable");
        when(accessChecks.check(eq(SYSTEM), any(), any(), any())).thenReturn(Future.failedFuture(down));

        ExecutionException failure = assertThrows(ExecutionException.class,
                                                  () -> authorize("save", sally(), EventConstants.CONTENT_TYPE_JSON, "[{\"id\":\"proj-a\"}]"));

        assertEquals(down, failure.getCause());
    }

    @Test
    void aResolvedPermissionIsCheckedOnTheObjectTheCheckNames() throws Exception {
        namedQuery("deletePeople");

        assertEquals(new RelationshipTuple("user:sally", "entity_definition_can_delete", "entity_definition:acme.crm.person"),
                     checked(Consistency.MINIMIZE_LATENCY));
    }

    @Test
    void aRefusalOfAResolvedPermissionSaysWhyTheRequestNeedsIt() {
        when(accessChecks.check(eq(SYSTEM), any(), any(), any())).thenReturn(Future.succeededFuture(false));

        AuthorizationException refused = refusedNamedQuery("deletePeople");

        assertTrue(refused.getMessage().contains("entity_definition_can_delete") && refused.getMessage().contains("the query is a DELETE"),
                   refused.getMessage());
    }

    @Test
    void aPermissionTheContractDoesNotRecordForTheResolverIsRefused() {
        AuthorizationException refused = refusedNamedQuery("editPeople");

        assertTrue(refused.getMessage().contains("not one it may require"), refused.getMessage());
        verify(accessChecks, never()).check(any(), any(), any(), any());
    }

    @Test
    void aRequestTheResolverDecidesNothingForIsRefused() {
        AuthorizationException refused = refusedNamedQuery("missing");

        assertTrue(refused.getMessage().contains("decided nothing"), refused.getMessage());
        verify(accessChecks, never()).check(any(), any(), any(), any());
    }

    @Test
    void aCheckNamingAResolverTheNodeLacksIsRefused() {
        ExecutionException failure = assertThrows(ExecutionException.class,
                                                  () -> authorizer.authorize(CRI.create("srv://crm@" + ENTITIES + "/namedQueryElsewhere#1.0.0"), sally(),
                                                                             EventConstants.CONTENT_TYPE_JSON, bytes("[\"acme.crm.person\",\"countPeople\",[]]"))
                                                                  .toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS));

        AuthorizationException refused = assertInstanceOf(AuthorizationException.class, failure.getCause());
        assertTrue(refused.getMessage().contains("which this node does not have"), refused.getMessage());
    }

    private void namedQuery(String queryName) throws Exception {
        authorizer.authorize(CRI.create("srv://crm@" + ENTITIES + "/namedQuery#1.0.0"), sally(),
                             EventConstants.CONTENT_TYPE_JSON, bytes("[\"acme.crm.person\",\"" + queryName + "\",[]]"))
                  .toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
    }

    private AuthorizationException refusedNamedQuery(String queryName) {
        ExecutionException failure = assertThrows(ExecutionException.class, () -> namedQuery(queryName));
        return assertInstanceOf(AuthorizationException.class, failure.getCause());
    }

    private void authorize(String function, Participant participant, String contentType, String body) throws Exception {
        authorizer.authorize(cri(function), participant, contentType, bytes(body))
                  .toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
    }

    private void callReports(String function, Participant participant) throws Exception {
        authorizer.authorize(CRI.create("srv://" + REPORTS + "/" + function), participant, EventConstants.CONTENT_TYPE_JSON, bytes("[\"r-1\"]"))
                  .toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
    }

    private void runtimeOfCrm(boolean runs) {
        when(accessChecks.check(eq(SYSTEM), eq(RUNS_CRM), any())).thenReturn(Future.succeededFuture(runs));
    }

    // a machine of the organization, as an application's runtime authenticates
    private static Participant machine() {
        return DefaultOrganizationParticipant.builder().id("runtime").organizationId("acme").roles(List.of())
                                             .metadata(Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY, ParticipantConstants.PARTICIPANT_TYPE_MACHINE))
                                             .build();
    }

    private static Participant delegate(String delegateType) {
        return DefaultOrganizationParticipant.builder()
                                             .id("cli-session")
                                             .organizationId("acme")
                                             .metadata(Map.of(DomainUtil.ON_BEHALF_OF_METADATA_KEY, "sally",
                                                              DomainUtil.DELEGATE_TYPE_METADATA_KEY, delegateType))
                                             .roles(List.of())
                                             .build();
    }

    private AuthorizationException refused(String function, Participant participant, String contentType, String body) {
        ExecutionException failure = assertThrows(ExecutionException.class, () -> authorize(function, participant, contentType, body));
        return assertInstanceOf(AuthorizationException.class, failure.getCause());
    }

    // polls every 20 ms for up to 5 s
    private static boolean awaitUntil(Callable<Boolean> condition) throws Exception {
        long deadline = System.currentTimeMillis() + 5_000;
        while (!condition.call() && System.currentTimeMillis() < deadline) {
            Thread.sleep(20);
        }
        return condition.call();
    }

    private RelationshipTuple checked(Consistency consistency) {
        return checked(SYSTEM, consistency);
    }

    private RelationshipTuple checked(String store, Consistency consistency) {
        ArgumentCaptor<RelationshipTuple> tuple = ArgumentCaptor.forClass(RelationshipTuple.class);
        verify(accessChecks).check(eq(store), tuple.capture(), eq(consistency), eq(List.of()));
        return tuple.getValue();
    }

    private static CRI cri(String function) {
        return CRI.create("srv://acme@" + SERVICE + "/" + function + "#1.0.0");
    }

    private static byte[] bytes(String body) {
        return body.getBytes(StandardCharsets.UTF_8);
    }

    private static Participant sally() {
        return DefaultOrganizationParticipant.builder().id("sally").organizationId("acme").metadata(Map.of()).roles(List.of()).build();
    }

    // an end user of the application crm, in the given tenant or in none
    // The model of acme.crm as far as its report type goes, with the given roles bundling the generating of a report
    private static AuthzModel reportsModel(String... roles) {
        Map<String, Set<String>> bundling = new HashMap<>();
        for (String role : roles) {
            bundling.put(role, Set.of("report_can_generate"));
        }
        return new AuthzModel(null, "reports", Map.of("report", Set.of("can_generate")), bundling, Map.of(), Map.of("report", "tenant"),
                              Map.of("report_can_generate", Set.of("report_can_generate")));
    }

    private static Participant bob(String tenantId) {
        return DefaultApplicationParticipant.builder().id("bob").organizationId("acme").applicationId("crm")
                                            .tenantId(tenantId).metadata(Map.of()).roles(List.of()).build();
    }

    private static FunctionDefinition function(String name, AuthzCheckC3Decorator check, String... parameters) {
        FunctionDefinition ret = new FunctionDefinition().setName(name);
        for (String parameter : parameters) {
            ret.addParameter(parameter, new StringC3Type());
        }
        if (check != null) {
            ret.setDecorators(List.of(check));
        }
        return ret;
    }

    // a check on the definition the request names, whose permission the named resolver decides
    private static AuthzCheckC3Decorator resolved(String resolver) {
        return new AuthzCheckC3Decorator().setResourceType("entity_definition")
                                          .setResourceId("{entityDefinitionId}")
                                          .setPermissionResource("entity_definition")
                                          .setPermissionResolver(resolver)
                                          .setPossiblePermissions(List.of(READ, DELETE))
                                          .setImplies(List.of());
    }

    private static AuthzCheckC3Decorator unchecked() {
        return new AuthzCheckC3Decorator().setUnchecked(true);
    }

    private static AuthzCheckC3Decorator check(String resource, String resourceId, String permissionResource, String permission, boolean consistent) {
        return new AuthzCheckC3Decorator().setResourceType(resource)
                                          .setResourceId(resourceId)
                                          .setPermissionResource(permissionResource)
                                          .setPermission(permission)
                                          .setImplies(List.of())
                                          .setConsistent(consistent);
    }

    // decides a query's permission from its name: count* reads, delete* deletes, edit* edits, which the contract does
    // not record, and any other name selects no query
    private static final class StatementResolver implements RequestPermissionResolver {

        @Override
        public String name() {
            return STATEMENT_RESOLVER;
        }

        @Override
        public List<String> parameters() {
            return List.of("entityDefinitionId", "queryName");
        }

        @Override
        public List<AuthzPermissionChoice> possiblePermissions() {
            return List.of(READ, DELETE);
        }

        @Override
        public Future<AuthzPermissionChoice> resolve(ScopedParticipant participant, List<String> arguments) {
            String queryName = arguments.get(1);
            Future<AuthzPermissionChoice> ret;
            if (queryName.startsWith("count")) {
                ret = Future.succeededFuture(READ);
            } else if (queryName.startsWith("delete")) {
                ret = Future.succeededFuture(DELETE);
            } else if (queryName.startsWith("edit")) {
                ret = Future.succeededFuture(new AuthzPermissionChoice("can_edit", "the query is an UPDATE"));
            } else {
                ret = Future.failedFuture(new IllegalArgumentException("No query found with name " + queryName));
            }
            return ret;
        }
    }
}
