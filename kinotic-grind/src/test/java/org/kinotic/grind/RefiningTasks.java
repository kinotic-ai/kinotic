package org.kinotic.grind;

import org.kinotic.grind.api.annotations.Task;

/**
 * Tasks class constructed with a job input that its tasks replace with later versions of it.
 */
public class RefiningTasks {

    private final ProjectRef original;
    private final TaskProbe probe;

    public RefiningTasks(ProjectRef original, TaskProbe probe) {
        this.original = original;
        this.probe = probe;
        probe.instantiations.incrementAndGet();
    }

    @Task(order = 1)
    public ProjectRef fork() {
        return new ProjectRef(original.id() + "-fork");
    }

    @Task(order = 2)
    public ProjectRef rename(ProjectRef project) {
        return new ProjectRef(project.id() + "-renamed");
    }

    @Task(order = 3)
    public void ship(ProjectRef project) {
        probe.record(original.id() + " -> " + project.id());
    }

}
