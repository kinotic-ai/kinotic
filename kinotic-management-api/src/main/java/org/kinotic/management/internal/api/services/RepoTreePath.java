package org.kinotic.management.internal.api.services;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Collectors;
import org.apache.commons.lang3.Validate;

/**
 * Guards repo-relative paths that originate outside this system, in a template or
 * in what a model asks for, against directory traversal. A path that resolves
 * outside the repository root — via {@code ..} or an absolute path, whether
 * authored that way or produced by rendering a property value into a path — is
 * rejected. Internal {@code ../} that stays within the root is allowed.
 */
public final class RepoTreePath {

    private static final Path ROOT = Path.of("/__repo_root__");
    private static final String SYMLINK_MODE = "120000";

    private RepoTreePath() {
    }

    public static String requireContained(String path) {
        Path resolved = ROOT.resolve(path).normalize();
        if (resolved.equals(ROOT) || !resolved.startsWith(ROOT)) {
            throw new IllegalArgumentException("Path escapes the repository root: " + path);
        }
        return path;
    }

    /**
     * @return the path as a repository host names the file: from the repository root, without {@code .} or {@code ..}
     * @throws IllegalArgumentException when the path resolves outside the repository root
     */
    public static String toRepoPath(String path) {
        return ROOT.relativize(ROOT.resolve(requireContained(path)).normalize()).toString();
    }

    /**
     * Refuses new content for a symbolic link, whose content is the path it points at and which a host reads as the
     * file it points at.
     *
     * @param mode the Git mode of the file the repository holds at the path, or null when it holds none
     * @throws IllegalStateException when the mode is a symbolic link's
     */
    public static void requireWritable(String path, String mode) {
        Validate.validState(!SYMLINK_MODE.equals(mode), "%s is a symbolic link, which cannot be written; change the file it points at", path);
    }

    /**
     * @return {@link #toRepoPath} of the path with each of its segments percent-encoded, as it is written in the path
     * of a URL of a repository host's API
     * @throws IllegalArgumentException when the path resolves outside the repository root
     */
    public static String toUrlPath(String path) {
        return Arrays.stream(toRepoPath(path).split("/"))
                     .map(segment -> URLEncoder.encode(segment, StandardCharsets.UTF_8).replace("+", "%20"))
                     .collect(Collectors.joining("/"));
    }
}
