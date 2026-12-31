package org.kinotic.management.api.model.git;

/**
 * What a {@link GitEntry} is.
 */
public enum GitEntryType {

    /** A file, whose content is read by its path. */
    FILE,

    /** A directory, whose entries are listed by its path. */
    DIRECTORY,

    /** A symbolic link to another path. */
    SYMLINK,

    /** Another repository pinned at one of its commits. */
    SUBMODULE

}
