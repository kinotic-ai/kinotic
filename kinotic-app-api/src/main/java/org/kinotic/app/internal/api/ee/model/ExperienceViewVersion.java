package org.kinotic.app.internal.api.ee.model;

import java.util.Date;

/**
 * One saved version of a view: what the view was named, what it showed and its source at that version.
 *
 * @param version     the version's number, counted from 1
 * @param name        the view's name at the version
 * @param description what the view showed at the version
 * @param source      the version's source, an ES module
 * @param created     when the version was saved
 */
public record ExperienceViewVersion(long version, String name, String description, String source, Date created) {
}
