package org.kinotic.authz.internal.api.services;

import dev.openfga.sdk.api.OpenFgaApi;
import dev.openfga.sdk.api.client.ApiClient;
import dev.openfga.sdk.api.client.ApiResponse;
import dev.openfga.sdk.api.configuration.ApiToken;
import dev.openfga.sdk.api.configuration.Configuration;
import dev.openfga.sdk.api.configuration.Credentials;
import dev.openfga.sdk.api.model.CheckRequest;
import dev.openfga.sdk.api.model.CheckResponse;
import dev.openfga.sdk.api.model.CreateStoreRequest;
import dev.openfga.sdk.api.model.CreateStoreResponse;
import dev.openfga.sdk.api.model.GetStoreResponse;
import dev.openfga.sdk.api.model.ListObjectsRequest;
import dev.openfga.sdk.api.model.ListStoresResponse;
import dev.openfga.sdk.api.model.ReadAuthorizationModelsResponse;
import dev.openfga.sdk.api.model.ReadRequest;
import dev.openfga.sdk.api.model.ReadRequestTupleKey;
import dev.openfga.sdk.api.model.ReadResponse;
import dev.openfga.sdk.api.model.Tuple;
import dev.openfga.sdk.api.model.TupleKey;
import dev.openfga.sdk.api.model.TupleKeyWithoutCondition;
import dev.openfga.sdk.api.model.WriteAuthorizationModelRequest;
import dev.openfga.sdk.api.model.WriteAuthorizationModelResponse;
import dev.openfga.sdk.api.model.WriteRequest;
import dev.openfga.sdk.api.model.WriteRequestDeletes;
import dev.openfga.sdk.api.model.WriteRequestWrites;
import dev.openfga.sdk.errors.ApiException;
import dev.openfga.sdk.errors.FgaInvalidParameterException;
import io.vertx.core.Future;
import org.kinotic.authz.api.config.AuthzProperties;
import org.kinotic.authz.api.config.KinoticAuthzProperties;
import org.kinotic.core.api.utils.KinoticUtil;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The OpenFGA client as the authorization services call it: the engine named by {@link AuthzProperties}, and
 * each call yielding its response's data as a Vert.x future on the caller's context, a failure to build or
 * send the request observed on the future like any other.
 */
@Component
public class OpenFgaService {

    // the most tuples one Write request may carry
    private static final int HTTP_CONFLICT = 409;
    // the most requests one operation has under way at the engine; the client opens a connection for each
    private static final int MAX_CONCURRENT_REQUESTS = 16;
    private static final int WRITE_BATCH_SIZE = 100;
    // the most tuples one Read request returns
    private static final int READ_PAGE_SIZE = 100;
    // how long the engine lists before it answers with what it has found, where it is configured no other deadline,
    // as in every deployment
    private static final long LIST_DEADLINE_NANOS = Duration.ofSeconds(3).toNanos();
    // how long a listing is waited on before it is given up: past the engine's deadline by the time a whole listing
    // takes to arrive. The client's own timeout ends with the response's headers, so it bounds no listing the engine
    // has begun to answer
    private static final long LIST_TIMEOUT_MILLIS = 5_000;

    private final OpenFgaApi api;
    private final CancellableStreamedListObjectsApi streamedListObjectsApi;

    public OpenFgaService(KinoticAuthzProperties properties) {
        AuthzProperties authz = properties.getAuthz();
        // one retry covers an engine replica that went away mid-request; the SDK retries a timed-out request like
        // any other server error, so each further retry multiplies the load on an engine that is already behind
        Configuration configuration = new Configuration().apiUrl(authz.getApiUrl()).maxRetries(1);
        if (StringUtils.hasText(authz.getApiToken())) {
            configuration.credentials(new Credentials(new ApiToken(authz.getApiToken())));
        }
        try {
            ApiClient client = new ApiClient();
            this.api = new OpenFgaApi(configuration, client);
            this.streamedListObjectsApi = new CancellableStreamedListObjectsApi(configuration, client);
        } catch (FgaInvalidParameterException e) {
            throw new IllegalArgumentException("Invalid OpenFGA client configuration", e);
        }
    }

    public Future<CreateStoreResponse> createStore(CreateStoreRequest request) {
        return call(() -> api.createStore(request));
    }

    public Future<ListStoresResponse> listStores(int pageSize, String continuationToken, String name) {
        return call(() -> api.listStores(pageSize, continuationToken, name));
    }

    public Future<Void> deleteStore(String storeId) {
        return call(() -> api.deleteStore(storeId)).mapEmpty();
    }

    /**
     * The store of the id, failing with the engine's not-found error for one deleted: the one call the engine
     * refuses for a deleted store, whose tuples and models it keeps answering for.
     */
    public Future<GetStoreResponse> getStore(String storeId) {
        return call(() -> api.getStore(storeId));
    }

    public Future<ReadAuthorizationModelsResponse> readAuthorizationModels(String storeId, int pageSize, String continuationToken) {
        return call(() -> api.readAuthorizationModels(storeId, pageSize, continuationToken));
    }

    public Future<WriteAuthorizationModelResponse> writeAuthorizationModel(String storeId, WriteAuthorizationModelRequest request) {
        return call(() -> api.writeAuthorizationModel(storeId, request));
    }

    /**
     * Adds and removes relationships, in as many requests as the engine's limit per request takes, the writes
     * before the deletes. Adding a relationship the store already holds, or removing one it does not, leaves the
     * store as it is.
     */
    public Future<Void> write(String storeId, List<TupleKey> writes, List<TupleKeyWithoutCondition> deletes) {
        Future<Void> ret = Future.succeededFuture();
        for (int from = 0; from < writes.size(); from += WRITE_BATCH_SIZE) {
            WriteRequest request = new WriteRequest().writes(new WriteRequestWrites()
                                                                     .tupleKeys(writes.subList(from, Math.min(writes.size(), from + WRITE_BATCH_SIZE)))
                                                                     .onDuplicate(WriteRequestWrites.OnDuplicateEnum.IGNORE));
            ret = ret.compose(v -> call(() -> api.write(storeId, request)).mapEmpty());
        }
        for (int from = 0; from < deletes.size(); from += WRITE_BATCH_SIZE) {
            WriteRequest request = new WriteRequest().deletes(new WriteRequestDeletes()
                                                                      .tupleKeys(deletes.subList(from, Math.min(deletes.size(), from + WRITE_BATCH_SIZE)))
                                                                      .onMissing(WriteRequestDeletes.OnMissingEnum.IGNORE));
            ret = ret.compose(v -> call(() -> api.write(storeId, request)).mapEmpty());
        }
        return ret;
    }

    public Future<CheckResponse> check(String storeId, CheckRequest request) {
        return call(() -> api.check(storeId, request));
    }

    /**
     * Every tuple matching the key, however many pages the engine answers in: the tuples on an object, those of
     * one user on it, or the one tuple a full key names.
     */
    public Future<List<Tuple>> read(String storeId, ReadRequestTupleKey key) {
        return read(storeId, key, null, new ArrayList<>());
    }

    /**
     * One page of the tuples matching the key, at most {@value #READ_PAGE_SIZE} of them.
     *
     * @param pageSize          how many tuples to read, which the engine holds to {@value #READ_PAGE_SIZE}
     * @param continuationToken where the page starts, as the response before it answered, or null for the first
     * @return the engine's response, whose continuation token is empty on the last page
     */
    public Future<ReadResponse> readPage(String storeId, ReadRequestTupleKey key, int pageSize, String continuationToken) {
        ReadRequest request = new ReadRequest().tupleKey(key)
                                               .pageSize(Math.min(pageSize, READ_PAGE_SIZE))
                                               .continuationToken(continuationToken);
        return call(() -> api.read(storeId, request));
    }

    /**
     * Whether any tuple matches the key, read as one tuple however many match.
     */
    public Future<Boolean> holdsAny(String storeId, ReadRequestTupleKey key) {
        ReadRequest request = new ReadRequest().tupleKey(key).pageSize(1);
        return call(() -> api.read(storeId, request)).map(response -> !response.getTuples().isEmpty());
    }

    private Future<List<Tuple>> read(String storeId, ReadRequestTupleKey key, String continuationToken, List<Tuple> collected) {
        ReadRequest request = new ReadRequest().tupleKey(key).pageSize(READ_PAGE_SIZE).continuationToken(continuationToken);
        return call(() -> api.read(storeId, request)).compose(response -> {
            collected.addAll(response.getTuples());
            String next = response.getContinuationToken();
            return next == null || next.isEmpty()
                    ? Future.succeededFuture(collected)
                    : read(storeId, key, next, collected);
        });
    }

    /**
     * The objects the request lists. An error the engine reports partway through fails the listing, and so does
     * the engine's listing deadline, three seconds, with an {@link IllegalStateException}: the engine answers a
     * listing its deadline ended with the objects found so far, which may leave out objects the user holds the
     * relation on. A listing the engine has not ended after five seconds fails with an
     * {@link IllegalStateException} too.
     */
    public Future<List<String>> listObjects(String storeId, ListObjectsRequest request) {
        long started = System.nanoTime();
        // the streamed endpoint is bounded by the deadline alone, where ListObjects also stops at the engine's
        // configured maximum. Its consumers are called one line at a time on one HTTP client thread, and the
        // future completes after the last of them
        List<String> objects = new ArrayList<>();
        AtomicReference<Throwable> streamError = new AtomicReference<>();
        CompletableFuture<Void> begun;
        try {
            begun = streamedListObjectsApi.streamedListObjects(storeId,
                                                               request,
                                                               response -> objects.add(response.getObject()),
                                                               e -> streamError.compareAndSet(null, e));
        } catch (Exception e) {
            begun = CompletableFuture.failedFuture(e);
        }
        CompletableFuture<Void> listing = begun;
        Future<Void> streamed = KinoticUtil.toFuture(listing).timeout(LIST_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS);
        // a refused request fails the future with the engine's ApiException wrapped in a RuntimeException, after
        // handing the ApiException itself to the error consumer, so the consumer's error is the one reported
        return streamed.transform(result -> {
            Future<List<String>> ret;
            if (result.failed() && result.cause() instanceof TimeoutException) {
                // given up, so its request and connection end with the wait for it
                listing.cancel(true);
                ret = Future.failedFuture(new IllegalStateException("The engine did not end the listing of the %s objects %s holds %s on within %d ms"
                                                                            .formatted(request.getType(), request.getUser(), request.getRelation(), LIST_TIMEOUT_MILLIS)));
            } else if (streamError.get() != null) {
                ret = Future.failedFuture(streamError.get());
            } else if (result.failed()) {
                ret = Future.failedFuture(result.cause());
            } else if (System.nanoTime() - started >= LIST_DEADLINE_NANOS) {
                // the engine reports a listing its deadline ended as a whole one, so the time it took is the only sign:
                // the request is timed from before it is sent, so a listing the deadline ended never measures shorter
                ret = Future.failedFuture(new IllegalStateException(("The engine stopped listing the %s objects %s holds %s on at its deadline,"
                        + " with %d found, so the listing may be incomplete")
                                                                           .formatted(request.getType(), request.getUser(), request.getRelation(), objects.size())));
            } else {
                ret = Future.succeededFuture(objects);
            }
            return ret;
        });
    }

    /**
     * What the request of each item yields, in the items' order, with at most sixteen of the requests
     * under way at a time.
     */
    public static <T, R> Future<List<R>> requestEach(List<T> items, Function<T, Future<R>> request) {
        Future<List<R>> ret = Future.succeededFuture(new ArrayList<>());
        for (int from = 0; from < items.size(); from += MAX_CONCURRENT_REQUESTS) {
            List<T> batch = items.subList(from, Math.min(items.size(), from + MAX_CONCURRENT_REQUESTS));
            ret = ret.compose(collected -> Future.all(batch.stream().map(request).toList()).map(all -> {
                collected.addAll(all.list());
                return collected;
            }));
        }
        return ret;
    }

    /**
     * Makes a write again when the engine refuses it as a conflict, which a write racing another node that brings
     * the same tuples to the same state is; a second conflict is reported.
     */
    public static Future<Void> converging(Supplier<Future<Void>> attempt) {
        // the seed job and a caller creating an application race this way when the job reaches an application
        // still being provisioned
        return attempt.get().recover(e -> e instanceof ApiException api && api.getStatusCode() == HTTP_CONFLICT
                ? attempt.get()
                : Future.failedFuture(e));
    }

    private static <T> Future<T> call(Callable<CompletableFuture<ApiResponse<T>>> call) {
        Future<T> ret;
        try {
            ret = KinoticUtil.toFuture(call.call()).map(ApiResponse::getData);
        } catch (Exception e) {
            ret = Future.failedFuture(e);
        }
        return ret;
    }

}
