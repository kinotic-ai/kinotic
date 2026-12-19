package org.kinotic.domain.api.model.use;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * An issue the assistant reported in a chat turn for the people who review conversations: something the user
 * asked for that Kinotic cannot do, or something the user said is wrong with what the assistant built.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UseReportedIssue {

    /**
     * What the turn is flagged with for the issue: {@link UseTurnFlagType#MISSING_FEATURE} or
     * {@link UseTurnFlagType#WRONG_RESULT}.
     */
    private UseTurnFlagType flag;

    /**
     * What the issue is, named in a few words: the thing Kinotic cannot do, or the thing that is wrong.
     */
    private String subject;

    /**
     * What the user wanted or said, in a sentence or two.
     */
    private String detail;

}
