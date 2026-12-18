package org.kinotic.domain.api.model.use;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.domain.api.model.ApplicationScoped;

import java.util.Date;

/**
 * The record that a system user opened an organization's conversation to review it.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class UseReviewRead implements ApplicationScoped<String> {

    private String id;

    /**
     * The organization whose conversation was opened.
     */
    private String organizationId;

    private String applicationId;

    private String conversationId;

    /**
     * The id of the system user who opened the conversation.
     */
    private String readerId;

    /**
     * When the conversation was opened.
     */
    private Date read;
}
