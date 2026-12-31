package org.kinotic.grind.internal.api.model;

import org.kinotic.grind.internal.model.DefinitionNode;
import org.kinotic.grind.internal.model.JobNode;
import org.kinotic.grind.internal.model.TaskNode;
import lombok.Getter;
import org.apache.commons.lang3.Validate;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.JobScope;
import org.kinotic.grind.api.model.Store;
import org.kinotic.grind.api.model.Task;

import java.beans.Introspector;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * The task tree behind a {@link JobDefinition}, built by the fluent methods and walked by the
 * {@link JobInterpreter}.
 */
public class DefaultJobDefinition implements JobDefinition {

    @Getter
    private final String description;

    @Getter
    private final JobScope scope;

    @Getter
    private final boolean parallel;

    @Getter
    private boolean continueOnFailure;

    @Getter
    private String name;

    @Getter
    private String version;

    @Getter
    private boolean exclusive;

    @Getter
    private Duration period;

    @Getter
    private Duration timeout;

    private final List<JobNode> tasks = new ArrayList<>();

    private final List<Object> inputs = new ArrayList<>();

    public DefaultJobDefinition(String description, JobScope scope, boolean parallel) {
        this.description = description;
        this.scope = scope;
        this.parallel = parallel;
    }

    @Override
    public JobDefinition name(String name) {
        this.name = name;
        return this;
    }

    @Override
    public JobDefinition version(String version) {
        this.version = version;
        return this;
    }

    @Override
    public JobDefinition continueOnFailure() {
        this.continueOnFailure = true;
        return this;
    }

    @Override
    public JobDefinition exclusive() {
        this.exclusive = true;
        return this;
    }

    @Override
    public JobDefinition every(Duration period) {
        Validate.notNull(period, "period cannot be null");
        Validate.isTrue(period.isPositive(), "period must be more than zero");
        this.period = period;
        this.exclusive = true;
        return this;
    }

    @Override
    public JobDefinition timeout(Duration timeout) {
        Validate.notNull(timeout, "timeout cannot be null");
        Validate.isTrue(timeout.isPositive(), "timeout must be more than zero");
        this.timeout = timeout;
        return this;
    }

    @Override
    public JobDefinition input(Object... values) {
        Validate.validState(scope == JobScope.CHILD, "a definition that executes in its parent's scope takes no inputs");
        for (Object value : values) {
            Validate.notNull(value, "input values cannot be null");
            // an input is stored under the decapitalized simple name of its class; each element of a
            // collection is a bean of its own, so two of them do not collide
            String className = value.getClass().getSimpleName();
            Validate.isTrue(value instanceof Collection<?> || inputs.stream().noneMatch(input -> storedName(input).equals(storedName(value))),
                            "input already holds a %s, and inputs are told apart by the name of their class", className);
            inputs.add(value);
        }
        return this;
    }

    @Override
    public JobDefinition task(Task<?> task) {
        Validate.notNull(task, "task cannot be null");
        int sequence = tasks.size() + 1;
        if (task instanceof JobDefinitionTask nested) {
            tasks.add(new DefinitionNode(sequence, nested));
        } else {
            tasks.add(new TaskNode(sequence, task, task.getStore() != null ? task.getStore() : Store.none()));
        }
        return this;
    }

    /**
     * The nodes of this definition in execution order.
     */
    public List<JobNode> getTasks() {
        return Collections.unmodifiableList(tasks);
    }

    /**
     * Whether this definition goes on when the given one of its nodes fails.
     * @param node one of this definition's nodes
     * @return true when this definition needs none of its nodes to complete, or not that one
     */
    public boolean continuesAfterFailureOf(JobNode node) {
        return continueOnFailure || node.continueOnFailure();
    }

    /**
     * The values this definition's tasks find in the scope before the first of them runs.
     */
    public List<Object> getInputs() {
        return Collections.unmodifiableList(inputs);
    }

    private static String storedName(Object input) {
        return Introspector.decapitalize(input.getClass().getSimpleName());
    }

}
