package org.kinotic.management.api.services.deployment;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.idl.api.annotations.AuthzCheck;
import org.kinotic.idl.api.annotations.AuthzResource;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.kinotic.management.api.model.deployment.ProjectArtifacts;
import org.kinotic.management.api.model.deployment.ProjectDependencies;
import org.kinotic.management.api.model.deployment.ProjectDeployment;
import org.kinotic.management.api.services.ProjectService;

/**
 * Records what a project's deployment workloads report on the project's {@link ProjectDeployment}:
 * the artifacts they find, why one of them failed, and the SBOM they generate as its
 * {@link ProjectDependencies}. Every call is authorized by the caller's organization alone, so any
 * participant of the project's organization can report on the project's behalf. The artifacts and
 * the SBOM of one project are recorded one after another, and either report fails when an earlier
 * one of its project is still being recorded after 30 seconds.
 */
@Publish
@AuthzResource(resourceType = ProjectService.RESOURCE_TYPE, parent = AuthzConstants.APPLICATION_TYPE)
public interface ProjectArtifactService {

    /**
     * Records the artifacts the sync workload found in the checkout of a commit, replacing what an
     * earlier sync reported.
     *
     * @param projectId the project whose checkout was synced
     * @param artifacts the artifacts found, with the full 40-character SHA of the synced commit;
     *                  every name must be a single zone label, unique among the artifacts of its kind,
     *                  and a UI's name must not contain {@code --}
     * @return a future completing once the deployment record holds the artifacts
     */
    @AuthzCheck(permission = AuthzConstants.CAN_EDIT)
    Future<Void> recordArtifacts(String projectId, ProjectArtifacts artifacts);

    /**
     * Records the SBOM the SBOM workload generated from the project's checkout, replacing the one an
     * earlier run recorded. The dependency hash must be the one the sync workload last reported.
     *
     * @param projectId      the project whose checkout the SBOM was generated from
     * @param dependencyHash the fingerprint of the dependencies the tree lists
     * @param dependencies   the dependency tree, stored under the project's id, organization,
     *                       application and the dependency hash whatever it carries; every package must be a package
     *                       URL with its version, percent-encoded, no package may be listed twice,
     *                       and every position must name one of its packages
     * @return a future completing once the tree is stored, the deployment record says the
     *         project has an SBOM of its dependencies, and the tree's check against the
     *         vulnerability advisories has ended, raising an alert for each advisory that affects
     *         it; the call succeeds whether or not that check does
     */
    @AuthzCheck(permission = AuthzConstants.CAN_EDIT)
    Future<Void> recordSbom(String projectId, String dependencyHash, ProjectDependencies dependencies);

    /**
     * Records why one of the workloads of the project's most recent deployment run failed, as its
     * {@code failureReason}, replacing an earlier report. When that workload's run ends unsuccessfully,
     * the deployment fails with the reason, which {@link ProjectDeployment#getFailureMessage()} then
     * carries. Only the project's sync machine may report, and the call fails for any other caller.
     *
     * @param projectId  the project whose deployment ran the workload
     * @param workloadId the sync or SBOM workload of the project's most recent deployment run
     * @param reason     what failed, at most 4,000 characters
     * @return a future completing once the workload's record holds the report
     */
    @AuthzCheck(permission = AuthzConstants.CAN_EDIT)
    Future<Void> recordWorkloadFailure(String projectId, String workloadId, String reason);

}
