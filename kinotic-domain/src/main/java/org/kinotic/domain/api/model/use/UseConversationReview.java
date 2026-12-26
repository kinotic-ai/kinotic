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
 * What the system's reviewers read about one conversation in which an application is built with Kin: a record of
 * each of its turns, and what they add up to. It has the id of its {@link UseConversation}, which holds what was
 * said, and is deleted with it.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class UseConversationReview implements ApplicationScoped<String> {

    /**
     * The id of the conversation.
     */
    private String id;

    private String organizationId;

    /**
     * The application built in the conversation.
     */
    private String applicationId;

    /**
     * The id of the participant who holds the conversation.
     */
    private String ownerId;

    /**
     * The conversation's title, as it was at its latest turn.
     */
    private String title;

    /**
     * Every flag any of the conversation's turns carries.
     */
    private List<UseTurnFlagType> flags = new ArrayList<>();

    /**
     * The conversation's turns in the order they ran.
     */
    private List<UseTurnRecord> turns = new ArrayList<>();

    /**
     * When the first recorded turn started.
     */
    private Date created;

    /**
     * When the latest turn ended.
     */
    private Date updated;
}
