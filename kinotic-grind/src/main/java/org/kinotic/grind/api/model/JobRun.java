package org.kinotic.grind.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.domain.api.model.Watched;
import org.kinotic.domain.api.model.WatchedState;

import java.util.Date;

/**
 * The persistent record of one execution of a {@link JobDefinition}. The individual tasks
 * executed during the run are recorded as {@link TaskRecord}s referencing this run's id.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class JobRun implements Watched {

    /**
     * Unique identifier for this run.
     */
    private String id;

    /**
     * The name of the {@link JobDefinition} this run executed.
     */
    private String name;

    /**
     * The Organization this run executed on behalf of, or {@code null} for system runs.
     */
    private String organizationId;

    /**
     * The Application this run executed on behalf of, or {@code null} if none.
     */
    private String applicationId;

    /**
     * The Project this run executed on behalf of, or {@code null} if none.
     */
    private String projectId;

    /**
     * The version of the {@link JobDefinition} this run executed.
     */
    private String version;

    /**
     * The description of the executed {@link JobDefinition}.
     */
    private String description;

    /**
     * Current status of the run.
     */
    private ExecutionStatus status = ExecutionStatus.RUNNING;

    /**
     * The failure message when {@link #status} is {@link ExecutionStatus#FAILED}, or that of the
     * first task to fail when it is {@link ExecutionStatus#WARNING}.
     */
    private String error;

    /**
     * The id of the {@link JobRun} this run resumed, or null if this run was not a resume.
     */
    private String resumedFrom;

    /**
     * The id of the node executing this run. While the run executes, its live event stream is
     * available only on this node, so watch requests are routed to it.
     */
    private String nodeId;

    /**
     * When the run started executing.
     */
    private Date started;

    /**
     * When the run reached a terminal status.
     */
    private Date finished;

    /**
     * What the platform keeps on this run beside the executing node's own record: that the node left
     * the cluster while the run was live, and the deployment the run was made by.
     */
    private WatchedState state = new WatchedState();

}
