package org.kinotic.grind.api.model.events;

/**
 * A task terminated with a failure. Every task below it has ended as well: one that was still
 * executing when the failure cancelled it is recorded {@code CANCELLED}.
 *
 * @param taskPath the task's position in the run's task tree
 * @param error    the failure message
 */
public record TaskFailedEvent(String taskPath, String error) implements JobRunEvent {
}
