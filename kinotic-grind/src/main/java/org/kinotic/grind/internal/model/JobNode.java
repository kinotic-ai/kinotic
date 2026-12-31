package org.kinotic.grind.internal.model;

/**
 * One node of a {@link DefaultJobDefinition}'s task tree, executed by the
 * {@link JobInterpreter}.
 */
public sealed interface JobNode permits TaskNode, DefinitionNode {

    /**
     * The 1-based position of this node within its parent definition.
     * @return the sequence number
     */
    int sequence();

    /**
     * The description shown in run records.
     * @return the description
     */
    String description();

    /**
     * The key of the icon a console shows for this node.
     * @return the icon, or null for its default
     */
    String icon();

    /**
     * Whether the parent definition goes on when this node fails.
     * @return true when the parent does not need this node to complete
     */
    boolean continueOnFailure();

}
