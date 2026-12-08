package org.kinotic.domain.api.model.use;

/**
 * The phases of an {@link UseView}'s build.
 */
public enum UseViewStatusType {
    /**
     * A build job is bundling the view's source.
     */
    BUILDING,
    /**
     * The bundle of the view's source is stored and can be loaded.
     */
    BUILT,
    /**
     * The build of the view's source failed.
     */
    FAILED
}
