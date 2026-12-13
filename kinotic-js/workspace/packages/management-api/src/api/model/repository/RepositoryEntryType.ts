/**
 * What a {@link RepositoryEntry} is.
 */
export enum RepositoryEntryType {

    /** A file, whose content is read by its path. */
    FILE = 'FILE',

    /** A directory, whose entries are listed by its path. */
    DIRECTORY = 'DIRECTORY',

    /** A symbolic link to another path. */
    SYMLINK = 'SYMLINK',

    /** Another repository pinned at one of its commits. */
    SUBMODULE = 'SUBMODULE',
}
