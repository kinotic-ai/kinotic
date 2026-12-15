package org.kinotic.authz.internal.api.services;

import dev.openfga.sdk.api.StreamedListObjectsApi;
import dev.openfga.sdk.api.client.ApiClient;
import dev.openfga.sdk.api.configuration.Configuration;
import dev.openfga.sdk.api.model.Status;
import dev.openfga.sdk.api.model.StreamResult;
import dev.openfga.sdk.api.model.StreamedListObjectsResponse;
import dev.openfga.sdk.errors.ApiException;

import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * The engine's streamed listing with a listing that can be given up: cancelling the future of a listing ends its
 * request and closes its connection, whether the engine has yet to answer or is partway through its answer.
 * A listing reports its objects and errors as {@link StreamedListObjectsApi} does.
 */
class CancellableStreamedListObjectsApi extends StreamedListObjectsApi {

    CancellableStreamedListObjectsApi(Configuration configuration, ApiClient apiClient) {
        super(configuration, apiClient);
    }

    @Override
    protected CompletableFuture<Void> processStreamingResponse(HttpRequest request,
                                                               Consumer<StreamedListObjectsResponse> consumer,
                                                               Consumer<Throwable> errorConsumer) {
        CompletableFuture<HttpResponse<Stream<String>>> answered = apiClient.getHttpClient()
                                                                            .sendAsync(request, HttpResponse.BodyHandlers.ofLines());
        CompletableFuture<Void> ret = new CompletableFuture<>() {
            @Override
            public boolean cancel(boolean mayInterruptIfRunning) {
                // cancelling the request ends one the engine has yet to answer; one being read has completed, and
                // closing its lines fails the read under way and closes the connection
                answered.cancel(mayInterruptIfRunning);
                answered.thenAccept(response -> response.body().close());
                return super.cancel(mayInterruptIfRunning);
            }
        };
        // the lines are read on the HTTP client's thread that the response arrived on, as the SDK reads them
        answered.whenComplete((response, refusal) -> {
            Throwable failure = refusal instanceof CompletionException && refusal.getCause() != null ? refusal.getCause() : refusal;
            if (failure == null) {
                try {
                    read(response, consumer, errorConsumer);
                } catch (Exception e) {
                    failure = e;
                }
            }
            if (failure == null) {
                ret.complete(null);
            } else {
                errorConsumer.accept(failure);
                ret.completeExceptionally(failure);
            }
        });
        return ret;
    }

    private void read(HttpResponse<Stream<String>> response,
                      Consumer<StreamedListObjectsResponse> consumer,
                      Consumer<Throwable> errorConsumer) throws ApiException {
        try (Stream<String> lines = response.body()) {
            int status = response.statusCode();
            if (status < 200 || status >= 300) {
                throw new ApiException(status, "API error: " + status, response.headers(), null);
            }
            lines.filter(line -> !line.isBlank()).forEach(line -> readLine(line, consumer, errorConsumer));
        }
    }

    // A line is an object of the listing or an error the engine met partway through it
    private void readLine(String line, Consumer<StreamedListObjectsResponse> consumer, Consumer<Throwable> errorConsumer) {
        try {
            StreamResult<StreamedListObjectsResponse> result = jsonSerializer.readValue(line, streamResultType);
            Status error = result.getError();
            if (error != null) {
                String reason;
                if (error.getMessage() != null) {
                    reason = error.getMessage();
                } else if (error.getCode() != null) {
                    reason = "code " + error.getCode();
                } else {
                    reason = "unknown";
                }
                errorConsumer.accept(new ApiException("Stream error: " + reason));
            } else if (result.getResult() != null) {
                consumer.accept(result.getResult());
            }
        } catch (Exception e) {
            errorConsumer.accept(e);
        }
    }
}
