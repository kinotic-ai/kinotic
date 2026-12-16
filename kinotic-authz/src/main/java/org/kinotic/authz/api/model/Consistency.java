package org.kinotic.authz.api.model;

/**
 * Whether a check may be answered from the engine's caches. The engine caches the subproblems a check resolves
 * and invalidates them as its controller sees writes, so a cached answer can predate a write by the controller's
 * interval: a permission revoked a moment before may still be allowed.
 * Created by Navíd Mitchell 🤪on 10/4/26
 */
public enum Consistency {
    /** Answers from the engine's caches: the cost of every check a request makes. */
    MINIMIZE_LATENCY,
    /**
     * Answers from the stored relationships alone, so a permission revoked before the check is refused: for a
     * question a stale allow would make a security event.
     */
    HIGHER_CONSISTENCY
}
