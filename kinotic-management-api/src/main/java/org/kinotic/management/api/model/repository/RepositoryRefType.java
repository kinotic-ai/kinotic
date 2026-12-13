package org.kinotic.management.api.model.repository;

/**
 * What a {@link RepositoryRef} is.
 */
public enum RepositoryRefType {

    /** A branch, which moves with each commit made to it. */
    BRANCH,

    /** A tag, which names one commit. */
    TAG

}
