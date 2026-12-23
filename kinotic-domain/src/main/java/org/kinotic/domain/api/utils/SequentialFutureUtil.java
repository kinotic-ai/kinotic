package org.kinotic.domain.api.utils;

import io.vertx.core.Future;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Applies an asynchronous operation to items one after another, each once the operation on the item
 * before has completed, stopping at the first one that fails.
 */
public final class SequentialFutureUtil {

    private SequentialFutureUtil() {
    }

    /**
     * Applies an action to each item in turn.
     *
     * @param items  the items, in the order to handle them
     * @param action handles one item
     * @return a future completing once the action on the last item has, or failing with the first
     *         failure, after which no further item is handled
     */
    public static <T> Future<Void> forEach(Iterable<T> items, Function<T, Future<?>> action) {
        Future<Void> ret = Future.succeededFuture();
        for (T item : items) {
            ret = ret.compose(v -> action.apply(item).mapEmpty());
        }
        return ret;
    }

    /**
     * Applies an operation to each item in turn, collecting what each emits.
     *
     * @param items     the items, in the order to handle them
     * @param operation handles one item
     * @return a future emitting the results in the order of the items, or failing with the first
     *         failure, after which no further item is handled
     */
    public static <T, R> Future<List<R>> collect(Iterable<T> items, Function<T, Future<R>> operation) {
        List<R> ret = new ArrayList<>();
        return forEach(items, item -> operation.apply(item).map(ret::add)).map(ret);
    }

}
