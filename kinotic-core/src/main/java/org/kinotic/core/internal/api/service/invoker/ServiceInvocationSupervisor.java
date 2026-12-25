package org.kinotic.core.internal.api.service.invoker;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanBuilder;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import io.opentelemetry.context.propagation.TextMapPropagator;
import io.vertx.core.Context;
import io.vertx.core.Future;
import io.vertx.core.Promise;
import io.vertx.core.Vertx;
import org.apache.commons.lang3.Validate;
import org.jspecify.annotations.NonNull;
import org.kinotic.core.api.annotations.ScopeOptional;
import org.kinotic.core.api.event.*;
import org.kinotic.core.api.exceptions.RpcInvocationException;
import org.kinotic.core.api.exceptions.RpcMissingMethodException;
import org.kinotic.core.api.exceptions.RpcServiceUnavailableException;
import org.kinotic.core.api.security.Participant;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.core.api.security.ParticipantTelemetryAttributes;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.core.api.service.ServiceDescriptor;
import org.kinotic.core.api.service.FunctionDescriptor;
import org.kinotic.core.api.service.FunctionInstanceProvider;
import org.kinotic.core.internal.api.service.ExceptionConverter;
import org.kinotic.core.internal.utils.EventUtil;
import org.kinotic.core.internal.utils.TelemetryUtil;
import org.reactivestreams.Publisher;
import org.reactivestreams.Subscriber;
import org.reactivestreams.Subscription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.ReactiveAdapter;
import org.springframework.core.ReactiveAdapterRegistry;
import org.springframework.core.annotation.AnnotationUtils;
import reactor.core.publisher.BaseSubscriber;
import reactor.core.publisher.Flux;
import reactor.core.publisher.SignalType;

import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Class handles invoking services that are published to Kinotic.
 *
 *
 * Created by Navid Mitchell on 2019-03-20.
 */
public class ServiceInvocationSupervisor {

    private static final Logger log = LoggerFactory.getLogger(ServiceInvocationSupervisor.class);

    private static final String INSTRUMENTATION_NAME = "org.kinotic.core.service-invoker";

    // Upper bound on how long stop() waits for the invocations in flight to reply before returning
    private static final long DRAIN_TIMEOUT_MS = 30_000;

    private final AtomicBoolean active = new AtomicBoolean(false);
    private final ConcurrentHashMap<String, StreamSubscriber> activeStreamingResults = new ConcurrentHashMap<>();
    // Invocations accepted and not yet replied to: the synchronous handler runs plus the single-value
    // reactive results still pending. Streams are tracked in activeStreamingResults instead.
    private final AtomicInteger inFlight = new AtomicInteger();
    private volatile Promise<Void> drained;
    private final ArgumentResolver argumentResolver;
    private final EventBusService eventBusService;
    private final ExceptionConverter exceptionConverter;
    private final Map<String, HandlerMethod> methodMap;
    private final Set<String> scopeOptionalMethodIds;
    private final SecurityContext securityContext;
    private final ReactiveAdapterRegistry reactiveAdapterRegistry;
    private final ReturnValueConverter returnValueConverter;
    private final ServiceDescriptor serviceDescriptor;
    private final TextMapPropagator propagator;
    private final TraceLogFilter traceLogFilter;
    private final ParticipantTelemetryAttributes participantTelemetryAttributes;
    private final Tracer tracer;
    private final Vertx vertx;


    // Consumer for the address the service is addressable by
    private EventConsumer methodInvocationEventConsumer;

    // Present only for a scoped service with ScopeOptional methods: the shared unscoped
    // address every instance listens on for the methods any instance can answer
    private EventConsumer unscopedInvocationEventConsumer;


    public ServiceInvocationSupervisor(ServiceDescriptor serviceDescriptor,
                                       FunctionInstanceProvider instanceProvider,
                                       ArgumentResolver argumentResolver,
                                       ReturnValueConverter returnValueConverter,
                                       ExceptionConverter exceptionConverter,
                                       EventBusService eventBusService,
                                       ReactiveAdapterRegistry reactiveAdapterRegistry,
                                       Vertx vertx,
                                       SecurityContext securityContext,
                                       OpenTelemetry openTelemetry,
                                       ParticipantTelemetryAttributes participantTelemetryAttributes,
                                       TraceLogFilter traceLogFilter) {

        Validate.notNull(serviceDescriptor, "ServiceDescriptor must not be null");
        Validate.notNull(instanceProvider, "FunctionInstanceProvider must not be null");
        Validate.notNull(argumentResolver, "argumentResolver must not be null");
        Validate.notNull(returnValueConverter, "returnValueConverter must not be null");
        Validate.notNull(exceptionConverter, "exceptionConverter must not be null");
        Validate.notNull(eventBusService, "eventBusService must not be null");
        Validate.notNull(reactiveAdapterRegistry, "reactiveAdapterRegistry must not be null");
        Validate.notNull(vertx, "vertx must not be null");
        Validate.notNull(securityContext, "securityContext must not be null");
        Validate.notNull(openTelemetry, "openTelemetry must not be null");
        Validate.notNull(participantTelemetryAttributes, "participantTelemetryAttributes must not be null");
        Validate.notNull(traceLogFilter, "traceLogFilter must not be null");

        this.serviceDescriptor = serviceDescriptor;
        this.argumentResolver = argumentResolver;
        this.returnValueConverter = returnValueConverter;
        this.exceptionConverter = exceptionConverter;
        this.eventBusService = eventBusService;
        this.securityContext = securityContext;
        this.reactiveAdapterRegistry = reactiveAdapterRegistry;
        this.vertx = vertx;
        this.traceLogFilter = traceLogFilter;
        this.participantTelemetryAttributes = participantTelemetryAttributes;
        this.tracer = openTelemetry.getTracer(INSTRUMENTATION_NAME);
        this.propagator = openTelemetry.getPropagators().getTextMapPropagator();

        this.methodMap = buildMethodMap(serviceDescriptor, instanceProvider);
        this.scopeOptionalMethodIds = buildScopeOptionalMethodIds(serviceDescriptor);
    }

    public boolean isActive(){
        return active.get();
    }

    /**
     * Starts this {@link ServiceInvocationSupervisor}
     * @return a Future that will succeed on Start and fail on an error
     */
    public Future<Void> start(){
        if(active.compareAndSet(false, true)){
            // begin listening on the event bus for service invocation requests
            methodInvocationEventConsumer = listenAt(serviceDescriptor.serviceIdentifier().cri());

            Future<Void> ret = methodInvocationEventConsumer.completion();
            // a scoped service with ScopeOptional methods also joins the shared unscoped
            // address, where any instance may answer the methods that opted in
            if(serviceDescriptor.serviceIdentifier().scope() != null && !scopeOptionalMethodIds.isEmpty()){
                unscopedInvocationEventConsumer = listenAt(serviceDescriptor.serviceIdentifier().unscopedCri());
                ret = Future.all(ret, unscopedInvocationEventConsumer.completion()).mapEmpty();
            }
            return ret;
        }else{
            return Future.failedFuture(new IllegalStateException("Service already started"));
        }
    }

    private EventConsumer listenAt(CRI cri){
        EventConsumer consumer = eventBusService.listen(cri);
        // Runs on the delivery's context: a handler that is slow hands off inside itself and returns a
        // Future, the same contract Vert.x sets for an event loop
        consumer.handler(event -> {
                    enterInFlight();
                    try {
                        processEvent(event);
                    } finally {
                        leaveInFlight();
                    }
                })
                .exceptionHandler(throwable -> log.error("Event listener error", throwable))
                // Vert.x invokes the end handler on every unregistration, including the one stop() performs.
                // stop() clears active before unregistering, so a successful CAS here means something other
                // than stop() unregistered the consumer and this supervisor is no longer fully serving
                // invocations - losing either of its addresses makes it inactive
                .endHandler(_ -> {
                    if(active.compareAndSet(true, false)){
                        log.warn("Event listener for {} was unregistered without a call to stop(), supervisor is now inactive",
                                 cri);
                    }
                });
        return consumer;
    }

    /**
     * Stops this {@link ServiceInvocationSupervisor}: no further invocations are accepted, every stream in
     * progress ends with an {@link RpcServiceUnavailableException} for its caller, and the invocations
     * already running reply before the returned future completes, up to a bounded wait.
     * @return a Future that will succeed on Stop and fail on an error
     */
    public Future<Void> stop(){
        if (active.compareAndSet(true, false)) {
            Future<Void> unregistered = methodInvocationEventConsumer.unregister();
            if(unscopedInvocationEventConsumer != null){
                unregistered = Future.all(unregistered, unscopedInvocationEventConsumer.unregister()).mapEmpty();
            }

            String serviceName = serviceDescriptor.serviceIdentifier().qualifiedName();
            failActiveStreams(serviceName);

            Promise<Void> drainedPromise = Promise.promise();
            drained = drainedPromise;
            if(inFlight.get() == 0){
                drainedPromise.tryComplete();
            }
            long timer = vertx.setTimer(DRAIN_TIMEOUT_MS, _ -> {
                if(drainedPromise.tryComplete()){
                    log.warn("Service {} stopped with {} invocations still in flight after {} ms", serviceName, inFlight.get(), DRAIN_TIMEOUT_MS);
                }
            });
            return Future.all(unregistered, drainedPromise.future())
                         .<Void>mapEmpty()
                         .andThen(_ -> {
                             vertx.cancelTimer(timer);
                             // an invocation that was draining may have started a stream since the first pass
                             failActiveStreams(serviceName);
                         });
        }else{
            return Future.failedFuture(new IllegalStateException("Service already stopped"));
        }
    }

    // A stream's caller is still listening, so it gets a terminal error rather than a silent cancel
    private void failActiveStreams(String serviceName){
        for(StreamSubscriber streamSubscriber : activeStreamingResults.values()){
            streamSubscriber.fail(new RpcServiceUnavailableException("Service " + serviceName + " stopped while producing the stream"));
        }
    }

    private void enterInFlight(){
        inFlight.incrementAndGet();
    }

    // The last invocation out completes the drain stop() is waiting on; before stop() there is no promise
    private void leaveInFlight(){
        if(inFlight.decrementAndGet() == 0){
            Promise<Void> drainedPromise = drained;
            if(drainedPromise != null){
                drainedPromise.tryComplete();
            }
        }
    }

    private Map<String, HandlerMethod> buildMethodMap(ServiceDescriptor serviceDescriptor,
                                                      FunctionInstanceProvider instanceProvider) {
        final HashMap<String, HandlerMethod> ret = new HashMap<>();

        for(FunctionDescriptor functionDescriptor : serviceDescriptor.functions()){
            Object instance = instanceProvider.provideInstance(functionDescriptor);
            Method specificMethod = AopUtils.selectInvocableMethod(functionDescriptor.invocationMethod(), instance.getClass());

            // add a / since uri paths contain this
            String methodName = "/" + specificMethod.getName();

            if(ret.containsKey(methodName)){
                throw new IllegalArgumentException("Multiple FunctionDescriptors provided with the name " + specificMethod.getName());
            }else{
                HandlerMethod handlerMethod = new HandlerMethod(instance, specificMethod);
                ret.put(methodName,  handlerMethod);
            }
        }
        return ret;
    }

    /**
     * The method ids the shared unscoped address may invoke: those the published interface
     * annotated {@link ScopeOptional}, keyed like {@link #methodMap}.
     */
    private Set<String> buildScopeOptionalMethodIds(ServiceDescriptor serviceDescriptor) {
        final Set<String> ret = new HashSet<>();
        for(FunctionDescriptor functionDescriptor : serviceDescriptor.functions()){
            if(AnnotationUtils.findAnnotation(functionDescriptor.invocationMethod(), ScopeOptional.class) != null){
                ret.add("/" + functionDescriptor.invocationMethod().getName());
            }
        }
        return ret;
    }

    private void convertAndSend(Metadata incomingMetadata, HandlerMethod handlerMethod, Object result) {
        convertAndSend(incomingMetadata, handlerMethod, result, Map.of(), true);
    }

    private void convertAndSend(Metadata incomingMetadata, HandlerMethod handlerMethod, Object result, Map<String, String> replyHeaders, boolean terminal) {
        try {
            Event<byte[]> resultEvent = returnValueConverter.convert(incomingMetadata,
                                                                     handlerMethod.getReturnType(),
                                                                     result);
            replyHeaders.forEach(resultEvent.metadata()::put);
            // A single-value reply is the end of its request, so it carries the completion marker itself.
            // This lets any hop holding per-request state (client, gateway) release it on this one event
            // without knowing the invoked method's shape. Stream values stay unmarked; their completion
            // is the separate event sendCompletionEvent sends.
            if (terminal) {
                resultEvent.metadata().put(EventConstants.CONTROL_HEADER, EventConstants.CONTROL_VALUE_COMPLETE);
            }
            eventBusService.send(resultEvent);
        } catch (Exception e) {
            if(log.isDebugEnabled()){
                log.debug("Exception occurred sending response", e);
            }
            throw e;
        }
    }

    private void handleException(Metadata incomingMetadata, Throwable e) {
        try {
            Event<byte[]> convertedEvent = exceptionConverter.convert(incomingMetadata, e);
            eventBusService.send(convertedEvent);
        } catch (Exception ex) {
            log.error("Error occurred when calling exception converter for {}", e.toString(), ex);
        }
    }

    private void processControlPlaneRequest(Event<byte[]> incomingEvent){
        // All control plane requests require a CORRELATION_ID_HEADER to know what long-running request is being referenced
        String correlationId = incomingEvent.metadata().get(EventConstants.CORRELATION_ID_HEADER);
        Validate.notNull(correlationId, "Streaming control plain messages require a CORRELATION_ID_HEADER to be set");

        // outside the map's lock: a cancel ends the stream, whose hookFinally removes this entry
        StreamSubscriber streamSubscriber = activeStreamingResults.get(correlationId);
        if(streamSubscriber != null){
            streamSubscriber.processControlEvent(incomingEvent);
        }
    }

    private void processEvent(Event<byte[]> incomingEvent){
        boolean isControl = incomingEvent.metadata().contains(EventConstants.CONTROL_HEADER);

        if(log.isTraceEnabled() && !traceLogFilter.isExcluded(incomingEvent)){
            log.trace("Service {} requested for {}", isControl ? "Control" : "Invocation", incomingEvent.cri());
        }

        if(exceptionConverter.supports(incomingEvent.metadata())) {
            try {

                // Ensure all headers needed after processing are available
                Validate.isTrue(incomingEvent.cri().hasPath(), "The methodId must not be blank");

                // See if we are dealing with a control plane message or a regular invocation request
                if(isControl){
                    processControlPlaneRequest(incomingEvent);
                }else{
                    if(validateReplyTo(incomingEvent)){
                        processInvocationRequest(incomingEvent);
                    }else{
                        log.error("ReplyTo header is missing or invalid incoming message will be ignored\n{}", EventUtil.toString(
                                incomingEvent,
                                true));
                    }
                }


            } catch (Throwable e) {
                log.debug("Exception occurred processing service request\n{}", EventUtil.toString(incomingEvent, true), e);
                handleException(incomingEvent.metadata(), e);
            }
        }else{ // no exception converter found we will not execute message since we can not deal with an exception
            log.error("No exception converter found incoming message will be ignored");
        }
    }

    private void processInvocationRequest(Event<byte[]> incomingEvent) {

        // Ensure there is an argument resolver that can handle the incoming data
        if (argumentResolver.supports(incomingEvent)) {

                // Resolve arguments based on handler method and incoming data
                HandlerMethod handlerMethod = methodMap.get(incomingEvent.cri().path());
                if(handlerMethod == null){
                    throw new RpcMissingMethodException("No method could be resolved for methodId " + incomingEvent.cri().path());
                }

                // A scoped service answers on the shared unscoped address only for methods that
                // declared themselves instance-independent: an instance-affine method invoked
                // without a scope would execute on whichever instance received it, so it fails
                // loud instead
                if(serviceDescriptor.serviceIdentifier().scope() != null
                        && !incomingEvent.cri().hasScope()
                        && !scopeOptionalMethodIds.contains(incomingEvent.cri().path())){
                    throw new RpcInvocationException("Method " + incomingEvent.cri().path()
                            + " of " + serviceDescriptor.serviceIdentifier().qualifiedName()
                            + " requires a scoped invocation naming the service instance");
                }

                if (!returnValueConverter.supports(incomingEvent.metadata(),
                                                   handlerMethod.getReturnType())) {
                    throw new IllegalStateException("No compatible ReturnValueConverter found");
                }

                // Inject the Participant into the Vert.x context so service methods can access it via context.getLocal()
                Participant participant = incomingEvent.sender();
                if (participant != null) {
                    Context context = Vertx.currentContext();
                    if (context != null) {
                        securityContext.setParticipant(context, participant);
                    }
                }

                Span span = startInvocationSpan(incomingEvent);
                // Making the span current is what nests everything the service method touches —
                // Elasticsearch calls, outbound HTTP, @WithSpan methods — underneath this invocation.
                try (Scope ignored = span.makeCurrent()) {

                    Object[] arguments = argumentResolver.resolveArguments(incomingEvent, handlerMethod);

                    if(log.isTraceEnabled() && !traceLogFilter.isExcluded(incomingEvent)){
                        log.trace(handlerMethod.formatInvokeMessage("Invoking ", arguments));
                    }

                    // separate try catch since we do not want to log invocation errors
                    Object result = null;
                    boolean error = false;
                    try {
                        // Invoke the method and then handle the result
                        result = handlerMethod.invoke(arguments);
                    } catch (Throwable e) {
                        // Throwable, so an Error thrown by the service method also reaches the caller as an error reply
                        error = true;
                        failSpan(span, e);
                        handleException(incomingEvent.metadata(), e);
                    }

                    if (!error) {
                        // A reactive result is still in flight here, so the span ends with the result
                        // rather than with this method.
                        processMethodInvocationResult(incomingEvent, handlerMethod, result, span);
                    }

                } catch (Throwable e) {
                    failSpan(span, e);
                    throw e;
                }

        } else {
            throw new IllegalStateException("No compatible ArgumentResolver found");
        }
    }

    private void processMethodInvocationResult(Event<byte[]> incomingEvent, HandlerMethod handlerMethod, Object result, Span span){

        Metadata incomingMetadata = incomingEvent.metadata();

        // Check if result is reactive if so we only complete once result is complete
        ReactiveAdapter reactiveAdapter = reactiveAdapterRegistry.getAdapter(null, result);
        if(reactiveAdapter == null){

            convertAndSend(incomingMetadata, handlerMethod, result);
            span.end();

        }else{

            if(!reactiveAdapter.isMultiValue()){

                Publisher<?> publisher = reactiveAdapter.toPublisher(result);
                // the reply is produced after this call returns, so the invocation stays in flight until then
                enterInFlight();
                SingleValueSubscriber subscriber = new SingleValueSubscriber(incomingMetadata, handlerMethod, incomingEvent, span);
                try {
                    publisher.subscribe(subscriber);
                } catch (Throwable e) {
                    // Reactor rethrows a fatal Error from subscribe before any terminal signal, so the invocation
                    // leaves the in-flight count here, and processEvent sends the error reply
                    subscriber.finish();
                    throw e;
                }

            }else{

                // All long-running results require a CORRELATION_ID_HEADER to be able to coordinate with the requester
                if(!incomingEvent.metadata().contains(EventConstants.CORRELATION_ID_HEADER)){
                    throw new IllegalArgumentException("Streaming results require a CORRELATION_ID_HEADER to be set");
                }

                String correlationId = incomingEvent.metadata().get(EventConstants.CORRELATION_ID_HEADER);

                CRI replyCRI = CRI.create(incomingEvent.metadata().get(EventConstants.REPLY_TO_HEADER));
                Flux<ListenerStatus> replyListenerStatus = eventBusService.monitorListenerStatus(replyCRI);
                StreamSubscriber streamSubscriber = new StreamSubscriber(incomingMetadata, handlerMethod, replyListenerStatus, incomingEvent.cri().raw(), span);

                // a second request reusing a live stream's correlation id is answered with the error, not dropped
                if(activeStreamingResults.putIfAbsent(correlationId, streamSubscriber) != null){
                    throw new IllegalArgumentException("A stream with correlationId " + correlationId + " is already in progress");
                }
                // registered before subscribing, and subscribed outside the map's lock: control events for the
                // stream arrive on this same context, and a synchronous source ends inside subscribe
                try {
                    Flux.from(reactiveAdapter.toPublisher(result)).subscribe(streamSubscriber);
                } catch (Throwable e) {
                    // Reactor rethrows a fatal Error from subscribe before any terminal signal, so hookFinally
                    // never runs and the stream is released here before the error reply
                    streamSubscriber.abandon();
                    throw e;
                }
            }
        }
    }

    /**
     * Starts the span covering one service method invocation, continuing the caller's trace when the
     * incoming event carries a trace context.
     * @param incomingEvent the invocation request, whose metadata may carry the caller's trace context
     * @return a started {@link Span} the caller is responsible for ending
     */
    private Span startInvocationSpan(Event<byte[]> incomingEvent){
        io.opentelemetry.context.Context parent = propagator.extract(io.opentelemetry.context.Context.current(),
                                                                     incomingEvent.metadata(),
                                                                     TelemetryUtil.METADATA_GETTER);
        // The path is the method id, carrying the leading / the method map is keyed by
        String methodName = incomingEvent.cri().path().substring(1);
        String serviceName = serviceDescriptor.serviceIdentifier().qualifiedName();
        SpanBuilder ret = tracer.spanBuilder(serviceDescriptor.serviceIdentifier().name() + "/" + methodName)
                                .setParent(parent)
                                .setSpanKind(SpanKind.SERVER)
                                .setAttribute(TelemetryUtil.RPC_SYSTEM, TelemetryUtil.SYSTEM_VALUE)
                                .setAttribute(TelemetryUtil.RPC_SERVICE, serviceName)
                                .setAttribute(TelemetryUtil.RPC_METHOD, methodName);
        Participant participant = incomingEvent.sender();
        if (participant != null) {
            Map<String, String> metadata = participant.getMetadata();
            String type = metadata != null ? metadata.get(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY) : null;
            if (type != null) {
                ret.setAttribute(TelemetryUtil.PARTICIPANT_TYPE, type);
            }
            ret.setAllAttributes(participantTelemetryAttributes.of(participant));
        }
        return ret.startSpan();
    }

    private void failSpan(Span span, Throwable throwable){
        span.recordException(throwable);
        span.setStatus(StatusCode.ERROR);
        span.end();
    }

    private void sendCompletionEvent(Metadata incomingMetadata){
        Event<byte[]> completionEvent = EventUtil.createReplyEvent(incomingMetadata,
                                                                   Map.of(EventConstants.CONTROL_HEADER, EventConstants.CONTROL_VALUE_COMPLETE),
                                                                   null);
        eventBusService.send(completionEvent);
    }

    private boolean validateReplyTo(Event<byte[]> incomingEvent){
        boolean ret = false;
        String replyTo = incomingEvent.metadata().get(EventConstants.REPLY_TO_HEADER);
        if(replyTo != null){
            if(!replyTo.isBlank()) {
                if (replyTo.startsWith(EventConstants.REPLY_DESTINATION_SCHEME + ":")) {
                    ret = true;
                } else {
                    log.warn("Reply-to header must be a valid reply destination");
                }
            }else {
                log.warn("Reply-to header must not be blank");
            }
        }else {
            log.warn("No reply-to header found in event");
        }
        return ret;
    }

    /**
     * Subscriber that replies with the single value of a reactive result, or null when it completes empty.
     */
    private class SingleValueSubscriber implements Subscriber<Object> {

        private final Metadata incomingMetadata;
        private final HandlerMethod handlerMethod;
        private final Event<byte[]> incomingEvent;
        private final Span span;
        private Subscription subscription;
        private boolean valueReceived = false;
        private boolean done = false;

        public SingleValueSubscriber(Metadata incomingMetadata, HandlerMethod handlerMethod, Event<byte[]> incomingEvent, Span span) {
            this.incomingMetadata = incomingMetadata;
            this.handlerMethod = handlerMethod;
            this.incomingEvent = incomingEvent;
            this.span = span;
        }

        @Override
        public void onSubscribe(Subscription s) {
            subscription = s;
            s.request(1);
        }

        @Override
        public void onNext(Object value) {
            valueReceived = true;
            reply(value);
        }

        // A throw out of a Subscriber callback reaches no onError, so a value that cannot be sent is
        // answered with the error here and the invocation is over
        private void reply(Object value) {
            try {
                convertAndSend(incomingMetadata, handlerMethod, value);
            } catch (Throwable e) {
                handleException(incomingMetadata, e);
                failSpan(span, e);
                finish();
                subscription.cancel();
            }
        }

        // A Publisher from user code may signal twice; the invocation leaves the in-flight count once
        private void finish() {
            if(!done){
                done = true;
                leaveInFlight();
            }
        }

        @Override
        public void onError(Throwable t) {
            if(log.isDebugEnabled()){
                log.debug("Exception occurred processing service request\n{}",
                          EventUtil.toString(incomingEvent, true),
                          t);
            }
            handleException(incomingMetadata, t);
            failSpan(span, t);
            finish();
        }

        @Override
        public void onComplete() {
            if(!valueReceived){
                reply(null);
            }
            if(!done){
                span.end();
                finish();
            }
        }
    }

    /**
     * This subscriber handles monitoring the remote ends subscription for reply events.
     * If it detects that the remote ends subscription for reply events is removed, it will terminate the {@link StreamSubscriber}
     */
    private static class ReplyListenerStatusSubscriber extends BaseSubscriber<ListenerStatus> {
        private final StreamSubscriber streamSubscription;

        public ReplyListenerStatusSubscriber(StreamSubscriber streamSubscription) {
            this.streamSubscription = streamSubscription;
        }

        @Override
        protected void hookOnComplete() {
            log.error("Reply listener monitor completed, terminating the streaming result");
            streamSubscription.fail(new RpcServiceUnavailableException("The reply destination of the stream can no longer be monitored"));
        }

        @Override
        protected void hookOnError(@NonNull Throwable throwable) {
            log.error("Reply listener monitor failed, terminating the streaming result", throwable);
            streamSubscription.fail(new RpcServiceUnavailableException("The reply destination of the stream can no longer be monitored", throwable));
        }

        @Override
        protected void hookOnNext(@NonNull ListenerStatus status) {
            if(log.isTraceEnabled()){
                log.trace("Received ListenerStatus {}", status);
            }
            if(status == ListenerStatus.INACTIVE){
                // A caller that is still listening gets the error; one that is gone drops it with the rest
                streamSubscription.fail(new RpcServiceUnavailableException("No listener on the reply destination of the stream"));
            }
        }
    }

    /**
     * This subscriber will handle processing for any {@link org.reactivestreams.Publisher} returned by a method invocation
     * It may be acted on by the remote end by sending control requests to this supervisor
     */
    private class StreamSubscriber extends BaseSubscriber<Object> {

        private static final int STREAM_DEMAND_WINDOW = 32;

        private final HandlerMethod handlerMethod;
        private final Metadata incomingMetadata;
        private final Flux<ListenerStatus> replyListenerStatus;
        private final String originCri;
        // the origin CRI lets a streaming client route control events back to this service; the first value
        // also tells the gateway this stream honors suspend
        private final Map<String, String> valueHeaders;
        private final Map<String, String> firstValueHeaders;
        private final Span span;
        // the invocation's delivery context, which also delivers this stream's control events
        private final Context context = vertx.getOrCreateContext();
        // stop() and the reply listener monitor can fail the stream from different threads at once
        private final AtomicBoolean failed = new AtomicBoolean(false);
        // the source and a resume can both end the stream from different threads
        private final AtomicBoolean finished = new AtomicBoolean(false);
        private ReplyListenerStatusSubscriber replyListenerStatusSubscriber;
        // set by control events on the consumer's context while the source emits on its own thread
        private volatile boolean suspended;
        // guarded by this
        private final ArrayDeque<Object> heldValues = new ArrayDeque<>();
        // guarded by this: the source ended while values were held, with heldError null for a completion
        private boolean terminalHeld;
        private Throwable heldError;
        // touched only on the stream's context: a value arriving while this is set comes from a source draining
        // synchronously inside this subscriber's own request
        private boolean requesting;
        // touched only by hookOnNext, which the source serializes
        private int sentSinceRefill;
        // sends are serialized: hookOnNext sends directly only while not suspended, and resume clears the flag after its flush
        private boolean suspendableDeclared;

        public StreamSubscriber(Metadata incomingMetadata,
                                HandlerMethod handlerMethod,
                                Flux<ListenerStatus> replyListenerStatus,
                                String originCri,
                                Span span) {
            this.incomingMetadata = incomingMetadata;
            this.handlerMethod = handlerMethod;
            this.replyListenerStatus = replyListenerStatus;
            this.originCri = originCri;
            this.valueHeaders = Map.of(EventConstants.ORIGIN_CRI_HEADER, originCri);
            this.firstValueHeaders = Map.of(EventConstants.ORIGIN_CRI_HEADER, originCri,
                                            EventConstants.SUSPENDABLE_HEADER, Boolean.TRUE.toString());
            this.span = span;
        }

        /**
         * Ends the stream with a terminal error for its caller, then cancels the source.
         */
        public void fail(Throwable throwable){
            if(failed.compareAndSet(false, true)){
                if(!isDisposed()){
                    synchronized (this){
                        heldValues.clear();
                    }
                    sendError(throwable);
                    cancel();
                }else if(dropHeldTerminal()){
                    sendError(throwable);
                    finish();
                }
            }
        }

        public void processControlEvent(Event<byte[]> incomingEvent){
            String control = incomingEvent.metadata().get(EventConstants.CONTROL_HEADER);
            if(log.isTraceEnabled()){
                log.trace("Processing control event {}", control);
            }
            switch (control) {
                case EventConstants.CONTROL_VALUE_CANCEL:
                    cancelSourceAndHeld();
                    break;
                case EventConstants.CONTROL_VALUE_SUSPEND:
                    suspended = true;
                    break;
                case EventConstants.CONTROL_VALUE_RESUME:
                    resume();
                    break;
                default:
                    // a control event carries no reply-to, so the stream's caller gets the error on the stream itself
                    fail(new IllegalArgumentException("Unknown control header value " + control));
                    break;
            }
        }

        @Override
        protected void hookFinally(@NonNull SignalType type) {
            boolean deferred;
            synchronized (this){
                deferred = terminalHeld;
            }
            // a terminal held behind values keeps the stream registered, so its resume, cancel or failure still reaches it
            if(!deferred){
                finish();
            }
        }

        @Override
        protected void hookOnComplete() {
            log.trace("Stream Complete");
            if(!holdTerminal(null)){
                sendCompletionEvent(incomingMetadata);
            }
        }

        @Override
        protected void hookOnError(@NonNull Throwable throwable) {
            if(log.isTraceEnabled()){
                log.trace("Stream Error",throwable);
            }
            if(!holdTerminal(throwable)){
                sendError(throwable);
            }
        }

        @Override
        protected void hookOnNext(@NonNull Object value) {
            if(log.isTraceEnabled() && !traceLogFilter.isExcluded(originCri)){
                log.trace("Next stream value {}", value);
            }
            boolean sent = true;
            if(suspended){
                synchronized (this){
                    // re-checked under the lock: resume clears the flag only after sending heldValues
                    if(suspended){
                        heldValues.add(value);
                        sent = false;
                    }else{
                        send(value);
                    }
                }
            }else{
                send(value);
            }
            // demand is replenished only for sent values, so a suspended stream stops its source once the window is held
            if(sent && ++sentSinceRefill == STREAM_DEMAND_WINDOW / 2){
                sentSinceRefill = 0;
                if(Vertx.currentContext() == context && requesting){
                    // a source draining synchronously inside our own request holds the context, so the demand waits
                    // for the next turn: a suspend queued behind the source is processed before it emits further.
                    // A source pushing on its own schedule keeps its demand inline, so a burst is not cut short.
                    context.runOnContext(_ -> requestOnContext(STREAM_DEMAND_WINDOW / 2));
                }else{
                    request(STREAM_DEMAND_WINDOW / 2);
                }
            }
        }

        @Override
        protected void hookOnSubscribe(@NonNull Subscription subscription) {

            replyListenerStatusSubscriber = new ReplyListenerStatusSubscriber(this);
            replyListenerStatus.subscribe(replyListenerStatusSubscriber);

            requestOnContext(STREAM_DEMAND_WINDOW);
        }

        // only ever called on the stream's context: subscribe, a deferred top-up, or a resume
        private void requestOnContext(long amount){
            requesting = true;
            try {
                request(amount);
            } finally {
                requesting = false;
            }
        }

        private void send(Object value){
            Map<String, String> headers = suspendableDeclared ? valueHeaders : firstValueHeaders;
            suspendableDeclared = true;
            convertAndSend(incomingMetadata, handlerMethod, value, headers, false);
        }

        private void sendError(Throwable throwable){
            handleException(incomingMetadata, throwable);
            // finish ends the span, this only marks why it ended
            span.recordException(throwable);
            span.setStatus(StatusCode.ERROR);
        }

        private void resume(){
            int sent;
            boolean releaseTerminal;
            Throwable error;
            synchronized (this){
                // a resume racing fail() must not send anything held after the failure's error
                if(failed.get()){
                    heldValues.clear();
                }
                sent = heldValues.size();
                try {
                    while(!heldValues.isEmpty()){
                        send(heldValues.poll());
                    }
                } catch (Throwable e) {
                    // fails the stream as hookOnNext does: the resume control event has no reply-to for the error
                    fail(e);
                }
                suspended = false;
                releaseTerminal = terminalHeld;
                error = heldError;
                terminalHeld = false;
                heldError = null;
            }
            if(releaseTerminal){
                if(error == null){
                    sendCompletionEvent(incomingMetadata);
                }else{
                    sendError(error);
                }
                finish();
            }else if(sent > 0){
                requestOnContext(sent);
            }
        }

        // a terminal arriving while values are held waits for them: sending them now would break the suspend
        private synchronized boolean holdTerminal(Throwable error){
            terminalHeld = suspended && !heldValues.isEmpty();
            if(terminalHeld){
                heldError = error;
            }
            return terminalHeld;
        }

        // the source already ended with its terminal held behind values: drop both, since the stream is cancelled or failed
        private synchronized boolean dropHeldTerminal(){
            boolean ret = terminalHeld;
            if(ret){
                heldValues.clear();
                terminalHeld = false;
                heldError = null;
            }
            return ret;
        }

        private void cancelSourceAndHeld(){
            // a no-op once the source has ended, which leaves only a held terminal to drop
            cancel();
            if(dropHeldTerminal()){
                finish();
            }
        }

        private void finish(){
            if(finished.compareAndSet(false, true)){
                log.trace("Stream Cleanup Now");
                span.end();
                release();
            }
        }

        /**
         * Releases a stream whose subscribe threw, leaving its span to the invocation that fails it.
         */
        public void abandon(){
            if(finished.compareAndSet(false, true)){
                release();
                // cancels a subscription the source may already hold; the hookFinally it runs finds the stream finished
                cancel();
            }
        }

        private void release(){
            // null when the subscribe threw before onSubscribe
            if(replyListenerStatusSubscriber != null){
                replyListenerStatusSubscriber.cancel();
            }
            activeStreamingResults.remove(incomingMetadata.get(EventConstants.CORRELATION_ID_HEADER));
        }

    }

}
