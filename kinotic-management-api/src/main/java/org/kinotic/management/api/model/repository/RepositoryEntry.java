package org.kinotic.management.api.model.repository;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One entry of a directory of a repository.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RepositoryEntry {

    /** The entry's name within its directory. */
    private String name;

    /** The entry's path from the root of the repository, with {@code /} between its segments. */
    private String path;

    /** What the entry is. */
    private RepositoryEntryType type;

    /** The size of a file in bytes; 0 for every other type of entry. */
    private long size;

}
