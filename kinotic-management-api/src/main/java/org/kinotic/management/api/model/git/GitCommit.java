package org.kinotic.management.api.model.git;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * A commit of a repository.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GitCommit {

    /** The commit's SHA, which also reads the repository as it was at this commit when given as a ref. */
    private String sha;

    /** The commit's message. */
    private String message;

    /** The name of the commit's author. */
    private String authorName;

    /** When the author made the commit. */
    private Date authored;

}
