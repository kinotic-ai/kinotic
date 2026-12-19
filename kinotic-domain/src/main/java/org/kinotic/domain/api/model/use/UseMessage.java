package org.kinotic.domain.api.model.use;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * One message of an {@link UseConversation}.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UseMessage {

    private UseMessageRole role;

    private String text;

    /**
     * When the message was added to the conversation: when the user sent it, or when the assistant's reply was
     * recorded; null for a message added before messages were timed.
     */
    private Date sent;

    /**
     * The ids of the views the assistant built or changed in the reply, in the order it showed them; empty for a
     * message of the user.
     */
    private List<String> viewIds = new ArrayList<>();

    /**
     * The tool calls the assistant made in the reply, in the order it made them; empty for a message of the user.
     */
    private List<UseStep> steps = new ArrayList<>();

    /**
     * How the turn that produced the reply ended; null for a message of the user.
     */
    private UseTurnOutcome outcome;
    /**
     * The action the reply waits on the user's decision for; null when it waits on none.
     */
    private UseApproval approval;
}
