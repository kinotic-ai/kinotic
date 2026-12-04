package org.kinotic.app.api.model.use;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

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
}
