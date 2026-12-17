package org.kinotic.domain.api.model.use;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.domain.api.model.ApplicationScoped;

import java.util.Date;

/**
 * What one chat turn of the User Specific Experience used of the model that answered it: one record for each
 * message a user sent Kin, with the tokens every call of the turn to the model added up to.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class UseTurnUsage implements ApplicationScoped<String> {

    private String id;

    private String organizationId;

    /**
     * The application of the conversation, or null for a conversation about the organization.
     */
    private String applicationId;

    /**
     * The id of the participant who sent the message.
     */
    private String ownerId;

    private String conversationId;

    /**
     * The model that answered, as the provider names it, or null while the turn has had no answer.
     */
    private String model;

    /**
     * Every input token of the turn, including those read from and written to the provider's prompt cache.
     */
    private long inputTokens;

    private long outputTokens;

    /**
     * The part of the input tokens the provider read from its prompt cache.
     */
    private long cacheReadTokens;

    /**
     * The part of the input tokens the provider wrote to its prompt cache.
     */
    private long cacheWriteTokens;

    /**
     * When the turn started.
     */
    private Date started;
}
