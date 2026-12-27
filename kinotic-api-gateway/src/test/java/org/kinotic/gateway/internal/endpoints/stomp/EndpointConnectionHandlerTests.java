package org.kinotic.gateway.internal.endpoints.stomp;

import io.vertx.core.Future;
import io.vertx.core.Handler;
import io.vertx.core.MultiMap;
import io.vertx.core.Promise;
import io.vertx.core.Vertx;
import io.vertx.core.http.Cookie;
import io.vertx.core.http.HttpServerRequest;
import io.vertx.core.net.HostAndPort;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.Session;
import io.vertx.ext.web.handler.SessionHandler;
import io.vertx.ext.web.sstore.ClusteredSessionStore;
import io.vertx.ext.web.sstore.LocalSessionStore;
import io.vertx.spi.cluster.ignite.IgniteClusterManager;
import org.apache.ignite.Ignite;
import org.apache.ignite.Ignition;
import org.apache.ignite.configuration.IgniteConfiguration;
import org.apache.ignite.spi.communication.tcp.TcpCommunicationSpi;
import org.apache.ignite.spi.discovery.tcp.TcpDiscoverySpi;
import org.apache.ignite.spi.discovery.tcp.ipfinder.vm.TcpDiscoveryVmIpFinder;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.kinotic.core.api.config.KinoticProperties;
import org.kinotic.core.api.event.CRI;
import org.kinotic.core.api.event.Event;
import org.kinotic.core.api.event.EventBusService;
import org.kinotic.core.api.event.EventConstants;
import org.kinotic.core.api.event.EventConsumer;
import org.kinotic.core.api.event.ListenerStatus;
import org.kinotic.core.api.event.Metadata;
import org.kinotic.core.api.event.ZonePartitioningService;
import org.kinotic.core.api.event.ZoneRules;
import org.kinotic.core.api.exceptions.AuthorizationException;
import org.kinotic.core.api.security.RequestAuthorizer;
import org.kinotic.core.api.security.ConnectedInfo;
import org.kinotic.core.api.security.ConnectionRevocation;
import org.kinotic.core.api.security.ConnectionRevocationType;
import org.kinotic.core.api.security.Participant;
import org.kinotic.core.api.security.SecurityService;
import org.kinotic.core.api.security.SessionBinding;
import org.kinotic.core.api.service.RequestLivenessWatcher;
import org.kinotic.core.internal.api.service.json.JacksonExceptionConverter;
import org.kinotic.gateway.api.config.ApiGatewayProperties;
import org.kinotic.gateway.internal.endpoints.Services;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.endsWith;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pins what a STOMP connection's caller side owes its client: a request whose serving node leaves the
 * cluster is answered on the client's reply destination with the typed error, a reply that settles a
 * request releases it, a session under an open connection outlives its timeout, a session lasts exactly its timeout
 * after the last frame on any of its connections, including one that has closed, a connection on a browser login
 * ends when that login's session expires, whatever its keep-alive mode,
 * and a connection that closes
 * answers every invocation still outstanding on the services it published, a stream whose requester is
 * gone is cancelled on the connection producing it, a sender header a client wrote never leaves the
 * connection, a client that falls behind a stream has the stream suspended until it catches up, or
 * cancelled when the stream cannot be suspended, and a request the authorizer refuses is answered with the
 * refusal and never sent.
 *
 * Created by Navíd Mitchell 🤪 on 9/9/26.
 */
public class EndpointConnectionHandlerTests {

    private static final long SESSION_TIMEOUT_MS = 1000;
    private static final String SESSION_COOKIE = "test-session";
    private static final String APP_ZONE = "app.acme-org";
    private static final String SERVICE_DESTINATION = "srv://app.acme-org.orders-app~OrderService/create#1.0.0";
    private static final String REFUSED_ZONE_DESTINATION =
            "srv://management-api~org.kinotic.management.api.services.security.PermissionService/listAccessible#1.0.0";
    private static final int MIB = 1024 * 1024;

    private static Ignite ignite;
    private static Vertx vertx;
    private Services services;
    private EventBusService eventBusService;
    private RequestLivenessWatcher requestLivenessWatcher;
    private EventConsumer replyConsumer;
    private final AtomicReference<Handler<Event<byte[]>>> replyDelivery = new AtomicReference<>();
    private ReplyFlowControl replyFlowControl;

    // The clustered session store needs a clustered Vert.x; one Ignite node on ports of its own, so a
    // core test JVM running alongside never joins it. The node takes the next port when its first is in use,
    // so the IP finder names every port it may take: a node whose own address is among them starts the
    // cluster, and one whose address is not waits without end for a node at the addresses it was given
    @BeforeAll
    public static void startCluster() throws Exception {
        IgniteConfiguration configuration = new IgniteConfiguration()
                .setIgniteInstanceName("gateway-endpoint-tests")
                .setMetricsLogFrequency(0)
                .setWorkDirectory("/tmp/ignite-gateway-tests")
                .setDiscoverySpi(new TcpDiscoverySpi().setLocalPort(48500)
                                                      .setLocalPortRange(10)
                                                      .setIpFinder(new TcpDiscoveryVmIpFinder().setAddresses(List.of("127.0.0.1:48500..48509"))))
                .setCommunicationSpi(new TcpCommunicationSpi().setLocalPort(48100));
        ignite = Ignition.start(configuration);
        vertx = Vertx.builder()
                     .withClusterManager(new IgniteClusterManager(ignite))
                     .buildClustered()
                     .toCompletionStage().toCompletableFuture().get(2, TimeUnit.MINUTES);
        // the clustered session store marshals the login a session holds with this mapper
        ConnectedInfo.setSerializationMapper(JsonMapper.builder()
                                                       .addModule(new SimpleModule().addAbstractTypeMapping(Participant.class, TestParticipant.class))
                                                       .build());
    }

    @AfterAll
    public static void stopCluster() throws Exception {
        vertx.close().toCompletionStage().toCompletableFuture().get(1, TimeUnit.MINUTES);
        ignite.close();
    }

    @BeforeEach
    @SuppressWarnings("unchecked")
    public void setUp() {
        eventBusService = mock(EventBusService.class);
        requestLivenessWatcher = mock(RequestLivenessWatcher.class);

        // the connection's reply subscription, with the handler the gateway installs captured for delivery
        replyConsumer = mock(EventConsumer.class);
        when(replyConsumer.handler(any())).thenAnswer(invocation -> {
            replyDelivery.set(invocation.getArgument(0));
            return replyConsumer;
        });
        when(replyConsumer.exceptionHandler(any())).thenReturn(replyConsumer);
        when(replyConsumer.completion()).thenReturn(Future.succeededFuture());
        when(replyConsumer.unregister()).thenReturn(Future.succeededFuture());
        when(eventBusService.listen(any())).thenReturn(replyConsumer);

        JsonMapper jsonMapper = JsonMapper.builder().build();
        services = new Services();
        services.vertx = vertx;
        services.connectionRegistry = new ConnectionRegistry();
        services.apiGatewayProperties = new ApiGatewayProperties();
        services.apiGatewayProperties.setSessionTimeout(SESSION_TIMEOUT_MS);
        services.jsonMapper = jsonMapper;
        services.exceptionConverter = new JacksonExceptionConverter(new KinoticProperties(), jsonMapper);
        services.stompAuthorizerFactory = new StompAuthorizerFactory(ZonePartitioningService.everyZone("test"),
                                                                    participant -> ZoneRules.of(Set.of(APP_ZONE), Set.of(APP_ZONE)));
        services.securityService = mock(SecurityService.class);
        when(services.securityService.authenticate(any(), any())).thenReturn(Future.succeededFuture(participant()));
        services.requestAuthorizer = mock(RequestAuthorizer.class);
        when(services.requestAuthorizer.authorize(any(), any(), any(), any())).thenReturn(Future.succeededFuture());
        services.eventBusService = eventBusService;
        services.requestLivenessWatcher = requestLivenessWatcher;
        services.serviceDirectoryProvider = mock(ObjectProvider.class);
        services.sessionStore = ClusteredSessionStore.create(vertx);
    }

    @Test
    public void testLostNodeFailsTheRequestOnTheReplyDestination() throws Exception {
        EndpointConnectionHandler handler = connect(Map.of());
        String replyTo = subscribeReplies(handler);

        handler.send(request(replyTo, "corr-1")).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        ArgumentCaptor<Runnable> onLost = ArgumentCaptor.forClass(Runnable.class);
        verify(requestLivenessWatcher).watch(endsWith(":corr-1"), eq("node-2"), onLost.capture());
        onLost.getValue().run();

        ArgumentCaptor<Event<byte[]>> sent = ArgumentCaptor.forClass(Event.class);
        verify(eventBusService).send(sent.capture());
        Event<byte[]> errorReply = sent.getValue();
        Assertions.assertEquals(replyTo, errorReply.cri().raw());
        Assertions.assertEquals("corr-1", errorReply.metadata().get(EventConstants.CORRELATION_ID_HEADER));
        Assertions.assertTrue(errorReply.metadata().get(EventConstants.ERROR_HEADER).contains("node-2"));
        Assertions.assertTrue(new String(errorReply.data(), StandardCharsets.UTF_8).contains("RpcServiceUnavailableException"));
    }

    @Test
    public void testRefusedRequestIsAnsweredOnTheReplyDestination() throws Exception {
        when(services.requestAuthorizer.authorize(any(), any(), any(), any()))
                .thenReturn(Future.failedFuture(new AuthorizationException("Not authorized")));
        EndpointConnectionHandler handler = connect(Map.of());
        String replyTo = subscribeReplies(handler);

        handler.send(request(replyTo, "corr-0")).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        // the check is made with the connection's participant and the request's body, before anything is sent
        verify(services.requestAuthorizer).authorize(eq(CRI.create(SERVICE_DESTINATION)), eq(participant()), any(), any());
        verify(eventBusService, never()).sendWithAck(any());
        verify(requestLivenessWatcher, never()).watch(any(), any(), any());
        ArgumentCaptor<Event<byte[]>> sent = ArgumentCaptor.forClass(Event.class);
        verify(eventBusService).send(sent.capture());
        Event<byte[]> errorReply = sent.getValue();
        Assertions.assertEquals(replyTo, errorReply.cri().raw());
        Assertions.assertEquals("corr-0", errorReply.metadata().get(EventConstants.CORRELATION_ID_HEADER));
        Assertions.assertTrue(new String(errorReply.data(), StandardCharsets.UTF_8).contains("AuthorizationException"));
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    public void testRequestToAZoneNotAllowedIsAnsweredOnTheReplyDestination(CapturedOutput output) throws Exception {
        EndpointConnectionHandler handler = connect(Map.of());
        String replyTo = subscribeReplies(handler);
        Metadata metadata = Metadata.create(Map.of(EventConstants.REPLY_TO_HEADER, replyTo,
                                                   EventConstants.CORRELATION_ID_HEADER, "corr-0"));

        Future<Void> sent = handler.send(Event.create(CRI.create(REFUSED_ZONE_DESTINATION), metadata, new byte[0]));

        // a send that fails ends the whole connection, with every other request on it
        Assertions.assertTrue(sent.succeeded(), () -> "the request failed the connection: " + sent.cause());
        verify(eventBusService, never()).sendWithAck(any());
        ArgumentCaptor<Event<byte[]>> reply = ArgumentCaptor.forClass(Event.class);
        verify(eventBusService).send(reply.capture());
        Assertions.assertEquals(replyTo, reply.getValue().cri().raw());
        Assertions.assertEquals("corr-0", reply.getValue().metadata().get(EventConstants.CORRELATION_ID_HEADER));
        Assertions.assertTrue(new String(reply.getValue().data(), StandardCharsets.UTF_8).contains("AuthorizationException"));
        verify(services.requestAuthorizer, never()).authorize(any(), any(), any(), any());
        verify(requestLivenessWatcher, never()).watch(any(), any(), any());
        // the connection stays open, so the log is where an operator sees who was refused what
        Assertions.assertTrue(output.getAll().contains("Refusing a request of TestParticipant org-user to " + REFUSED_ZONE_DESTINATION),
                              output.getAll());
    }

    @Test
    public void testSendToAZoneNotAllowedWithAnInvalidReplyToFailsTheConnection() throws Exception {
        EndpointConnectionHandler handler = connect(Map.of());
        String otherConnection = EventConstants.REPLY_DESTINATION_SCHEME + "://other:replies@kinotic.js.EventBus/replyHandler";

        for (Map<String, String> headers : List.of(Map.<String, String>of(),
                                                   Map.of(EventConstants.REPLY_TO_HEADER, otherConnection),
                                                   Map.of(EventConstants.REPLY_TO_HEADER, otherConnection,
                                                          EventConstants.CONTROL_HEADER, EventConstants.CONTROL_VALUE_CANCEL))) {
            Future<Void> sent = handler.send(Event.create(CRI.create(REFUSED_ZONE_DESTINATION), Metadata.create(headers), new byte[0]));

            Assertions.assertTrue(sent.failed());
        }
        verify(eventBusService, never()).send(any());
        verify(eventBusService, never()).sendWithAck(any());
    }

    @Test
    public void testControlEventToAZoneNotAllowedIsDropped() throws Exception {
        EndpointConnectionHandler handler = connect(Map.of());
        String replyTo = subscribeReplies(handler);

        // a caller that leaves a stream before the refusal of its request arrives sends a cancel to the same zone;
        // the JavaScript client's cancel carries a reply-to and the Java client's does not
        for (Map<String, String> headers : List.of(
                Map.of(EventConstants.CONTROL_HEADER, EventConstants.CONTROL_VALUE_CANCEL, EventConstants.REPLY_TO_HEADER, replyTo),
                Map.of(EventConstants.CONTROL_HEADER, EventConstants.CONTROL_VALUE_CANCEL),
                Map.of(EventConstants.CONTROL_HEADER, EventConstants.CONTROL_VALUE_SUSPEND, EventConstants.REPLY_TO_HEADER, replyTo))) {
            Metadata metadata = Metadata.create(headers);
            metadata.put(EventConstants.CORRELATION_ID_HEADER, "corr-0");

            Future<Void> sent = handler.send(Event.create(CRI.create(REFUSED_ZONE_DESTINATION), metadata, null));

            Assertions.assertTrue(sent.succeeded(), () -> headers + " failed the connection: " + sent.cause());
        }
        verify(eventBusService, never()).publish(any());
    }

    @Test
    public void testTerminalReplySettlesTheRequest() throws Exception {
        EndpointConnectionHandler handler = connect(Map.of());
        String replyTo = subscribeReplies(handler);
        List<Event<byte[]>> delivered = new ArrayList<>();
        // the subscription handler the test installed receives what the reply consumer delivers
        handler.send(request(replyTo, "corr-2")).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        ArgumentCaptor<Runnable> onLost = ArgumentCaptor.forClass(Runnable.class);
        verify(requestLivenessWatcher).watch(endsWith(":corr-2"), eq("node-2"), onLost.capture());

        Metadata replyMetadata = Metadata.create(Map.of(EventConstants.CORRELATION_ID_HEADER, "corr-2",
                                                        EventConstants.CONTROL_HEADER, EventConstants.CONTROL_VALUE_COMPLETE));
        replyDelivery.get().handle(Event.create(CRI.create(replyTo), replyMetadata, new byte[0]));

        verify(requestLivenessWatcher).unwatch(endsWith(":corr-2"));
        // a node loss reported after the reply has nothing left to answer
        onLost.getValue().run();
        verify(eventBusService, never()).send(any());
    }

    @Test
    public void testShutdownSettlesEveryOutstandingRequest() throws Exception {
        EndpointConnectionHandler handler = connect(Map.of());
        String replyTo = subscribeReplies(handler);
        handler.send(request(replyTo, "corr-3")).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        handler.shutdown();

        verify(requestLivenessWatcher).unwatch(endsWith(":corr-3"));
        verify(replyConsumer).unregister();
    }

    @Test
    public void testLogoutEndsOnlyTheConnectionsOfItsLogin() throws Exception {
        RoutingContext routingContext = sessionLoginContext();
        String loginId = SessionBinding.connectedInfo(routingContext).getLoginId();
        CountDownLatch closed = new CountDownLatch(1);
        EndpointConnectionHandler handler = new EndpointConnectionHandler(services, new ReplyFlowControl(services), cause -> closed.countDown());
        handler.handshake(routingContext).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        verify(services.securityService, never()).authenticate(any(), any());

        services.connectionRegistry.revoke(new ConnectionRevocation(ConnectionRevocationType.LOGIN, "another-login"));
        Assertions.assertFalse(closed.await(200, TimeUnit.MILLISECONDS), "another login's logout ended the connection");

        services.connectionRegistry.revoke(new ConnectionRevocation(ConnectionRevocationType.LOGIN, loginId));
        Assertions.assertTrue(closed.await(5, TimeUnit.SECONDS), "the logout did not end the connection established on the login");
    }

    @Test
    public void testConnectionEndsOnceItsLoginLeavesTheStoredSession() throws Exception {
        // a local store hands back the session it was given, so the login it holds needs no serialization mapper
        services.sessionStore = LocalSessionStore.create(vertx);
        RoutingContext routingContext = sessionLoginContext();
        Session session = routingContext.session();
        // what another page keeps in the session, which outlives this page's login
        session.put("another-page", "sign-in in progress");
        services.sessionStore.put(session).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        CountDownLatch closed = new CountDownLatch(1);
        EndpointConnectionHandler handler = new EndpointConnectionHandler(services, new ReplyFlowControl(services), cause -> closed.countDown());
        handler.handshake(routingContext).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        handler.connect(Map.of(EventConstants.SESSION_KEEP_ALIVE_HEADER, "CONNECTION")).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        Assertions.assertFalse(closed.await(SESSION_TIMEOUT_MS / 2, TimeUnit.MILLISECONDS), "the connection ended while the session held its login");

        // a logout whose revocation never reaches the connection
        SessionBinding.unbind(routingContext);

        Assertions.assertTrue(closed.await(SESSION_TIMEOUT_MS * 2, TimeUnit.MILLISECONDS), "the connection outlived its login");
    }

    @Test
    public void testIdleConnectionEndsWhenItsLoginSessionExpires() throws Exception {
        // no reaper, so only the gateway's review removes the expired session
        services.sessionStore = LocalSessionStore.create(vertx, "idle-sessions", 0);
        RoutingContext routingContext = sessionLoginContext();
        Session session = routingContext.session();
        services.sessionStore.put(session).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        CountDownLatch closed = new CountDownLatch(1);
        AtomicReference<Throwable> closeCause = new AtomicReference<>();
        EndpointConnectionHandler handler = new EndpointConnectionHandler(services, new ReplyFlowControl(services), cause -> {
            closeCause.set(cause);
            closed.countDown();
        });
        handler.handshake(routingContext).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        handler.connect(Map.of()).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        // requests the page makes on the same cookie keep the session alive past the expiry the connect set
        for (int i = 0; i < 6; i++) {
            Thread.sleep(SESSION_TIMEOUT_MS / 2);
            Session stored = storedSession(session.id());
            stored.setAccessed();
            services.sessionStore.put(stored).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        }
        Assertions.assertEquals(1, closed.getCount(), "the connection ended while its session was live");

        // with no frame and no request, the session expires and the connection ends with it
        Assertions.assertTrue(closed.await(SESSION_TIMEOUT_MS * 4, TimeUnit.MILLISECONDS), "the idle connection outlived its session");
        Assertions.assertEquals("The session the connection was established with has expired", closeCause.get().getMessage());
    }

    @Test
    public void testSessionLastsTheFullTimeoutAfterTheLastFrame() throws Exception {
        // The clustered store keeps its own copy of the session, so only what the connection saves reaches it, and
        // expires that copy on the TTL of its last put
        RoutingContext routingContext = sessionLoginContext();
        Session session = routingContext.session();
        services.sessionStore.put(session).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        CountDownLatch closed = new CountDownLatch(1);
        EndpointConnectionHandler handler = new EndpointConnectionHandler(services, new ReplyFlowControl(services), cause -> closed.countDown());
        handler.handshake(routingContext).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        handler.connect(Map.of()).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        // a frame late in the save interval the connect started
        Thread.sleep(SESSION_TIMEOUT_MS / 5);
        handler.unsubscribe("none");
        long lastFrame = System.currentTimeMillis();

        Thread.sleep(lastFrame + SESSION_TIMEOUT_MS - 100 - System.currentTimeMillis());
        Assertions.assertNotNull(storedSession(session.id()), "the session expired sooner than its timeout after the last frame");
        Assertions.assertEquals(1, closed.getCount(), "the connection ended sooner than its session's timeout after the last frame");

        Assertions.assertTrue(closed.await(lastFrame + SESSION_TIMEOUT_MS * 3 - System.currentTimeMillis(), TimeUnit.MILLISECONDS),
                              "the idle connection outlived its session's timeout after the last frame");
        Assertions.assertNull(storedSession(session.id()), "the expired session is still in the store");
    }

    @Test
    public void testFramesOnAnotherConnectionKeepTheSharedSessionAlive() throws Exception {
        // no reaper, so only the gateway's review removes the expired session
        services.sessionStore = LocalSessionStore.create(vertx, "shared-sessions", 0);
        RoutingContext routingContext = sessionLoginContext();
        Session session = routingContext.session();
        services.sessionStore.put(session).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        // two tabs of the same page, on the one session cookie
        CountDownLatch idleClosed = new CountDownLatch(1);
        EndpointConnectionHandler idle = new EndpointConnectionHandler(services, new ReplyFlowControl(services), cause -> idleClosed.countDown());
        idle.handshake(routingContext).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        idle.connect(Map.of()).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        EndpointConnectionHandler busy = new EndpointConnectionHandler(services, new ReplyFlowControl(services), cause -> { });
        busy.handshake(routingContext).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        busy.connect(Map.of()).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        for (int i = 0; i < 6; i++) {
            Thread.sleep(SESSION_TIMEOUT_MS / 2);
            busy.unsubscribe("none");
        }
        Assertions.assertEquals(1, idleClosed.getCount(), "an idle tab ended the session another tab was using");
        Assertions.assertNotNull(storedSession(session.id()), "the session another tab was using was removed");

        busy.shutdown();
        Assertions.assertTrue(idleClosed.await(SESSION_TIMEOUT_MS * 3, TimeUnit.MILLISECONDS), "the idle tab outlived the session once both went idle");
    }

    @Test
    public void testClosingConnectionSavesItsLastFrameForTheSharedSession() throws Exception {
        services.sessionStore = LocalSessionStore.create(vertx, "closing-sessions", 0);
        RoutingContext routingContext = sessionLoginContext();
        Session session = routingContext.session();
        services.sessionStore.put(session).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        CountDownLatch idleClosed = new CountDownLatch(1);
        EndpointConnectionHandler idle = new EndpointConnectionHandler(services, new ReplyFlowControl(services), cause -> idleClosed.countDown());
        idle.handshake(routingContext).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        idle.connect(Map.of()).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        EndpointConnectionHandler closing = new EndpointConnectionHandler(services, new ReplyFlowControl(services), cause -> { });
        closing.handshake(routingContext).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        closing.connect(Map.of()).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        long connectedAt = System.currentTimeMillis();

        // a frame no review has saved yet, and then the tab closes
        Thread.sleep(SESSION_TIMEOUT_MS * 3 / 10);
        closing.unsubscribe("none");
        long lastFrame = System.currentTimeMillis();
        Thread.sleep(SESSION_TIMEOUT_MS / 10);
        closing.shutdown();

        Thread.sleep(connectedAt + SESSION_TIMEOUT_MS + 150 - System.currentTimeMillis());
        Assertions.assertEquals(1, idleClosed.getCount(), "the session expired without the closed tab's last frame");
        Assertions.assertTrue(idleClosed.await(lastFrame + SESSION_TIMEOUT_MS * 3 - System.currentTimeMillis(), TimeUnit.MILLISECONDS),
                              "the idle tab outlived the session's timeout after the closed tab's last frame");
    }

    @Test
    public void testConnectionEndedByALogoutWritesNothingToTheSession() throws Exception {
        services.sessionStore = LocalSessionStore.create(vertx, "logout-sessions", 0);
        RoutingContext routingContext = sessionLoginContext();
        Session session = routingContext.session();
        String loginId = SessionBinding.connectedInfo(routingContext).getLoginId();
        services.sessionStore.put(session).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        CountDownLatch closed = new CountDownLatch(1);
        EndpointConnectionHandler handler = new EndpointConnectionHandler(services, new ReplyFlowControl(services), cause -> closed.countDown());
        handler.handshake(routingContext).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        handler.connect(Map.of()).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        // a frame no review has saved yet
        Thread.sleep(SESSION_TIMEOUT_MS / 5);
        handler.unsubscribe("none");
        long savedBefore = SessionBinding.lastUse(storedSession(session.id()));

        // the logout's revocation ends the connection while the logout request is still writing the session
        services.connectionRegistry.revoke(new ConnectionRevocation(ConnectionRevocationType.LOGIN, loginId));
        Assertions.assertTrue(closed.await(5, TimeUnit.SECONDS), "the logout did not end the connection");
        handler.shutdown();
        Thread.sleep(200);

        Assertions.assertEquals(savedBefore, SessionBinding.lastUse(storedSession(session.id())),
                                "the connection a logout ended wrote to the session");
    }

    @Test
    public void testNoneKeepAliveConnectionOnABrowserLoginEndsWhenItsSessionExpires() throws Exception {
        services.sessionStore = LocalSessionStore.create(vertx, "none-login-sessions", 0);
        RoutingContext routingContext = sessionLoginContext();
        Session session = routingContext.session();
        services.sessionStore.put(session).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        CountDownLatch closed = new CountDownLatch(1);
        EndpointConnectionHandler handler = new EndpointConnectionHandler(services, new ReplyFlowControl(services), cause -> closed.countDown());
        handler.handshake(routingContext).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        handler.connect(Map.of(EventConstants.SESSION_KEEP_ALIVE_HEADER, "NONE")).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        // the connection's frames keep no NONE session alive
        handler.unsubscribe("none");
        Assertions.assertTrue(closed.await(SESSION_TIMEOUT_MS * 2, TimeUnit.MILLISECONDS), "the connection outlived its login's session");
        Assertions.assertNull(storedSession(session.id()), "the expired session is still in the store");
    }

    @Test
    public void testSessionOutlivesItsTimeoutUnderAnOpenConnection() throws Exception {
        Session session = services.sessionStore.createSession(SESSION_TIMEOUT_MS);
        services.sessionStore.put(session).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        EndpointConnectionHandler handler = connect(session, Map.of(EventConstants.SESSION_KEEP_ALIVE_HEADER, "CONNECTION"));
        Thread.sleep(SESSION_TIMEOUT_MS * 5 / 2);
        Assertions.assertNotNull(storedSession(session.id()), "the session expired under an open connection");

        // the last store write happened at most one timeout before the connection closed
        handler.shutdown();
        Thread.sleep(SESSION_TIMEOUT_MS * 3 / 2);
        Assertions.assertNull(storedSession(session.id()), "the session outlived its timeout after the connection closed");
    }

    @Test
    public void testClosedConnectionFailsTheInvocationsItStillOwes() throws Exception {
        EndpointConnectionHandler handler = connect(Map.of());
        String requester = EventConstants.REPLY_DESTINATION_SCHEME + "://other:replies@kinotic.js.EventBus/replyHandler";
        deliverInvocation(handler, requester, "inv-1");

        handler.shutdown();

        ArgumentCaptor<Event<byte[]>> sent = ArgumentCaptor.forClass(Event.class);
        verify(eventBusService).send(sent.capture());
        Event<byte[]> errorReply = sent.getValue();
        Assertions.assertEquals(requester, errorReply.cri().raw());
        Assertions.assertEquals("inv-1", errorReply.metadata().get(EventConstants.CORRELATION_ID_HEADER));
        Assertions.assertTrue(new String(errorReply.data(), StandardCharsets.UTF_8).contains("RpcServiceUnavailableException"));
    }

    @Test
    public void testTerminalReplyFromTheConnectionSettlesTheInvocation() throws Exception {
        EndpointConnectionHandler handler = connect(Map.of());
        String requester = EventConstants.REPLY_DESTINATION_SCHEME + "://other:replies@kinotic.js.EventBus/replyHandler";
        deliverInvocation(handler, requester, "inv-2");

        // the service instance answers through the connection; the reply passes back on the reply scheme
        Metadata replyMetadata = Metadata.create(Map.of(EventConstants.CORRELATION_ID_HEADER, "inv-2",
                                                        EventConstants.CONTROL_HEADER, EventConstants.CONTROL_VALUE_COMPLETE));
        handler.send(Event.create(CRI.create(requester), replyMetadata, new byte[0])).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        handler.shutdown();

        // the forwarded reply is the only send; no error follows it
        ArgumentCaptor<Event<byte[]>> sent = ArgumentCaptor.forClass(Event.class);
        verify(eventBusService).send(sent.capture());
        Assertions.assertFalse(sent.getValue().metadata().contains(EventConstants.ERROR_HEADER));
    }

    @Test
    public void testRequesterGoneCancelsTheStreamOnTheConnection() throws Exception {
        Sinks.Many<ListenerStatus> requesterStatus = Sinks.many().replay().latest();
        requesterStatus.tryEmitNext(ListenerStatus.ACTIVE);
        when(eventBusService.monitorListenerStatus(any())).thenReturn(requesterStatus.asFlux());
        EndpointConnectionHandler handler = connect(Map.of());
        String requester = EventConstants.REPLY_DESTINATION_SCHEME + "://other:replies@kinotic.js.EventBus/replyHandler";
        List<Event<byte[]>> delivered = deliverInvocation(handler, requester, "inv-3");

        // a value without the completion marker is what makes the invocation a stream
        Metadata valueMetadata = Metadata.create(Map.of(EventConstants.CORRELATION_ID_HEADER, "inv-3"));
        handler.send(Event.create(CRI.create(requester), valueMetadata, new byte[0])).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        ArgumentCaptor<CRI> watched = ArgumentCaptor.forClass(CRI.class);
        verify(eventBusService).monitorListenerStatus(watched.capture());
        Assertions.assertEquals(requester, watched.getValue().raw());

        // the requester's answer is written on the connection's context, after the cancel frame
        CountDownLatch answered = new CountDownLatch(1);
        doAnswer(_ -> { answered.countDown(); return null; }).when(eventBusService).send(any());
        requesterStatus.tryEmitNext(ListenerStatus.INACTIVE);
        Assertions.assertTrue(answered.await(5, TimeUnit.SECONDS), "the requester was never answered");
        Assertions.assertEquals(2, delivered.size(), "no cancel reached the connection");
        Event<byte[]> cancel = delivered.get(1);
        Assertions.assertEquals(SERVICE_DESTINATION, cancel.cri().raw());
        Assertions.assertEquals(EventConstants.CONTROL_VALUE_CANCEL, cancel.metadata().get(EventConstants.CONTROL_HEADER));
        Assertions.assertEquals("inv-3", cancel.metadata().get(EventConstants.CORRELATION_ID_HEADER));

        // the requester is answered with the typed error, so one whose registration this node had not seen
        // yet learns the stream is over; the cancelled invocation is no longer owed, so the close adds nothing
        handler.shutdown();
        ArgumentCaptor<Event<byte[]>> sent = ArgumentCaptor.forClass(Event.class);
        verify(eventBusService, times(2)).send(sent.capture());
        Event<byte[]> answer = sent.getAllValues().get(1);
        Assertions.assertEquals(requester, answer.cri().raw());
        Assertions.assertEquals("inv-3", answer.metadata().get(EventConstants.CORRELATION_ID_HEADER));
        Assertions.assertNotNull(answer.metadata().get(EventConstants.ERROR_HEADER));
    }

    @Test
    public void testEveryReplyOfAPendingInvocationIsAllowed() throws Exception {
        when(eventBusService.monitorListenerStatus(any())).thenReturn(Flux.just(ListenerStatus.ACTIVE));
        EndpointConnectionHandler handler = connect(Map.of());
        String requester = EventConstants.REPLY_DESTINATION_SCHEME + "://other:replies@kinotic.js.EventBus/replyHandler";
        deliverInvocation(handler, requester, "inv-4");

        // two stream values, then the completion
        for (int i = 0; i < 2; i++) {
            Metadata valueMetadata = Metadata.create(Map.of(EventConstants.CORRELATION_ID_HEADER, "inv-4"));
            handler.send(Event.create(CRI.create(requester), valueMetadata, new byte[0])).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        }
        Metadata completion = Metadata.create(Map.of(EventConstants.CORRELATION_ID_HEADER, "inv-4",
                                                     EventConstants.CONTROL_HEADER, EventConstants.CONTROL_VALUE_COMPLETE));
        handler.send(Event.create(CRI.create(requester), completion, new byte[0])).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        verify(eventBusService, times(3)).send(any());

        // the invocation is over: a further reply to the requester is dropped, and the connection lives on
        Metadata late = Metadata.create(Map.of(EventConstants.CORRELATION_ID_HEADER, "inv-4"));
        Assertions.assertTrue(handler.send(Event.create(CRI.create(requester), late, new byte[0])).succeeded());
        verify(eventBusService, times(3)).send(any());
    }

    @Test
    public void testControlEventEarnsNoReplyGrant() throws Exception {
        EndpointConnectionHandler handler = connect(Map.of());
        String requester = EventConstants.REPLY_DESTINATION_SCHEME + "://other:replies@kinotic.js.EventBus/replyHandler";
        List<Event<byte[]>> delivered = new ArrayList<>();
        handler.subscribe(CRI.create("srv://app.acme-org.orders-app~OrderService#1.0.0"), "svc-1", new StompSubscriptionHandler() {
            @Override
            public void handleEvent(Event<byte[]> event) {
                delivered.add(event);
            }

            @Override
            public void handleError(Throwable throwable) {}
        });
        // a requester's cancel names a stream this connection never held; it carries a reply-to like every request
        Metadata cancel = Metadata.create(Map.of(EventConstants.REPLY_TO_HEADER, requester,
                                                 EventConstants.CORRELATION_ID_HEADER, "inv-5",
                                                 EventConstants.CONTROL_HEADER, EventConstants.CONTROL_VALUE_CANCEL));
        replyDelivery.get().handle(Event.create(CRI.create(SERVICE_DESTINATION), cancel, null));
        Assertions.assertEquals(1, delivered.size());

        // nothing is owed to that requester and the cancel granted nothing, so a reply to it goes nowhere
        Metadata reply = Metadata.create(Map.of(EventConstants.CORRELATION_ID_HEADER, "inv-5"));
        Assertions.assertTrue(handler.send(Event.create(CRI.create(requester), reply, new byte[0])).succeeded());
        verify(eventBusService, never()).send(any());
    }

    @Test
    public void testClientCancelIsPublishedToEveryInstance() throws Exception {
        EndpointConnectionHandler handler = connect(Map.of());
        String replyTo = subscribeReplies(handler);
        handler.send(request(replyTo, "inv-6")).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        Metadata metadata = Metadata.create(Map.of(EventConstants.REPLY_TO_HEADER, replyTo,
                                                   EventConstants.CORRELATION_ID_HEADER, "inv-6",
                                                   EventConstants.CONTROL_HEADER, EventConstants.CONTROL_VALUE_CANCEL));
        handler.send(Event.create(CRI.create(SERVICE_DESTINATION), metadata, null)).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        // the request went to one instance; the cancel reaches all of them and settles the lease
        verify(eventBusService, times(1)).sendWithAck(any());
        ArgumentCaptor<Event<byte[]>> published = ArgumentCaptor.forClass(Event.class);
        verify(eventBusService).publish(published.capture());
        Assertions.assertEquals(EventConstants.CONTROL_VALUE_CANCEL, published.getValue().metadata().get(EventConstants.CONTROL_HEADER));
        verify(requestLivenessWatcher).unwatch(endsWith(":inv-6"));
    }

    @Test
    public void testCancelOfARefusedRequestIsDropped() throws Exception {
        when(services.requestAuthorizer.authorize(any(), any(), any(), any()))
                .thenReturn(Future.failedFuture(new AuthorizationException("Not authorized")));
        EndpointConnectionHandler handler = connect(Map.of());
        String replyTo = subscribeReplies(handler);
        handler.send(request(replyTo, "inv-11")).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        Metadata metadata = Metadata.create(Map.of(EventConstants.REPLY_TO_HEADER, replyTo,
                                                   EventConstants.CORRELATION_ID_HEADER, "inv-11",
                                                   EventConstants.CONTROL_HEADER, EventConstants.CONTROL_VALUE_CANCEL));
        handler.send(Event.create(CRI.create(SERVICE_DESTINATION), metadata, null)).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        // the services never received the request, so they are sent no cancel of it
        verify(eventBusService, never()).sendWithAck(any());
        verify(eventBusService, never()).publish(any());
    }

    @Test
    public void testARequestAuthorizedAfterItsConnectionClosedIsNotSent() throws Exception {
        Promise<Void> authorization = Promise.promise();
        when(services.requestAuthorizer.authorize(any(), any(), any(), any())).thenReturn(authorization.future());
        EndpointConnectionHandler handler = connect(Map.of());
        String replyTo = subscribeReplies(handler);
        Future<Void> requested = handler.send(request(replyTo, "inv-10"));

        handler.shutdown();
        authorization.complete();
        requested.toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        verify(eventBusService, never()).sendWithAck(any());
    }

    @Test
    public void testClientSuppliedSenderHeaderIsDropped() throws Exception {
        EndpointConnectionHandler handler = connect(Map.of());
        String replyTo = subscribeReplies(handler);
        Event<byte[]> request = request(replyTo, "inv-7");
        request.metadata().put(EventConstants.SENDER_HEADER, "{\"id\":\"forged\"}");

        handler.send(request).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        // the caller a service sees is the connection's participant, never a header the client wrote
        ArgumentCaptor<Event<byte[]>> sent = ArgumentCaptor.forClass(Event.class);
        verify(eventBusService).sendWithAck(sent.capture());
        Assertions.assertFalse(sent.getValue().metadata().contains(EventConstants.SENDER_HEADER));
        Assertions.assertEquals(participant().getId(), sent.getValue().sender().getId());
    }

    @Test
    public void testLeasesAreQualifiedPerConnection() throws Exception {
        EndpointConnectionHandler first = connect(Map.of());
        EndpointConnectionHandler second = connect(Map.of());
        String firstReplyTo = subscribeReplies(first);
        String secondReplyTo = subscribeReplies(second);

        // two clients on one gateway using the same correlation id
        first.send(request(firstReplyTo, "dup")).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        second.send(request(secondReplyTo, "dup")).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        ArgumentCaptor<String> leases = ArgumentCaptor.forClass(String.class);
        verify(requestLivenessWatcher, times(2)).watch(leases.capture(), eq("node-2"), any());
        Assertions.assertNotEquals(leases.getAllValues().get(0), leases.getAllValues().get(1));

        // the first client's terminal reply settles its own lease only
        Metadata completion = Metadata.create(Map.of(EventConstants.CORRELATION_ID_HEADER, "dup",
                                                     EventConstants.CONTROL_HEADER, EventConstants.CONTROL_VALUE_COMPLETE));
        replyDelivery.get().handle(Event.create(CRI.create(secondReplyTo), completion, new byte[0]));
        verify(requestLivenessWatcher, times(1)).unwatch(any());
        verify(requestLivenessWatcher).unwatch(leases.getAllValues().get(1));
    }

    @Test
    public void testReusedSubscriptionIdEndsThePreviousConsumer() throws Exception {
        EndpointConnectionHandler handler = connect(Map.of());
        subscribeReplies(handler);
        subscribeReplies(handler);
        verify(replyConsumer, times(1)).unregister();
    }

    @Test
    public void testReusedSubscriptionIdIsRegisteredOnceThePreviousConsumerIsUnregistered() throws Exception {
        EndpointConnectionHandler handler = connect(Map.of());
        String replyTo = subscribeReplies(handler);
        Promise<Void> unregistration = Promise.promise();
        when(replyConsumer.unregister()).thenReturn(unregistration.future());

        Future<Void> subscribed = handler.subscribe(CRI.create(replyTo), "sub-1", new StompSubscriptionHandler() {
            @Override
            public void handleEvent(Event<byte[]> event) {}

            @Override
            public void handleError(Throwable throwable) {}
        });

        Assertions.assertFalse(subscribed.isComplete(), "the subscription completed before the previous consumer was unregistered");
        unregistration.complete();
        Assertions.assertTrue(subscribed.succeeded());
    }

    @Test
    public void testSubscriptionListensOnceItsZoneIsAdmitted() throws Exception {
        Promise<Boolean> admitted = Promise.promise();
        EndpointConnectionHandler handler = connectAdmittedBy(admitted);

        Future<Void> subscribed = subscribeService(handler);

        Assertions.assertFalse(subscribed.isComplete(), "the subscription listened before its zone was admitted");
        verify(eventBusService, never()).listen(any());
        admitted.complete(true);
        Assertions.assertTrue(subscribed.succeeded());
        verify(eventBusService).listen(any());
    }

    @Test
    public void testSubscriptionInAZoneNotAdmittedIsRefused() throws Exception {
        Promise<Boolean> admitted = Promise.promise();
        EndpointConnectionHandler handler = connectAdmittedBy(admitted);

        Future<Void> subscribed = subscribeService(handler);
        admitted.complete(false);

        Assertions.assertInstanceOf(AuthorizationException.class, subscribed.cause());
        verify(eventBusService, never()).listen(any());
    }

    @Test
    public void testSubscriptionAdmittedAfterItsConnectionEndedDoesNotListen() throws Exception {
        Promise<Boolean> admitted = Promise.promise();
        EndpointConnectionHandler handler = connectAdmittedBy(admitted);

        Future<Void> subscribed = subscribeService(handler);
        handler.shutdown();
        admitted.complete(true);

        Assertions.assertTrue(subscribed.failed());
        verify(eventBusService, never()).listen(any());
    }

    @Test
    public void testSubscriptionIdReusedAcrossSchemesEndsThePreviousConsumer() throws Exception {
        EndpointConnectionHandler handler = connect(Map.of());
        handler.subscribe(CRI.create("srv://app.acme-org.orders-app~OrderService#1.0.0"), "sub-1", new StompSubscriptionHandler() {
            @Override
            public void handleEvent(Event<byte[]> event) {}

            @Override
            public void handleError(Throwable throwable) {}
        });
        subscribeReplies(handler);
        verify(replyConsumer, times(1)).unregister();

        handler.unsubscribe("sub-1");
        verify(replyConsumer, times(2)).unregister();
    }

    @Test
    public void testUnsubscribeCompletesWithTheConsumersUnregistration() throws Exception {
        EndpointConnectionHandler handler = connect(Map.of());
        subscribeReplies(handler);
        Promise<Void> unregistration = Promise.promise();
        when(replyConsumer.unregister()).thenReturn(unregistration.future());

        Future<Void> unsubscribed = handler.unsubscribe("sub-1");

        Assertions.assertFalse(unsubscribed.isComplete(), "the unsubscribe completed before the consumer was unregistered");
        unregistration.complete();
        Assertions.assertTrue(unsubscribed.succeeded());
        Assertions.assertTrue(handler.unsubscribe("sub-1").succeeded(), "an identifier naming no subscription completes at once");
    }

    @Test
    public void testUnsubscribeWaitsForTheConsumerAReusedIdDisplaced() throws Exception {
        EndpointConnectionHandler handler = connect(Map.of());
        String replyTo = subscribeReplies(handler);
        Promise<Void> displacedUnregistration = Promise.promise();
        when(replyConsumer.unregister()).thenReturn(displacedUnregistration.future());
        // the consumer taking over the id registers and unregisters at once, so only the displaced one is pending
        EventConsumer replacement = mock(EventConsumer.class);
        when(replacement.handler(any())).thenReturn(replacement);
        when(replacement.exceptionHandler(any())).thenReturn(replacement);
        when(replacement.completion()).thenReturn(Future.succeededFuture());
        when(replacement.unregister()).thenReturn(Future.succeededFuture());
        when(eventBusService.listen(any())).thenReturn(replacement);
        handler.subscribe(CRI.create(replyTo), "sub-1", new StompSubscriptionHandler() {
            @Override
            public void handleEvent(Event<byte[]> event) {}

            @Override
            public void handleError(Throwable throwable) {}
        });

        Future<Void> unsubscribed = handler.unsubscribe("sub-1");

        Assertions.assertFalse(unsubscribed.isComplete(), "the unsubscribe completed while the displaced consumer was still registered");
        displacedUnregistration.complete();
        Assertions.assertTrue(unsubscribed.succeeded());
        verify(replacement).unregister();
    }

    @Test
    public void testConnectionKeepAliveTouchesTheSessionAtConnect() throws Exception {
        Session session = services.sessionStore.createSession(SESSION_TIMEOUT_MS * 10);
        services.sessionStore.put(session).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        long storedBefore = storedSession(session.id()).lastAccessed();
        Thread.sleep(20);

        connect(session, Map.of(EventConstants.SESSION_KEEP_ALIVE_HEADER, "CONNECTION"));
        long deadline = System.currentTimeMillis() + 5000;
        while (storedSession(session.id()).lastAccessed() == storedBefore && System.currentTimeMillis() < deadline) {
            Thread.sleep(50);
        }
        Assertions.assertTrue(storedSession(session.id()).lastAccessed() > storedBefore, "the connect never reached the store");
    }

    @Test
    public void testSessionDeletedFromTheStoreIsNotRecreatedByTheTouch() throws Exception {
        Session session = services.sessionStore.createSession(SESSION_TIMEOUT_MS);
        services.sessionStore.put(session).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        EndpointConnectionHandler handler = connect(session, Map.of());
        long connectedAt = System.currentTimeMillis();
        // connect() saved the session; let that write land before the delete
        Thread.sleep(SESSION_TIMEOUT_MS * 3 / 10);

        // a logout deletes the session; a frame since then gives the next review activity to save, and that review,
        // due a quarter-timeout before the expiry the connect set, must not put the session back
        services.sessionStore.delete(session.id()).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        handler.unsubscribe("none");
        Thread.sleep(connectedAt + SESSION_TIMEOUT_MS * 9 / 10 - System.currentTimeMillis());
        Assertions.assertNull(storedSession(session.id()), "the review re-created a deleted session");
    }

    @Test
    public void testNoneKeepAliveSessionEndsWithTheConnection() throws Exception {
        Session session = services.sessionStore.createSession(SESSION_TIMEOUT_MS * 10);
        services.sessionStore.put(session).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        EndpointConnectionHandler handler = connect(session, Map.of(EventConstants.SESSION_KEEP_ALIVE_HEADER, "NONE"));
        Assertions.assertNotNull(storedSession(session.id()));

        // a network close, not a DISCONNECT frame: the session must not outlive the connection either way
        handler.shutdown();
        long deadline = System.currentTimeMillis() + 5000;
        while (storedSession(session.id()) != null && System.currentTimeMillis() < deadline) {
            Thread.sleep(50);
        }
        Assertions.assertNull(storedSession(session.id()), "a NONE session survived its connection");
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testSuspendableStreamIsSuspendedUntilItsClientCatchesUp() throws Exception {
        EndpointConnectionHandler handler = connect(Map.of());
        List<Promise<Void>> writes = new ArrayList<>();
        List<Event<byte[]>> delivered = new ArrayList<>();
        String replyTo = subscribeSlowReplies(handler, writes, delivered);
        handler.send(request(replyTo, "corr-s")).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        // the first value declares the stream suspendable and leaves the client 2 MiB behind
        deliverStreamValue(replyTo, "corr-s", 2 * MIB, true);
        verify(eventBusService, never()).publish(any());

        deliverStreamValue(replyTo, "corr-s", 1024, false);
        ArgumentCaptor<Event<byte[]>> published = ArgumentCaptor.forClass(Event.class);
        verify(eventBusService).publish(published.capture());
        assertStreamControl(published.getValue(), "corr-s", EventConstants.CONTROL_VALUE_SUSPEND);
        // values in flight when the suspend went out still reach the client
        Assertions.assertEquals(2, delivered.size());

        // the socket sends what the client was behind on
        writes.forEach(Promise::complete);
        verify(eventBusService, times(2)).publish(published.capture());
        assertStreamControl(published.getValue(), "corr-s", EventConstants.CONTROL_VALUE_RESUME);
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testStreamThatCannotBeSuspendedIsCancelledPastTheCap() throws Exception {
        EndpointConnectionHandler handler = connect(Map.of());
        List<Promise<Void>> writes = new ArrayList<>();
        List<Event<byte[]>> delivered = new ArrayList<>();
        String replyTo = subscribeSlowReplies(handler, writes, delivered);
        handler.send(request(replyTo, "corr-u")).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        // a producer that ignores suspend, such as a TS service, declares nothing and is never sent one
        deliverStreamValue(replyTo, "corr-u", 2 * MIB, false);
        deliverStreamValue(replyTo, "corr-u", 31 * MIB, false);
        Assertions.assertEquals(2, delivered.size());
        verify(eventBusService, never()).publish(any());
        verify(eventBusService, never()).send(any());

        // the client is now 33 MiB behind, past the 32 MiB cap
        deliverStreamValue(replyTo, "corr-u", 1024, false);
        Assertions.assertEquals(2, delivered.size(), "a value past the cap reached the client");
        ArgumentCaptor<Event<byte[]>> published = ArgumentCaptor.forClass(Event.class);
        verify(eventBusService).publish(published.capture());
        assertStreamControl(published.getValue(), "corr-u", EventConstants.CONTROL_VALUE_CANCEL);
        ArgumentCaptor<Event<byte[]>> sent = ArgumentCaptor.forClass(Event.class);
        verify(eventBusService).send(sent.capture());
        Assertions.assertEquals(replyTo, sent.getValue().cri().raw());
        Assertions.assertEquals("corr-u", sent.getValue().metadata().get(EventConstants.CORRELATION_ID_HEADER));
        Assertions.assertTrue(new String(sent.getValue().data(), StandardCharsets.UTF_8).contains("RpcStreamOverflowException"));
        verify(requestLivenessWatcher).unwatch(endsWith(":corr-u"));

        // values the stream had in flight when it was cancelled never reach the client
        deliverStreamValue(replyTo, "corr-u", 10 * MIB, false);
        Assertions.assertEquals(2, delivered.size(), "a value of the cancelled stream reached the client");

        // the error the gateway answered with comes back on the client's reply destination and reaches it
        replyDelivery.get().handle(sent.getValue());
        Assertions.assertEquals(3, delivered.size(), "the overflow error never reached the client");
        Assertions.assertTrue(delivered.getLast().metadata().contains(EventConstants.ERROR_HEADER));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testBacklogOfOtherStreamsDoesNotCancelAStream() throws Exception {
        EndpointConnectionHandler handler = connect(Map.of());
        List<Promise<Void>> writes = new ArrayList<>();
        List<Event<byte[]>> delivered = new ArrayList<>();
        String replyTo = subscribeSlowReplies(handler, writes, delivered);
        handler.send(request(replyTo, "corr-big")).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        handler.send(request(replyTo, "corr-small")).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        // a suspendable stream puts the client 40 MiB behind
        deliverStreamValue(replyTo, "corr-big", 40 * MIB, true);
        // a stream that cannot be suspended has sent little of that backlog itself, so it keeps going
        deliverStreamValue(replyTo, "corr-small", 1024, false);
        deliverStreamValue(replyTo, "corr-small", 1024, false);

        Assertions.assertEquals(3, delivered.size());
        verify(eventBusService, never()).send(any());
        ArgumentCaptor<Event<byte[]>> published = ArgumentCaptor.forClass(Event.class);
        verify(eventBusService, never()).publish(published.capture());
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testOnlyTheFirstValueDeclaresAStreamSuspendable() throws Exception {
        EndpointConnectionHandler handler = connect(Map.of());
        List<Promise<Void>> writes = new ArrayList<>();
        List<Event<byte[]>> delivered = new ArrayList<>();
        String replyTo = subscribeSlowReplies(handler, writes, delivered);
        handler.send(request(replyTo, "corr-f")).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        // the first value declares nothing, so a later declaration cannot make the stream suspendable
        deliverStreamValue(replyTo, "corr-f", 2 * MIB, false);
        deliverStreamValue(replyTo, "corr-f", 31 * MIB, true);
        deliverStreamValue(replyTo, "corr-f", 1024, true);

        ArgumentCaptor<Event<byte[]>> published = ArgumentCaptor.forClass(Event.class);
        verify(eventBusService).publish(published.capture());
        assertStreamControl(published.getValue(), "corr-f", EventConstants.CONTROL_VALUE_CANCEL);
        Assertions.assertEquals(2, delivered.size());
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testSuspendableStreamThatKeepsSendingIsTreatedAsUnsuspendable() throws Exception {
        EndpointConnectionHandler handler = connect(Map.of());
        List<Promise<Void>> writes = new ArrayList<>();
        List<Event<byte[]>> delivered = new ArrayList<>();
        String replyTo = subscribeSlowReplies(handler, writes, delivered);
        handler.send(request(replyTo, "corr-m")).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);

        deliverStreamValue(replyTo, "corr-m", 2 * MIB, true);
        deliverStreamValue(replyTo, "corr-m", 1024, false);
        ArgumentCaptor<Event<byte[]>> published = ArgumentCaptor.forClass(Event.class);
        verify(eventBusService).publish(published.capture());
        assertStreamControl(published.getValue(), "corr-m", EventConstants.CONTROL_VALUE_SUSPEND);

        // past the grace period a value still arrives: the stream is resumed and treated as unsuspendable
        Thread.sleep(5_100);
        deliverStreamValue(replyTo, "corr-m", 33 * MIB, false);
        verify(eventBusService, times(2)).publish(published.capture());
        assertStreamControl(published.getValue(), "corr-m", EventConstants.CONTROL_VALUE_RESUME);

        // so the cap applies to it
        deliverStreamValue(replyTo, "corr-m", 1024, false);
        verify(eventBusService, times(3)).publish(published.capture());
        assertStreamControl(published.getValue(), "corr-m", EventConstants.CONTROL_VALUE_CANCEL);
        Assertions.assertEquals(3, delivered.size());
    }

    // Subscribes the connection's reply destination with a handler standing in for a socket that sends nothing
    // until the test completes the writes it records; returns the reply destination's CRI
    private String subscribeSlowReplies(EndpointConnectionHandler handler,
                                        List<Promise<Void>> writes,
                                        List<Event<byte[]>> delivered) throws Exception {
        String replyTo = EventConstants.REPLY_DESTINATION_SCHEME + "://" + replyToId(handler) + ":replies@kinotic.js.EventBus/replyHandler";
        handler.subscribe(CRI.create(replyTo), "sub-1", new StompSubscriptionHandler() {
            @Override
            public void handleEvent(Event<byte[]> event) {
                delivered.add(event);
                Promise<Void> write = Promise.promise();
                writes.add(write);
                replyFlowControl.written(write.future(), event.data().length, event.metadata().get(EventConstants.CORRELATION_ID_HEADER));
            }

            @Override
            public void handleError(Throwable throwable) {}
        });
        return replyTo;
    }

    // the value names another organization's service as its origin, which the gateway must never send control events to
    private void deliverStreamValue(String replyTo, String correlationId, int size, boolean declaresSuspendable) {
        Metadata metadata = Metadata.create(Map.of(EventConstants.CORRELATION_ID_HEADER, correlationId,
                                                   EventConstants.ORIGIN_CRI_HEADER, "srv://app.other-org.victim-app~VictimService/watch#1.0.0"));
        if (declaresSuspendable) {
            metadata.put(EventConstants.SUSPENDABLE_HEADER, "true");
        }
        replyDelivery.get().handle(Event.create(CRI.create(replyTo), metadata, new byte[size]));
    }

    private static void assertStreamControl(Event<byte[]> event, String correlationId, String control) {
        Assertions.assertEquals(SERVICE_DESTINATION, event.cri().raw());
        Assertions.assertEquals(correlationId, event.metadata().get(EventConstants.CORRELATION_ID_HEADER));
        Assertions.assertEquals(control, event.metadata().get(EventConstants.CONTROL_HEADER));
    }

    // Subscribes the connection to a service address it publishes and delivers one invocation to it; returns
    // everything the subscription delivers to the connection, the invocation first
    private List<Event<byte[]>> deliverInvocation(EndpointConnectionHandler handler, String replyTo, String correlationId) {
        List<Event<byte[]>> delivered = new ArrayList<>();
        handler.subscribe(CRI.create("srv://app.acme-org.orders-app~OrderService#1.0.0"), "svc-1", new StompSubscriptionHandler() {
            @Override
            public void handleEvent(Event<byte[]> event) {
                delivered.add(event);
            }

            @Override
            public void handleError(Throwable throwable) {}
        });
        Metadata metadata = Metadata.create(Map.of(EventConstants.REPLY_TO_HEADER, replyTo,
                                                   EventConstants.CORRELATION_ID_HEADER, correlationId));
        replyDelivery.get().handle(Event.create(CRI.create(SERVICE_DESTINATION), metadata, new byte[0]));
        return delivered;
    }

    // a connection whose participant subscribes in the application zone once the promise admits it
    private EndpointConnectionHandler connectAdmittedBy(Promise<Boolean> admitted) throws Exception {
        services.stompAuthorizerFactory = new StompAuthorizerFactory(ZonePartitioningService.everyZone("test"),
                                                                    participant -> ZoneRules.of(Set.of(APP_ZONE), Set.of(APP_ZONE))
                                                                                             .subscribingWhere(zone -> admitted.future()));
        return connect(Map.of());
    }

    private static Future<Void> subscribeService(EndpointConnectionHandler handler) {
        return handler.subscribe(CRI.create("srv://app.acme-org.orders-app~OrderService#1.0.0"), "svc-1", new StompSubscriptionHandler() {
            @Override
            public void handleEvent(Event<byte[]> event) {}

            @Override
            public void handleError(Throwable throwable) {}
        });
    }

    private EndpointConnectionHandler connect(Map<String, String> connectHeaders) throws Exception {
        return connect(services.sessionStore.createSession(SESSION_TIMEOUT_MS), connectHeaders);
    }

    private EndpointConnectionHandler connect(Session session, Map<String, String> connectHeaders) throws Exception {
        HttpServerRequest request = mock(HttpServerRequest.class);
        when(request.headers()).thenReturn(MultiMap.caseInsensitiveMultiMap());
        RoutingContext routingContext = mock(RoutingContext.class);
        when(routingContext.session()).thenReturn(session);
        when(routingContext.request()).thenReturn(request);

        replyFlowControl = new ReplyFlowControl(services);
        EndpointConnectionHandler handler = new EndpointConnectionHandler(services, replyFlowControl, cause -> { });
        handler.handshake(routingContext).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        handler.connect(connectHeaders).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        return handler;
    }

    // An upgrade from a page whose session holds a login for it: bound the way a sign-in binds it, and resolved
    // for the request by the handler the gateway mounts behind its session handler
    private RoutingContext sessionLoginContext() {
        HttpServerRequest request = mock(HttpServerRequest.class);
        when(request.headers()).thenReturn(MultiMap.caseInsensitiveMultiMap());
        when(request.authority()).thenReturn(HostAndPort.create("api.test", 443));
        Cookie sessionCookie = mock(Cookie.class);
        when(request.getCookie(SESSION_COOKIE)).thenReturn(sessionCookie);
        RoutingContext routingContext = mock(RoutingContext.class);
        when(routingContext.session()).thenReturn(services.sessionStore.createSession(SESSION_TIMEOUT_MS));
        when(routingContext.request()).thenReturn(request);
        // what a handler puts in the context, a later one gets
        Map<String, Object> contextData = new HashMap<>();
        when(routingContext.put(anyString(), any())).thenAnswer(invocation -> {
            contextData.put(invocation.getArgument(0), invocation.getArgument(1));
            return routingContext;
        });
        when(routingContext.get(anyString())).thenAnswer(invocation -> contextData.get(invocation.<String>getArgument(0)));
        when(routingContext.remove(anyString())).thenAnswer(invocation -> contextData.remove(invocation.<String>getArgument(0)));
        TestParticipant participant = participant();
        ConnectedInfo login = new ConnectedInfo();
        login.setParticipant(participant);
        SessionBinding.bind(routingContext, SessionBinding.origin(routingContext), login);
        when(services.securityService.reauthenticate(any())).thenReturn(Future.succeededFuture(participant));
        SessionHandler sessionHandler = mock(SessionHandler.class);
        when(sessionHandler.flush(any(), anyBoolean())).thenReturn(Future.succeededFuture());
        SessionBinding.handler(sessionHandler, SESSION_COOKIE, services.securityService).handle(routingContext);
        return routingContext;
    }

    // Subscribes the connection's reply destination and returns its CRI; requests carry it as reply-to
    private String subscribeReplies(EndpointConnectionHandler handler) throws Exception {
        String replyTo = EventConstants.REPLY_DESTINATION_SCHEME + "://" + replyToId(handler) + ":replies@kinotic.js.EventBus/replyHandler";
        handler.subscribe(CRI.create(replyTo), "sub-1", new StompSubscriptionHandler() {
            @Override
            public void handleEvent(Event<byte[]> event) {}

            @Override
            public void handleError(Throwable throwable) {}
        });
        return replyTo;
    }

    private String replyToId(EndpointConnectionHandler handler) throws Exception {
        // connect() answers the CONNECT frame with the connected info, whose replyToId scopes every reply destination
        Map<String, String> connected = handler.connect(Map.of()).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        return services.jsonMapper.readTree(connected.get(EventConstants.CONNECTED_INFO_HEADER)).get("replyToId").asString();
    }

    private Event<byte[]> request(String replyTo, String correlationId) {
        when(eventBusService.sendWithAck(any())).thenReturn(Future.succeededFuture("node-2"));
        Metadata metadata = Metadata.create(Map.of(EventConstants.REPLY_TO_HEADER, replyTo,
                                                   EventConstants.CORRELATION_ID_HEADER, correlationId));
        return Event.create(CRI.create(SERVICE_DESTINATION), metadata, new byte[0]);
    }

    private Session storedSession(String id) throws Exception {
        return services.sessionStore.get(id).toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
    }

    // The participant may both call and publish services in APP_ZONE
    private static TestParticipant participant() {
        return new TestParticipant("org-user");
    }
}
