package org.kinotic.domain.api.model.use;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Something the assistant reported about a chat turn for the people who review conversations.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UseAssistantReport {

    /**
     * What the turn is flagged with for the report: {@link UseTurnFlagType#MISSING_FEATURE} or
     * {@link UseTurnFlagType#WRONG_RESULT}.
     */
    private UseTurnFlagType flag;

    /**
     * What the report is about, named in a few words: the thing Kinotic cannot do, or the thing that is wrong.
     */
    private String subject;

    /**
     * What the user wanted or said, in a sentence or two.
     */
    private String detail;

}
