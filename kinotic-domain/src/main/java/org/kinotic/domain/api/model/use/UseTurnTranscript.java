package org.kinotic.domain.api.model.use;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Everything the assistant said and did in one recorded turn of a conversation in which an application is built
 * with Kin, in full, for the system's reviewers. It belongs to the turn's {@link UseConversationReview} and is
 * deleted with it, and is kept for about thirty days otherwise.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class UseTurnTranscript {

    /**
     * The conversation's id and the turn's position, as {@code <conversationId>:<turn>}.
     */
    private String id;

    private String organizationId;

    /**
     * The application built in the conversation.
     */
    private String applicationId;

    private String conversationId;

    /**
     * The position of the turn in the turns of the conversation's review.
     */
    private int turn;

    /**
     * When the turn started, sent as {@code @timestamp}.
     */
    @JsonProperty("@timestamp")
    private Date started;

    /**
     * What the assistant said and did, in the order it did.
     */
    private List<UseTranscriptEntry> entries = new ArrayList<>();

}
