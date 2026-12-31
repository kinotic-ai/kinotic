package org.kinotic.management.api.model.git;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A name a repository gives one of its commits: a branch or a tag.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GitRef {

    /** The name, such as {@code main} or {@code v1.0.0}. */
    private String name;

    /** Whether the name is a branch or a tag. */
    private GitRefType type;

    /** The SHA of the commit the name points at. */
    private String commitSha;

}
