package org.kinotic.domain.api.model.use;

/**
 * The reconciled state of an {@link UseView}: the shape both the intent and the observation take, so a
 * view is in its desired state exactly when the two are equal. Intent names {@link UseViewStatusType#BUILT}
 * and the version of the source it wants built; observation names the phase the build is in and the version whose
 * bundle is stored.
 *
 * @param phase   the build's phase
 * @param version the version of the view's source, or 0 while no bundle is stored
 */
public record UseViewState(UseViewStatusType phase, long version) {

    /**
     * The version a state's bundle holds, or 0 when there is no state: what stays loadable through a build that
     * has not finished, or failed.
     */
    public static long versionOf(UseViewState state) {
        return state == null ? 0 : state.version();
    }
}
