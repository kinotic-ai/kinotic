package org.kinotic.management.internal.api.model;

import java.util.List;

/**
 * The files a repository holds at a commit.
 *
 * @param paths     the path of every file the repository's host listed
 * @param truncated whether the repository holds more files than its host lists, so some are missing from
 *                  {@code paths}
 */
public record GitTree(List<String> paths, boolean truncated) {
}
