package org.kinotic.management.api.model.telemetry;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.util.ArrayList;
import java.util.List;

/**
 * A page of a workload's log over its run.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class WorkloadLogPage {

    /**
     * The lines, oldest first, in the order the workload wrote them.
     */
    private List<WorkloadLogLine> lines = new ArrayList<>();

    /**
     * What to pass as {@code before} to read the lines written ahead of these, or null when this page
     * reaches the start of the run.
     */
    private String before;

}
