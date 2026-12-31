package org.kinotic.grind.internal.api.model;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.With;
import org.apache.commons.lang3.Validate;
import org.kinotic.grind.api.model.JobContext;
import org.kinotic.grind.api.model.Store;
import org.kinotic.grind.api.model.Task;
import org.kinotic.grind.api.model.TaskView;
import org.kinotic.grind.internal.model.TaskBody;
import org.kinotic.grind.api.model.ViewProducer;

import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * The {@link Task} every factory builds: a {@link TaskBody} with the settings the fluent methods
 * give it, each of which returns a copy.
 *
 * @param <R> the result type
 */
@With(AccessLevel.PRIVATE)
@RequiredArgsConstructor
public final class DefaultTask<R> implements Task<R> {

    @Getter
    private final String description;

    @Getter
    private final Store store;

    @Getter
    private final String icon;

    @Getter
    private final ViewProducer startView;

    @Getter
    private final ViewProducer resultView;

    @Getter
    private final boolean continueOnFailure;

    private final TaskBody<R> body;

    /**
     * Creates a task that declares nothing beyond its description and work.
     * @param description of the task
     * @param body the work it performs
     * @param <R> the result type
     * @return the task
     */
    public static <R> DefaultTask<R> of(String description, TaskBody<R> body) {
        Validate.notNull(body, "body cannot be null");
        return new DefaultTask<>(description, null, null, null, null, false, body);
    }

    @Override
    public Task<R> store(Store store) {
        Validate.notNull(store, "store cannot be null");
        return withStore(store);
    }

    @Override
    public Task<R> icon(String icon) {
        return withIcon(icon);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <S> Task<R> startView(Class<S> source, Function<S, TaskView<?>> producer) {
        Validate.notNull(source, "source cannot be null");
        Validate.notNull(producer, "producer cannot be null");
        ViewProducer view = new ViewProducer(source, (result, value) -> producer.apply((S) value));
        return withStartView(view);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <V> Task<R> resultView(Function<V, TaskView<?>> producer) {
        Validate.notNull(producer, "producer cannot be null");
        ViewProducer view = new ViewProducer(null, (result, value) -> producer.apply((V) result));
        return withResultView(view);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <V, S> Task<R> resultView(Class<S> source, BiFunction<V, S, TaskView<?>> producer) {
        Validate.notNull(source, "source cannot be null");
        Validate.notNull(producer, "producer cannot be null");
        ViewProducer view = new ViewProducer(source, (result, value) -> producer.apply((V) result, (S) value));
        return withResultView(view);
    }

    @Override
    public Task<R> continueOnFailure() {
        return withContinueOnFailure(true);
    }

    @Override
    public R execute(JobContext context) throws Exception {
        return body.execute(context);
    }

}
