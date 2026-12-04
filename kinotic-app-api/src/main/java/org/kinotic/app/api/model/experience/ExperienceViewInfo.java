package org.kinotic.app.api.model.experience;

import org.kinotic.domain.api.model.experience.ExperienceViewStatusType;

import java.util.Date;

/**
 * A view the assistant wrote for the user, as the application's page needs it to list and load it.
 *
 * @param id          the view's id
 * @param name        the view's name
 * @param description what the view shows
 * @param pinned      whether the user keeps the view among their saved views
 * @param url         the path of the built bundle within the application's site, an ES module that exports
 *                    {@code mount}, or null while none is built
 * @param version     the number of the view's latest saved version, counted from 1
 * @param status      the phase the build of the view's latest version is in
 * @param failure     why the last build failed, or null when it did not
 * @param updated     when the view was last changed
 */
public record ExperienceViewInfo(String id,
                                 String name,
                                 String description,
                                 boolean pinned,
                                 String url,
                                 long version,
                                 ExperienceViewStatusType status,
                                 String failure,
                                 Date updated) {
}
