package org.kinotic.app.api.model.experience;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One message of an {@link ExperienceConversation}.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ExperienceMessage {

    private ExperienceMessageRole role;

    private String text;
}
