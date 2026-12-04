package org.kinotic.domain.api.model.experience;

/**
 * The phases of an {@link ExperienceView}'s build.
 */
public enum ExperienceViewStatusType {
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
