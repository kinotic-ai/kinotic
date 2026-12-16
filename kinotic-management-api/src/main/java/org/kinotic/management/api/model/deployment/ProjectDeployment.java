package org.kinotic.management.api.model.deployment;

import org.kinotic.management.api.model.Project;
import org.kinotic.domain.api.model.ApplicationScoped;
import org.kinotic.domain.api.model.Reconcilable;
import org.kinotic.domain.api.model.ReconcileState;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.util.Date;

/**
 * Records where a {@link Project}'s code is deployed: the node holding the checkout, the sync
 * workload and identity of its deployments, the artifacts of the synced commit, and what the
 * deployment should be beside what it is. The microservices themselves are recorded one per
 * {@link MicroserviceDeployment}. One row per project; {@link #id} equals the project id.
 * Absence of a row means the project has never been deployed.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class ProjectDeployment implements Reconcilable<DeploymentState>, ApplicationScoped<String> {

    /**
     * The id of the deployment, always equal to the id of the deployed project.
     */
    private String id;

    private String organizationId;

    private String applicationId;

    /**
     * The id of the node hosting the project's checkout directory and every workload of its
     * deployments.
     */
    private String nodeId;

    /**
     * Absolute path on the node of the host directory holding the project's checkout.
     * The sync workload mounts it read-write; the runtime workloads mount it read-only.
     */
    private String hostDir;

    /**
     * The id of the sync workload of the most recent deployment run, or {@code null} before the
     * first run resolved its target. The workload is destroyed when its run ends; its logs stay
     * in the organization's log store under this id.
     */
    private String syncWorkloadId;

    /**
     * The id of the UI publish workload of the most recent deployment run, or {@code null} before
     * a run has published a UI. The workload is destroyed when its run ends; its logs stay in the
     * organization's log store under this id.
     */
    private String uiPublishWorkloadId;

    /**
     * The id of the SBOM workload of the most recent deployment run, or {@code null} before the
     * first run resolved its target. The workload runs only when the project has no SBOM of the
     * dependencies its sync reported, and is destroyed when its run ends; its logs stay in the
     * organization's log store under this id.
     */
    private String sbomWorkloadId;

    /**
     * The id of the machine identity the sync workload authenticates as, or {@code null}
     * before the project's first deployment. Its secret is reissued for every deployment.
     */
    private String syncMachineIdentityId;

    /**
     * The artifacts the sync workload found in the checkout of the commit it last synced, or
     * {@code null} before a sync has reported any.
     */
    private ProjectArtifacts artifacts;

    /**
     * Whether the project's {@link ProjectDependencies} list the dependencies {@link #artifacts}
     * list. A sync that reports other dependencies clears it until a deployment generates the SBOM
     * again.
     */
    private boolean sbomGenerated;

    /**
     * The id of the most recent deployment job run for this project.
     */
    private String lastJobRunId;

    /**
     * Why the last deployment failed, or {@code null} when it did not.
     */
    private String failureMessage;

    /**
     * Why the sync or SBOM workload of the most recent deployment run failed, as the workload
     * reported it, or {@code null} when neither has reported a failure. A failed run's
     * {@link #failureMessage} carries the reason its own workload reported.
     */
    private WorkloadFailure workloadFailure;

    /**
     * What the deployment should be, the commit its last qualifying push asked for, beside what it is,
     * the phase it is in and the commit it serves, with what the platform keeps on every watched
     * record.
     */
    private ReconcileState<DeploymentState> state = new ReconcileState<>();

    private Date created;

    private Date updated;

}
