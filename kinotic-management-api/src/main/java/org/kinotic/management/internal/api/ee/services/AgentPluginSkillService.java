package org.kinotic.management.internal.api.ee.services;

import io.vertx.core.Future;
import io.vertx.core.json.JsonObject;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.apache.commons.lang3.Validate;
import org.kinotic.domain.api.ee.services.use.UseFunctionTool;
import org.kinotic.domain.api.ee.services.use.UseTool;
import org.kinotic.management.api.config.KinoticManagementApiProperties;
import org.kinotic.management.internal.api.ee.model.Skill;
import org.kinotic.management.internal.api.ee.model.SkillSet;
import org.kinotic.management.internal.api.services.github.client.GitHubApiClient;
import org.kinotic.management.internal.api.services.template.TemplateTarball;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

/**
 * The skills of Kinotic's agent plugin, the guides a coding agent follows to build a Kinotic application, for
 * Kin to read. They are read from the plugin's repository on GitHub and kept up to date with it; until that
 * succeeds, and wherever GitHub cannot be reached, they are the copy of the plugin this server was built with.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AgentPluginSkillService {

    private static final String PLUGIN_REPOSITORY = "kinotic-ai/agent-plugin";
    // where the build keeps its copy of the plugin: its manifest, and its skills laid out as in the repository
    private static final String BUNDLED_PLUGIN = "agent-plugin/";
    private static final String BUNDLED_MANIFEST = BUNDLED_PLUGIN + "plugin.json";
    private static final String REPOSITORY_MANIFEST = ".claude-plugin/plugin.json";
    private static final String SKILLS_DIR = "skills/";
    private static final String FRONTMATTER_DELIMITER = "---";
    // how long the skills are used before the plugin's repository is read again
    private static final Duration REFRESH_INTERVAL = Duration.ofMinutes(15);
    private static final Duration CALL_TIMEOUT = Duration.ofSeconds(30);
    private static final Duration DOWNLOAD_TIMEOUT = Duration.ofMinutes(2);

    private final GitHubApiClient gitHubApiClient;
    private final KinoticManagementApiProperties properties;

    private volatile SkillSet current;
    private volatile long refreshedAt;
    private final AtomicBoolean refreshing = new AtomicBoolean();

    @PostConstruct
    void init() {
        current = readBundled();
        refresh();
    }

    /**
     * @return the skills as last read. Once they were read fifteen minutes ago, the plugin's repository is read
     * again in the background, and a later call returns what that read found.
     */
    public SkillSet findSkills() {
        if (System.nanoTime() - refreshedAt > REFRESH_INTERVAL.toNanos()) {
            refresh();
        }
        return current;
    }

    /**
     * @param skillSet the skills to list
     * @return one line per skill, naming it and saying what it covers
     */
    public String catalogOf(SkillSet skillSet) {
        return skillSet.skills().values().stream()
                       .map(skill -> "- " + skill.name() + ": " + skill.description())
                       .collect(Collectors.joining("\n"));
    }

    /**
     * @return the tool Kin reads a skill's files with
     */
    public UseTool tool() {
        return new UseFunctionTool(
                "readSkill", "Read Kinotic's guides",
                "Reads one of Kinotic's skills, the guides to building a Kinotic application that your instructions list. "
                        + "Call it before you explain or carry out anything a skill covers.",
                "{\"type\": \"object\", \"properties\": {\"skill\": {\"type\": \"string\", \"description\": "
                        + "\"The skill's name\"}, \"file\": {\"type\": \"string\", \"description\": \"A file of the skill, "
                        + "as an earlier call listed it. Leave it out for the skill's main file.\"}}, \"required\": [\"skill\"]}",
                CALL_TIMEOUT,
                (input, turn) -> Future.succeededFuture(readSkill((String) input.get("skill"), (String) input.get("file"))));
    }

    // the file's content followed by the paths of the skill's other files; a blank file is the skill's SKILL.md, and
    // an unknown skill or file answers with the names there are instead
    private String readSkill(String skillName, String file) {
        SkillSet skillSet = findSkills();
        Skill skill = skillSet.skills().get(StringUtils.strip(skillName));
        String path = StringUtils.isBlank(file) ? Skill.SKILL_FILE : Strings.CS.removeStart(file.strip(), "/");
        String ret;
        if (skill == null) {
            ret = "Unknown skill. The skills are: " + String.join(", ", skillSet.skills().keySet());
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

    // one read at a time; a failed read keeps the skills read before it and is tried again after the interval
    private void refresh() {
        if (refreshing.compareAndSet(false, true)) {
            // a download that stalls would otherwise hold every later refresh off
            gitHubApiClient.downloadPublicTarball(PLUGIN_REPOSITORY, properties.getManagementApi().getAgentPluginBranch())
                           .timeout(DOWNLOAD_TIMEOUT)
                           .map(tarball -> readRepository(tarball.getBytes()))
                           .onComplete(read -> {
                               if (read.succeeded()) {
                                   if (!read.result().version().equals(current.version())) {
                                       log.info("Read version {} of Kinotic's skills {} from {}", read.result().version(),
                                                read.result().skills().keySet(), PLUGIN_REPOSITORY);
                                   }
                                   current = read.result();
                               } else {
                                   log.warn("Kinotic's skills could not be read from {}, keeping version {}: {}",
                                            PLUGIN_REPOSITORY, current.version(), read.cause().getMessage());
                               }
                               refreshedAt = System.nanoTime();
                               refreshing.set(false);
                           });
        }
    }

    private static SkillSet readRepository(byte[] tarball) {
        Map<String, String> files = new TreeMap<>();
        TemplateTarball.parse(tarball).forEach((path, file) -> {
            if (path.equals(REPOSITORY_MANIFEST) || isSkillFile(path)) {
                files.put(path, new String(file.content(), StandardCharsets.UTF_8));
            }
        });
        return skillSet(files.remove(REPOSITORY_MANIFEST), files);
    }

    private static SkillSet readBundled() {
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        Map<String, String> files = new TreeMap<>();
        try {
            for (Resource resource : resolver.getResources("classpath:" + BUNDLED_PLUGIN + SKILLS_DIR + "**/*.md")) {
                // a resource's URL ends with its path under the bundled plugin, whether it is a file or in a jar
                String path = SKILLS_DIR + StringUtils.substringAfterLast(resource.getURL().toString(), BUNDLED_PLUGIN + SKILLS_DIR);
                files.put(path, resource.getContentAsString(StandardCharsets.UTF_8));
            }
            return skillSet(resolver.getResource("classpath:" + BUNDLED_MANIFEST).getContentAsString(StandardCharsets.UTF_8), files);
        } catch (IOException e) {
            throw new UncheckedIOException("The bundled copy of Kinotic's skills could not be read", e);
        }
    }

    private static boolean isSkillFile(String path) {
        return path.startsWith(SKILLS_DIR) && path.endsWith(".md");
    }

    // the skills of the files, given by their path in the plugin, at the version the plugin's manifest states
    private static SkillSet skillSet(String manifest, Map<String, String> filesByPath) {
        Validate.validState(manifest != null, "The plugin has no manifest");
        String version = new JsonObject(manifest).getString("version");
        Validate.validState(StringUtils.isNotBlank(version), "The plugin's manifest states no version");
        Map<String, SortedMap<String, String>> filesBySkill = new TreeMap<>();
        filesByPath.forEach((path, content) -> {
            String inSkills = path.substring(SKILLS_DIR.length());
            String file = StringUtils.substringAfter(inSkills, "/");
            if (!file.isEmpty()) {
                filesBySkill.computeIfAbsent(StringUtils.substringBefore(inSkills, "/"), name -> new TreeMap<>())
                            .put(file, content);
            }
        });
        SortedMap<String, Skill> skills = new TreeMap<>();
        filesBySkill.forEach((name, files) -> {
            Skill skill = skill(name, files);
            if (skill != null) {
                skills.put(name, skill);
            }
        });
        Validate.validState(!skills.isEmpty(), "Version %s of the plugin has no skills", version);
        return new SkillSet(version, skills);
    }

    // the skill, with the frontmatter of its SKILL.md read into its description, or null when it states none
    private static Skill skill(String name, SortedMap<String, String> files) {
        String skillFile = files.get(Skill.SKILL_FILE);
        Skill ret = null;
        if (skillFile != null && skillFile.startsWith(FRONTMATTER_DELIMITER)) {
            int end = skillFile.indexOf("\n" + FRONTMATTER_DELIMITER, FRONTMATTER_DELIMITER.length());
            if (end > 0) {
                Object frontmatter = new Yaml(new SafeConstructor(new LoaderOptions()))
                        .load(skillFile.substring(FRONTMATTER_DELIMITER.length(), end));
                Object description = frontmatter instanceof Map<?, ?> map ? map.get("description") : null;
                if (description instanceof String text && !text.isBlank()) {
                    SortedMap<String, String> bodies = new TreeMap<>(files);
                    bodies.put(Skill.SKILL_FILE, skillFile.substring(end + FRONTMATTER_DELIMITER.length() + 1).strip());
                    ret = new Skill(name, StringUtils.normalizeSpace(text), bodies);
                }
            }
        }
        if (ret == null) {
            log.warn("The skill {} states no description in the frontmatter of its {}, so it is left out", name, Skill.SKILL_FILE);
        }
        return ret;
    }
}
