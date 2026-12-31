package org.kinotic.grind.internal.model;

import org.kinotic.grind.internal.api.model.DefaultJobDefinition;
import org.kinotic.grind.internal.api.model.JobDefinitionTask;

/**
 * A task that executes a nested {@link DefaultJobDefinition}.
 *
 * @param sequence the node's position within its parent definition
 * @param task     the task holding the definition to execute
 */
public record DefinitionNode(int sequence, JobDefinitionTask task) implements JobNode {

    /**
     * @return the nested definition to execute
     */
    public DefaultJobDefinition definition() {
        return task.getDefinition();
    }

    @Override
    public String description() {
        return task.getDescription();
    }

    @Override
    public String icon() {
        return task.getIcon();
    }

    @Override
    public boolean continueOnFailure() {
        return task.isContinueOnFailure();
    }

}
