package org.kinotic.domain.api.utils;

import io.vertx.core.Future;
import io.vertx.core.Promise;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class FutureUtilTest {

    @Test
    public void anItemIsHandledOnceTheOneBeforeHasCompleted() {
        List<String> started = new ArrayList<>();
        Promise<String> first = Promise.promise();
        Promise<String> second = Promise.promise();

        Future<Void> done = FutureUtil.forEachSequentially(List.of("first", "second"), item -> {
            started.add(item);
            return item.equals("first") ? first.future() : second.future();
        });

        assertEquals(List.of("first"), started);
        first.complete("one");
        assertEquals(List.of("first", "second"), started);
        assertFalse(done.isComplete());
        second.complete("two");
        assertTrue(done.succeeded());
    }

    @Test
    public void theFirstFailureIsTheOutcomeAndNoFurtherItemIsHandled() {
        List<Integer> started = new ArrayList<>();
        IllegalStateException failure = new IllegalStateException("two failed");

        Future<List<Integer>> done = FutureUtil.collectSequentially(List.of(1, 2, 3), item -> {
            started.add(item);
            return item == 2 ? Future.failedFuture(failure) : Future.succeededFuture(item);
        });

        assertSame(failure, done.cause());
        assertEquals(List.of(1, 2), started);
    }

    @Test
    public void anActionThatThrowsFailsTheRun() {
        IllegalStateException thrown = new IllegalStateException("thrown");

        Future<Void> done = FutureUtil.forEachSequentially(List.of(1), item -> {
            throw thrown;
        });

        assertSame(thrown, done.cause());
    }

    @Test
    public void resultsAreCollectedInTheOrderOfTheItems() {
        assertEquals(List.of("a!", "b!", "c!"),
                     FutureUtil.collectSequentially(List.of("a", "b", "c"), item -> Future.succeededFuture(item + "!")).result());
    }

    @Test
    public void noItemsCompleteAtOnce() {
        assertTrue(FutureUtil.forEachSequentially(List.<String>of(), item -> Future.failedFuture("never called")).succeeded());
        assertEquals(List.of(), FutureUtil.collectSequentially(List.<String>of(), Future::succeededFuture).result());
    }
}
