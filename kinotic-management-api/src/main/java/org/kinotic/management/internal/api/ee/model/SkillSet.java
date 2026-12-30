package org.kinotic.management.internal.api.ee.model;

import java.util.SortedMap;

/**
 * The skills of one version of Kinotic's agent plugin.
 *
 * @param version the plugin's version the skills are of
 * @param skills  the skills by name
 */
public record SkillSet(String version, SortedMap<String, Skill> skills) {
}
