package org.kinotic.management.internal.api.ee.services.skills;

import java.util.SortedMap;

/**
 * One skill of Kinotic's agent plugin: a guide to one part of building a Kinotic application.
 *
 * @param name        the skill's name, which is its directory in the plugin
 * @param description what the skill covers, from the frontmatter of its {@link #SKILL_FILE}
 * @param files       the skill's Markdown files by their path in the skill; the {@link #SKILL_FILE} is held
 *                    without its frontmatter
 */
public record Skill(String name, String description, SortedMap<String, String> files) {

    /** The file every skill has, which a reader of the skill starts with. */
    public static final String SKILL_FILE = "SKILL.md";
}
