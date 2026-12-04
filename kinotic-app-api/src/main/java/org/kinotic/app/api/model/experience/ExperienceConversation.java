package org.kinotic.app.api.model.experience;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.domain.api.model.ApplicationScoped;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * One conversation between a user of an application and the Kinotic assistant of the User Specific Experience.
 * A conversation belongs to the user who started it, and only that user reads or continues it.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class ExperienceConversation implements ApplicationScoped<String> {

    private String id;

    private String organizationId;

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
    private List<ExperienceMessage> messages = new ArrayList<>();

    private Date created;

    private Date updated;
}
