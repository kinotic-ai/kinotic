package org.kinotic.grind.internal.api.services;

import io.vertx.core.Future;
import io.vertx.core.Promise;
import io.vertx.core.internal.ContextInternal;
import org.kinotic.grind.internal.model.RunCancelledException;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * One run body executing on its own Vert.x virtual-thread context: the thread may block on
 * task results, while {@code Vertx.currentContext()} - and everything hung from it, such as
 * the platform SecurityContext's participant - resolves inside tasks for the whole body.
 */
public class RunThread {

    // The cancellation of the run executing on the calling thread, for the body's duration
    private static final ThreadLocal<Future<Void>> CANCELLATION = new ThreadLocal<>();

    private final Promise<Thread> thread = Promise.promise();
    private final Promise<Void> cancellation = Promise.promise();
    private final CountDownLatch done = new CountDownLatch(1);

    RunThread(ContextInternal context, String name, Runnable body) {
        context.runOnContext(v -> {
            Thread current = Thread.currentThread();
            current.setName(name);
            thread.complete(current);
            CANCELLATION.set(cancellation.future());
            try {
                body.run();
            } finally {
                CANCELLATION.remove();
                done.countDown();
            }
        });
    }

    /**
     * @return true when the run body executing on the calling thread has been cancelled
     */
    public static boolean cancelled() {
        Future<Void> cancellation = CANCELLATION.get();
        return cancellation != null && cancellation.failed();
    }

    /**
     * Awaits the given future on the calling run thread, parking the thread until the future
     * completes or the run is cancelled.
     * @param future to await
     * @param <T> the awaited type
     * @return the future's value
     * @throws RunCancelledException when the run is cancelled while waiting
     */
    public static <T> T await(Future<T> future) {
        // the race promise is deliberately unbound: a bound one would queue its own listener
        // dispatch on the run's context, behind the body that is waiting on it
        Promise<T> race = Promise.promise();
        future.onComplete((value, error) -> {
            if (error != null) {
                race.tryFail(error);
            } else {
                race.tryComplete(value);
            }
        });
        CANCELLATION.get().onComplete((value, error) -> race.tryFail(new RunCancelledException()));
        T ret;
        try {
            ret = race.future().await();
        } catch (Throwable t) {
            // an interrupt that lands as the cancellation resumes the continuation surfaces from
            // Future.await as an InterruptedException, or with assertions enabled as an
            // AssertionError; the run is cancelled either way
            if (t instanceof InterruptedException || cancelled()) {
                throw new RunCancelledException();
            }
            throw t;
        }
        return ret;
    }

    /**
     * Interrupts the body's thread, delivering cancellation. Effective even when requested
     * before the body has begun: the interrupt lands as soon as the thread exists.
     */
    public void interrupt() {
        // The cancellation outlasts the interrupt, which the body may consume: everything it awaits
        // afterwards fails with it. It comes first, so whatever the interrupt ends reads as cancelled
        cancellation.tryFail(new RunCancelledException());
        thread.future().onSuccess(Thread::interrupt);
    }

    /**
     * Waits until the body has finished.
     * @throws InterruptedException when the waiting thread is interrupted
     */
    public void join() throws InterruptedException {
        done.await();
    }

    /**
     * Waits until the body has finished or the given time has passed.
     * @param timeout how long to wait
     * @return true when the body has finished
     * @throws InterruptedException when the waiting thread is interrupted
     */
    public boolean join(Duration timeout) throws InterruptedException {
        // converted by the unit, which caps a time too long to count in nanoseconds where toNanos throws
        return done.await(TimeUnit.NANOSECONDS.convert(timeout), TimeUnit.NANOSECONDS);
    }

}
