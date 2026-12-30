package org.kinotic.grind;

import org.kinotic.grind.api.annotations.Task;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.Temporal;

/**
 * Tasks class whose tasks return one declared type, each as a class of its own.
 */
public class SchedulingTasks {

    private final TaskProbe probe;

    public SchedulingTasks(TaskProbe probe) {
        this.probe = probe;
    }

    @Task(order = 1)
    public Temporal pickDay() {
        return LocalDate.of(2027, 1, 4);
    }

    @Task(order = 2)
    public Temporal pickTime(Temporal day) {
        return LocalDateTime.of((LocalDate) day, LocalTime.NOON);
    }

    @Task(order = 3)
    public void book(Temporal time) {
        probe.record(time.toString());
    }

}
