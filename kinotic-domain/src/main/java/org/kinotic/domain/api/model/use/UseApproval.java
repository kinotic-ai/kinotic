package org.kinotic.domain.api.model.use;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * An action the assistant wants to take for the user, which waits for the user to approve or decline it.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UseApproval {

    /**
     * Names the approval in the user's decision.
     */
    private String id;
    /**
     * The name of the tool the action calls.
     */
    private String tool;

    /**
     * The display title of the action, such as the service and function it calls.
     */
    private String title;

    /**
     * The arguments the action is taken with, as a JSON object.
     */
    private String arguments;

    /**
     * Whether the action may delete or overwrite data.
     */
    private boolean destructive;
}
