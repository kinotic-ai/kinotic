package org.kinotic.management.api.model.repository;

/**
 * What a {@link RepositoryEntry} is.
 */
public enum RepositoryEntryType {

    /** A file, whose content is read by its path. */
    FILE,

    /** A directory, whose entries are listed by its path. */
    DIRECTORY,

    /** A symbolic link to another path. */
    SYMLINK,

    /** Another repository pinned at one of its commits. */
    SUBMODULE

}
