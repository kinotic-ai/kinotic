package org.kinotic.grind.internal.api.model;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.With;
import org.apache.commons.lang3.Validate;
import org.kinotic.grind.api.model.JobContext;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.Store;
import org.kinotic.grind.api.model.Task;
import org.kinotic.grind.api.model.TaskView;
import org.kinotic.grind.api.model.ViewProducer;

import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Adapts a {@link DefaultJobDefinition} to the {@link Task} another definition nests it as.
 */
@With(AccessLevel.PRIVATE)
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class JobDefinitionTask implements Task<JobDefinition> {

    @Getter
    private final DefaultJobDefinition definition;

    @Getter
    private final String icon;

    @Getter
    private final boolean continueOnFailure;

    /**
     * Creates a task that declares nothing beyond the definition it executes.
     * @param definition to execute
     * @return the task
     */
    public static JobDefinitionTask of(JobDefinition definition) {
        Validate.notNull(definition, "definition cannot be null");
        return new JobDefinitionTask((DefaultJobDefinition) definition, null, false);
    }

    @Override
    public String getDescription() {
        return definition.getDescription();
    }

    @Override
    public Store getStore() {
        return null;
    }

    @Override
    public ViewProducer getStartView() {
        return null;
    }

    @Override
    public ViewProducer getResultView() {
        return null;
    }

    @Override
    public Task<JobDefinition> store(Store store) {
        throw new UnsupportedOperationException("a nested definition has no result to store; with JobScope.PARENT, what its tasks store is kept for the tasks after it");
    }

    @Override
    public Task<JobDefinition> icon(String icon) {
        return withIcon(icon);
    }

    @Override
    public <S> Task<JobDefinition> startView(Class<S> source, Function<S, TaskView<?>> producer) {
        throw viewsRefused();
    }

    @Override
    public <V> Task<JobDefinition> resultView(Function<V, TaskView<?>> producer) {
        throw viewsRefused();
    }

    @Override
    public <V, S> Task<JobDefinition> resultView(Class<S> source, BiFunction<V, S, TaskView<?>> producer) {
        throw viewsRefused();
    }

    @Override
    public Task<JobDefinition> continueOnFailure() {
        return withContinueOnFailure(true);
    }

    @Override
    public JobDefinition execute(JobContext context) {
        return definition;
    }

    private static UnsupportedOperationException viewsRefused() {
        return new UnsupportedOperationException("a nested definition shows no view of its own; its tasks declare theirs");
    }

}
