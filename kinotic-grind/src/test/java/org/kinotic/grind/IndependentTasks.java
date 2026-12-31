package org.kinotic.grind;

import org.kinotic.grind.api.annotations.Task;

/**
 * Tasks class whose first task fails and lets the job go on, and whose second completes.
 */
public class IndependentTasks {

    @Task(order = 1, continueOnFailure = true)
    public void continues() {
        throw new IllegalStateException("first failed");
    }

    @Task(order = 2)
    public void completes() {
    }

}
