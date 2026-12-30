package org.kinotic.domain.api.model.use;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.domain.api.model.ApplicationScoped;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * One conversation between a user and Kin, the assistant of the User Specific Experience. A conversation belongs
 * to the user who started it, and only that user continues it. No other user reads it; a conversation in which an
 * application is built is also read by the system's reviewers.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class UseConversation implements ApplicationScoped<String> {

    private String id;

    private String organizationId;

    /**
     * The application the user is signed in to, or null for a member of the organization itself.
     */
    private String applicationId;

    /**
     * The id of the participant who started the conversation.
     */
    private String ownerId;

    /**
     * What the conversation is about, taken from the user's first message.
     */
    private String title;

    /**
     * The messages in the order they were written.
     */
    private List<UseMessage> messages = new ArrayList<>();

    private Date created;

    private Date updated;
}
