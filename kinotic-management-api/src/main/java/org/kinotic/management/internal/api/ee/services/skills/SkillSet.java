package org.kinotic.management.internal.api.ee.services.skills;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;

import java.util.SortedMap;
import java.util.stream.Collectors;

/**
 * The skills of one version of Kinotic's agent plugin.
 *
 * @param version the plugin's version the skills are of
 * @param skills  the skills by name
 */
public record SkillSet(String version, SortedMap<String, Skill> skills) {

    /**
     * @return one line per skill, naming it and saying what it covers
     */
    public String catalog() {
        return skills.values().stream()
                     .map(skill -> "- " + skill.name() + ": " + skill.description())
                     .collect(Collectors.joining("\n"));
    }

    /**
     * Reads a file of a skill.
     *
     * @param skillName the skill's name
     * @param file      the file's path in the skill, or blank for {@link Skill#SKILL_FILE}
     * @return the file's content followed by the paths of the skill's other files; for a skill or a file there is
     * none of, the names of the skills or of the skill's files instead
     */
    public String read(String skillName, String file) {
        Skill skill = skills.get(StringUtils.strip(skillName));
        String path = StringUtils.isBlank(file) ? Skill.SKILL_FILE : Strings.CS.removeStart(file.strip(), "/");
        String ret;
        if (skill == null) {
            ret = "Unknown skill. The skills are: " + String.join(", ", skills.keySet());
        } else if (!skill.files().containsKey(path)) {
            ret = "The skill " + skill.name() + " has no file " + path + ". Its files are:\n"
                  + String.join("\n", skill.files().keySet());
        } else {
            String others = skill.files().keySet().stream()
                                 .filter(other -> !other.equals(path))
                                 .collect(Collectors.joining("\n"));
            ret = skill.files().get(path)
                  + (others.isEmpty() ? "" : "\n\nThe skill's other files:\n" + others);
        }
        return ret;
    }
}
