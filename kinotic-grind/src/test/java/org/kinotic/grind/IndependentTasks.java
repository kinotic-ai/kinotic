package org.kinotic.grind;

import org.kinotic.grind.api.annotations.Task;

/**
 * Tasks class whose first task continues on failure, which leaves the second to run, and whose second
 * does not, which stops the third.
 */
public class IndependentTasks {

    @Task(order = 1, continueOnFailure = true)
    public void continues() {
        throw new IllegalStateException("first failed");
    }

    @Task(order = 2)
    public void stops() {
        throw new IllegalStateException("second failed");
    }

    @Task(order = 3)
    public void neverRuns() {
    }

}
