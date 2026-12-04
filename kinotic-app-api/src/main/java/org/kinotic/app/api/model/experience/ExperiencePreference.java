package org.kinotic.app.api.model.experience;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.domain.api.model.ApplicationScoped;

import java.util.Date;

/**
 * Something a user of an application asked the Kinotic assistant of the User Specific Experience to remember,
 * such as how they like their data shown. The assistant follows the user's preferences in every turn. A
 * preference belongs to the user who stated it, and only that user reads or removes it.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class ExperiencePreference implements ApplicationScoped<String> {

    private String id;

    private String organizationId;

    private String applicationId;

    /**
     * The id of the participant the preference belongs to.
     */
    private String ownerId;

    /**
     * The preference, in the words it was stated in.
     */
    private String text;

    private Date created;
}
