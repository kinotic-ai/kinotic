package org.kinotic.domain.api.utils;

import io.vertx.core.Future;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Helpers for composing {@link Future}s.
 */
public final class FutureUtil {

    private FutureUtil() {
    }

    /**
     * Applies an action to each item in turn, each once the action on the item before has completed.
     *
     * @param items  the items, in the order to handle them
     * @param action handles one item
     * @return a future completing once the action on the last item has, or failing with the first
     *         failure, after which no further item is handled
     */
    public static <T> Future<Void> forEachSequentially(Iterable<T> items, Function<? super T, ? extends Future<?>> action) {
        Future<Void> ret = Future.succeededFuture();
        for (T item : items) {
            ret = ret.compose(v -> action.apply(item).mapEmpty());
        }
        return ret;
    }

    /**
     * Applies an operation to each item in turn, each once the operation on the item before has completed,
     * collecting what each emits.
     *
     * @param items     the items, in the order to handle them
     * @param operation handles one item
     * @return a future emitting the results in the order of the items, or failing with the first
     *         failure, after which no further item is handled
     */
    public static <T, R> Future<List<R>> collectSequentially(Iterable<T> items, Function<? super T, Future<R>> operation) {
        List<R> ret = new ArrayList<>();
        return forEachSequentially(items, item -> operation.apply(item).map(ret::add)).map(ret);
    }

}
