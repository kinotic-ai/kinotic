package org.kinotic.management.api.model.repository;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A file of a repository as it is at one commit.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RepositoryFile {

    /** The file's path from the root of the repository. */
    private String path;

    /** The size of the file in bytes. */
    private long size;

    /** Whether the file holds something other than text, as far as its first bytes tell. */
    private boolean binary;

    /**
     * The file's text. Null for a binary file and for one larger than
     * {@link org.kinotic.management.api.services.ProjectCodeService#MAX_FILE_SIZE}.
     */
    private String content;

}
