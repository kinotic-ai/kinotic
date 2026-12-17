package org.kinotic.management.internal.api.services;

import java.util.List;

/**
 * The files on a repository's default branch.
 *
 * @param paths     the path of every file the repository's host listed
 * @param truncated whether the repository holds more files than its host lists, so some are missing from
 *                  {@code paths}
 */
public record RepoTree(List<String> paths, boolean truncated) {
}
