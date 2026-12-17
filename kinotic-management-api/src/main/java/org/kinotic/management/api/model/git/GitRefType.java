package org.kinotic.management.api.model.git;

/**
 * What a {@link GitRef} is.
 */
public enum GitRefType {

    /** A branch, which moves with each commit made to it. */
    BRANCH,

    /** A tag, which names one commit. */
    TAG

}
