package org.kinotic.system.internal.api.services.deployment;

import io.vertx.core.json.JsonObject;
import lombok.RequiredArgsConstructor;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.model.WatchedParent;
import org.kinotic.domain.api.model.use.UseView;
import org.kinotic.domain.api.model.WatchedType;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.deployment.UiDeployment;
import org.kinotic.management.api.model.workload.VolumeMount;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.system.api.config.DeploymentProperties;
import org.kinotic.system.api.config.KinoticSystemApiProperties;
import org.kinotic.management.api.model.deployment.DeployTarget;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.List;
import java.util.stream.Stream;

/**
 * Builds the one-shot workloads that act on a site's files in the sites account, which the
 * server itself never touches: the publish that uploads a deploy's built UIs, the removal
 * that deletes a site, the build that stores the bundle of a user's view, and the removal that
 * deletes a view's bundles. Each carries nothing but the URLs issued for its run, holds no Kinotic
 * credentials and no machine identity, and may reach the sites account's host alone.
 */
@Component
@RequiredArgsConstructor
public class SiteWorkloadFactory {

    private final KinoticSystemApiProperties kinoticProperties;

    /**
     * The publish workload of a deploy: the checkout read-only at {@code /workspace}, and one
     * upload URL per UI, by name.
     */
    public Workload publish(Project project, DeployTarget target, JsonObject uploadUrls, String commitSha) {
        Workload workload = siteWorkload("project-ui-publish-" + project.getId(), "UI publish for project " + project.getId(),
                                         new WatchedParent(WatchedType.PROJECT_DEPLOYMENT, project.getOrganizationId(), project.getId()),
                                         target.nodeId(), project.applicationKey(), "src/publish-ui.ts");
        workload.setId(target.uiPublishWorkloadId());
        workload.getEnvironment().put("KINOTIC_UI_COMMIT", commitSha);
        // each URL is a credential for the run's length, so they travel as a secret
        workload.getSecrets().put("KINOTIC_UI_UPLOAD_URLS", uploadUrls.encode());
        workload.getVolumeMounts().add(new VolumeMount().setHostPath(target.hostDir())
                                                        .setGuestPath("/workspace")
                                                        .setReadOnly(true));
        // every URL names the one sites account
        allowSitesAccount(workload, uploadUrls.getString(uploadUrls.fieldNames().iterator().next()));
        return workload;
    }

    /**
     * The removal workload of a site, run on the node its project deploys to.
     */
    public Workload removal(UiDeployment deployment, String removalUrl) {
        // nothing of the site lives on a node, so the removal runs wherever there is room, which outlives the
        // node the site was published from
        Workload workload = siteWorkload("site-remove-" + deployment.getId(), "Removal of site " + deployment.getId(),
                                         new WatchedParent(WatchedType.UI_DEPLOYMENT, deployment.getOrganizationId(), deployment.getId()),
                                         null, new ApplicationKey(deployment.getOrganizationId(), deployment.getApplicationId()), "src/remove-ui.ts");
        workload.getSecrets().put("KINOTIC_UI_REMOVAL_URL", removalUrl);
        allowSitesAccount(workload, removalUrl);
        return workload;
    }

    /**
     * The build workload of one version of a user's view: bundles the view's source and stores the bundle through
     * an upload URL scoped to that version's folder of the site.
     */
    public Workload viewBuild(UseView view, String uploadUrl) {
        Workload workload = siteWorkload("use-view-build-" + view.getId(), "Build of view " + view.getId(),
                                         new WatchedParent(WatchedType.USE_VIEW, view.getOrganizationId(), view.getId()),
                                         null, view.applicationKey(), "src/build-view.ts");
        workload.getEnvironment().put("KINOTIC_VIEW_SOURCE", view.getSource());
        workload.getSecrets().put("KINOTIC_VIEW_UPLOAD_URL", uploadUrl);
        allowSitesAccount(workload, uploadUrl);
        return workload;
    }

    /**
     * The removal workload of a user's view: deletes the bundles of all of its versions from one site, through a
     * removal URL scoped to the view's folder there.
     */
    public Workload viewRemoval(UseView view, String removalUrl) {
        Workload workload = siteWorkload("use-view-remove-" + view.getId(), "Removal of view " + view.getId(),
                                         new WatchedParent(WatchedType.USE_VIEW, view.getOrganizationId(), view.getId()),
                                         null, view.applicationKey(), "src/remove-ui.ts");
        workload.getSecrets().put("KINOTIC_UI_REMOVAL_URL", removalUrl);
        allowSitesAccount(workload, removalUrl);
        return workload;
    }

    private Workload siteWorkload(String name, String description, WatchedParent parent, String nodeId,
                                  ApplicationKey applicationKey, String entrypoint) {
        DeploymentProperties deployment = kinoticProperties.getSystemApi().getDeployment();
        Workload workload = new Workload(name, deployment.getWorkloadRunnerImage());
        workload.setDescription(description);
        workload.getState().setParent(parent);
        workload.setNodeId(nodeId);
        workload.setOrganizationId(applicationKey.organizationId());
        workload.setApplicationId(applicationKey.applicationId());
        workload.setDetached(false);
        workload.setCpus(ProjectWorkloadSizes.RUNTIME_CPUS);
        workload.setMemoryMb(ProjectWorkloadSizes.RUNTIME_MEMORY_MB);
        workload.setDiskSizeMb(ProjectWorkloadSizes.RUNTIME_DISK_SIZE_MB);
        workload.setEntrypoint(List.of("bun", entrypoint));
        return workload;
    }

    // The account answers on its blob host and, for a directory's removal, its dfs host; an emulator's
    // single host serves both
    private static void allowSitesAccount(Workload workload, String url) {
        String blobHost = URI.create(url).getHost();
        workload.getNetwork().setAllowedHosts(Stream.of(blobHost, blobHost.replace(".blob.", ".dfs.")).distinct().toList());
    }

}
