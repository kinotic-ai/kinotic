package org.kinotic.management.internal.api.model;

/**
 * A file of a commit to a project's repository.
 *
 * @param path    the file's path from the repository's root
 * @param content the file's full new content as text, or null to delete the file
 */
public record GitFileChange(String path, String content) {
}
