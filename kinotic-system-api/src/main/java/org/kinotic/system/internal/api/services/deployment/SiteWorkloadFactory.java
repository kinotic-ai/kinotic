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
import org.kinotic.management.api.model.workload.WorkloadType;
import org.kinotic.system.api.config.DeploymentProperties;
import org.kinotic.system.api.config.KinoticSystemApiProperties;
import org.kinotic.management.api.model.deployment.DeployTarget;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Builds the one-shot workloads that act on a site's files in the sites account, which the
 * server itself never touches: the publish that uploads a deploy's built UIs, the removal
 * that deletes a site, and the build that stores the bundle of a user's view. Each start of one is
 * issued nothing but the URLs it acts through, holds no Kinotic credentials and no machine identity,
 * and may reach the sites account's host alone.
 */
@Component
@RequiredArgsConstructor
public class SiteWorkloadFactory {

    /** The variable naming the version of the view a build workload builds. */
    public static final String VIEW_VERSION_VARIABLE = "KINOTIC_VIEW_VERSION";

    /** The variable naming, as a JSON object, the hostname of each UI's site a publish workload uploads to. */
    public static final String UI_SITES_VARIABLE = "KINOTIC_UI_SITES";

    private final KinoticSystemApiProperties kinoticProperties;

    /**
     * The publish workload of a deploy: the checkout read-only at {@code /workspace}; each start is
     * issued one upload URL per UI, by name, scoped to that UI's site.
     *
     * @param hostnames the hostname of each UI's site, by UI name
     */
    public Workload publish(Project project, DeployTarget target, Map<String, String> hostnames, String commitSha) {
        Workload workload = siteWorkload("project-ui-publish-" + project.getId(), "UI publish for project " + project.getId(),
                                         new WatchedParent(WatchedType.PROJECT_DEPLOYMENT, project.getOrganizationId(), project.getId()),
                                         target.nodeId(), project.applicationKey(), "src/publish-ui.ts");
        workload.setId(target.uiPublishWorkloadId());
        workload.setType(WorkloadType.UI_PUBLISH);
        workload.getEnvironment().put("KINOTIC_UI_COMMIT", commitSha);
        workload.getEnvironment().put(UI_SITES_VARIABLE, new JsonObject(new HashMap<>(hostnames)).encode());
        workload.getVolumeMounts().add(new VolumeMount().setHostPath(target.hostDir())
                                                        .setGuestPath("/workspace")
                                                        .setReadOnly(true));
        allowSitesAccount(workload);
        return workload;
    }

    /**
     * The removal workload of a site, run wherever there is room; each start is issued the URL it
     * deletes the site's files through.
     */
    public Workload removal(UiDeployment deployment) {
        // nothing of the site lives on a node, so the removal runs wherever there is room, which outlives the
        // node the site was published from
        Workload workload = siteWorkload("site-remove-" + deployment.getId(), "Removal of site " + deployment.getId(),
                                         new WatchedParent(WatchedType.UI_DEPLOYMENT, deployment.getOrganizationId(), deployment.getId()),
                                         null, new ApplicationKey(deployment.getOrganizationId(), deployment.getApplicationId()), "src/remove-ui.ts");
        workload.setType(WorkloadType.SITE_REMOVAL);
        allowSitesAccount(workload);
        return workload;
    }

    /**
     * The build workload of one version of a user's view: bundles the view's source and stores the bundle through
     * the upload URL scoped to that version's folder of the site that each start is issued.
     */
    public Workload viewBuild(UseView view, long version) {
        Workload workload = siteWorkload("use-view-build-" + view.getId(), "Build of view " + view.getId(),
                                         new WatchedParent(WatchedType.USE_VIEW, view.getOrganizationId(), view.getId()),
                                         null, view.applicationKey(), "src/build-view.ts");
        workload.setType(WorkloadType.VIEW_BUILD);
        workload.getEnvironment().put("KINOTIC_VIEW_SOURCE", view.getSource());
        workload.getEnvironment().put(VIEW_VERSION_VARIABLE, String.valueOf(version));
        allowSitesAccount(workload);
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

    // Every URL a site workload is issued names the sites account, which answers on its blob host and,
    // for a directory's removal, its dfs host; an emulator's single host serves both
    private void allowSitesAccount(Workload workload) {
        String blobHost = URI.create(kinoticProperties.getSystemApi().getUiDeployment().getSitesStorageEndpoint()).getHost();
        workload.getNetwork().setAllowedHosts(Stream.of(blobHost, blobHost.replace(".blob.", ".dfs.")).distinct().toList());
    }

}
