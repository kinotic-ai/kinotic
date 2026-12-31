package org.kinotic.system.internal.api.ee.services;

import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.json.JsonArray;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.domain.api.config.KinoticDomainProperties;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.model.ReconcileState;
import org.kinotic.domain.api.model.Requeue;
import org.kinotic.domain.api.model.StatusConditionType;
import org.kinotic.domain.api.model.StatusConditions;
import org.kinotic.domain.api.model.WatchedParent;
import org.kinotic.domain.api.model.WatchedType;
import org.kinotic.domain.api.model.use.UseView;
import org.kinotic.domain.api.model.use.UseViewState;
import org.kinotic.domain.api.model.use.UseViewStatusType;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.repositories.UseViewRepository;
import org.kinotic.domain.api.services.Reconciler;
import org.kinotic.domain.api.utils.FutureUtil;
import org.kinotic.domain.api.utils.HostLabelUtil;
import org.kinotic.grind.api.model.ExecutionStatus;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.JobOwner;
import org.kinotic.grind.api.model.JobRun;
import org.kinotic.grind.api.model.JobRunHandle;
import org.kinotic.grind.api.model.Tasks;
import org.kinotic.grind.api.repositories.JobRunRepository;
import org.kinotic.grind.api.services.JobService;
import org.kinotic.management.api.model.TaskViews;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.management.api.model.workload.WorkloadLog;
import org.kinotic.management.api.model.workload.WorkloadStatus;
import org.kinotic.management.api.repositories.UiDeploymentRepository;
import org.kinotic.management.api.services.WorkloadRemovalService;
import org.kinotic.management.api.services.telemetry.LokiClient;
import org.kinotic.management.api.model.telemetry.TelemetryTenant;
import org.kinotic.system.api.config.KinoticSystemApiProperties;
import org.kinotic.system.api.services.deployment.SiteStorageService;
import org.kinotic.system.api.services.workload.WorkloadOrchestrationService;
import org.kinotic.system.internal.api.services.deployment.SiteWorkloadFactory;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.regex.Pattern;

/**
 * Builds each version of the views the users of an application had the assistant write, and removes a view its
 * owner deleted: the worker the reconcile master calls for an {@link UseView} when a version is saved or its
 * deletion is asked for. It starts the version's build as
 * a grind job and returns; the run is made by the record, so the master calls the worker again when the run
 * ends, and the worker reports the run's outcome on the record: the version built and where its bundle is loaded
 * from, the failure when it failed, and a new run when the run ended because its node left the cluster. A build
 * that failed waits for the next version.
 * <p>
 * A bundle is stored in the site of the application's primary UI, under
 * {@code _kinotic/views/<ownerId>/<viewId>/<version>/}, through a build workload holding nothing but the view's
 * source and an upload URL for that folder. A view whose deletion was asked for is finalized once no build of it
 * runs: its bundles deleted through removal workloads, then the records and logs of its workloads, then its record.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UseViewBuildOrchestrator implements Reconciler<UseView> {

    /** The name of a view's bundle within its version's folder. */
    private static final String BUNDLE_FILE = "view.js";

    /** Longer than a build takes, and short enough that a leaked URL is soon worthless. */
    private static final Duration UPLOAD_URL_TTL = Duration.ofMinutes(15);

    /** Longer than deleting a view's bundles takes, and short enough that a leaked URL is soon worthless. */
    private static final Duration REMOVAL_URL_TTL = Duration.ofMinutes(15);

    /** The most lines of a failed build's log a view's failure carries. */
    private static final int LOG_LINES = 60;

    /** An owner id that is one path segment as it stands, in a blob's name and in a URL. */
    private static final Pattern PATH_SAFE = Pattern.compile("[A-Za-z0-9._-]+");

    private final JobService jobService;
    private final JobRunRepository jobRunRepository;
    private final UseViewRepository useViewRepository;
    private final ApplicationRepository applicationRepository;
    private final UiDeploymentRepository uiDeploymentRepository;
    private final SiteStorageService siteStorageService;
    private final SiteWorkloadFactory siteWorkloadFactory;
    private final WorkloadOrchestrationService workloadOrchestrationService;
    private final WorkloadRemovalService workloadRemovalService;
    private final KinoticSystemApiProperties properties;
    private final KinoticDomainProperties domainProperties;
    private final LokiClient lokiClient;
    private final Vertx vertx;

    @Override
    public WatchedType type() {
        return WatchedType.USE_VIEW;
    }

    @Override
    public Future<Requeue> reconcile(UseView current) {
        ReconcileState<UseViewState> state = current.getState();
        UseViewState observed = state.getObserved();
        Future<Requeue> ret;
        if (state.getDeletionRequested() != null) {
            ret = finalizeRemoval(current).map(Requeue.NONE);
        } else if (state.getDesired() == null) {
            ret = Future.succeededFuture(Requeue.NONE);
        } else if (observed != null && observed.phase() == UseViewStatusType.BUILDING) {
            ret = followRun(current).map(Requeue.NONE);
        } else if (state.isIntentAnswered()) {
            // built, or failed and waiting for the next version: a build that failed is not retried
            ret = Future.succeededFuture(Requeue.NONE);
        } else {
            ret = startRun(current).map(Requeue.NONE);
        }
        return ret;
    }

    // A build that still runs could store its bundle after the removal, so the removal waits for the run, whose
    // end brings the master back. A removal that fails keeps the record, so it is retried until the bundles are gone.
    private Future<Void> finalizeRemoval(UseView current) {
        return buildRunning(current).compose(running -> {
            Future<Void> ret;
            if (running) {
                ret = Future.succeededFuture();
            } else {
                log.debug("Removing view {}", current.getId());
                ret = removeBundles(current)
                        .compose(v -> workloadRemovalService.deleteEndedMadeBy(
                                new WatchedParent(WatchedType.USE_VIEW, current.getOrganizationId(), current.getId())))
                        .compose(v -> useViewRepository.deleteByIdSync(current.getId()));
            }
            return ret;
        });
    }

    private Future<Boolean> buildRunning(UseView view) {
        UseViewState observed = view.getState().getObserved();
        Future<Boolean> ret;
        if (observed != null && observed.phase() == UseViewStatusType.BUILDING) {
            ret = jobRunRepository.findRun(view.getLastJobRunId())
                                  .map(run -> run != null && run.getStatus() == ExecutionStatus.RUNNING && !abandoned(run));
        } else {
            ret = Future.succeededFuture(false);
        }
        return ret;
    }

    // The primary UI may have changed between two versions, which leaves bundles in the site of each UI that was
    // the primary one, so the view's folder is deleted from the site of every UI of the application
    private Future<Void> removeBundles(UseView view) {
        Future<Void> ret;
        if (view.getLastJobRunId() == null
                || !PATH_SAFE.matcher(view.getOwnerId()).matches()
                || !properties.getSystemApi().getUiDeployment().storesSites()) {
            // no build of the view can have stored a bundle
            ret = Future.succeededFuture();
        } else {
            ret = uiDeploymentRepository.findAllForApplication(view.applicationKey())
                    .compose(sites -> FutureUtil.forEachSequentially(sites, site -> removeBundles(view, site.getId())));
        }
        return ret;
    }

    private Future<Void> removeBundles(UseView view, String siteId) {
        return siteStorageService.issueFolderRemovalUrl(domainProperties.getDomain().getPublishedSites().resolveHostname(siteId),
                                                        viewFolder(view), REMOVAL_URL_TTL)
                .map(removalUrl -> siteWorkloadFactory.viewRemoval(view, removalUrl))
                .compose(workloadOrchestrationService::deployWorkload)
                .compose(finished -> succeeded(finished)
                        ? Future.succeededFuture()
                        : Future.failedFuture(new IllegalStateException("Removal workload " + ended(finished))));
    }

    // A view that is BUILDING answers for its run: nothing while the run executes, its outcome once it has
    // ended. Reporting the outcome is a write to the record, which brings the master back for a version saved
    // meanwhile.
    private Future<Void> followRun(UseView current) {
        String jobRunId = current.getLastJobRunId();
        return jobRunRepository.findRun(jobRunId).compose(run -> {
            Future<Void> ret;
            if (run == null || abandoned(run)) {
                log.warn("Build run {} of view {} is gone, building again", jobRunId, current.getId());
                ret = startRun(current);
            } else if (run.getStatus() == ExecutionStatus.RUNNING) {
                ret = Future.succeededFuture();
            } else if (run.getStatus() == ExecutionStatus.COMPLETED) {
                ret = recordBuilt(current);
            } else {
                String failure = run.getStatus() == ExecutionStatus.CANCELLED ? "The build was cancelled" : run.getError();
                log.debug("Build run {} of view {} failed: {}", jobRunId, current.getId(), failure);
                ret = useViewRepository.recordFailure(current.getId(), failure)
                        .compose(v -> report(current, new UseViewState(UseViewStatusType.FAILED,
                                                                              UseViewState.versionOf(current.getState().getObserved()))));
            }
            return ret;
        });
    }

    private static boolean abandoned(JobRun run) {
        return StatusConditions.has(run.getState().getConditions(), StatusConditionType.SERVER_NODE_LEFT);
    }

    // The run built the version its BUILDING report carries, which a version saved meanwhile leaves as it is
    private Future<Void> recordBuilt(UseView current) {
        long version = current.getState().getObserved().version();
        return useViewRepository.recordUrl(current.getId(), "/" + bundleFolder(current, version) + "/" + BUNDLE_FILE)
                .compose(v -> useViewRepository.recordFailure(current.getId(), null))
                .compose(v -> report(current, new UseViewState(UseViewStatusType.BUILT, version)));
    }

    private Future<Void> report(UseView current, UseViewState observed) {
        return useViewRepository.reportObserved(current.getId(), observed, current.getState().getObservedGeneration(),
                                                       "build job " + current.getLastJobRunId());
    }

    // Starts a run building the version the record asks for, and completes once the run is recorded
    private Future<Void> startRun(UseView current) {
        long version = current.getState().getDesired().version();
        long generation = current.getState().getGeneration();
        JobDefinition definition = JobDefinition.create("Build version " + version + " of view " + current.getId())
                .name("use-view-build-" + current.getId())
                .version("1.0.0")
                .task(Tasks.fromCallable("Build and store the view",
                                         () -> build(current, version).toCompletionStage().toCompletableFuture())
                           .icon("package")
                           .resultView(TaskViews.WORKLOAD_LOG::of));
        JobRunHandle handle = jobService.run(definition,
                                             JobOwner.ofApplication(current.getOrganizationId(), current.getApplicationId(), null),
                                             new WatchedParent(WatchedType.USE_VIEW, current.getOrganizationId(), current.getId()));
        String jobRunId = handle.getJobRunId();
        log.debug("Building version {} of view {} in job run {}", version, current.getId(), jobRunId);
        // The job starts when its events are subscribed, so the BUILDING record is in place before the task
        // runs. BUILDING carries the version the run builds, which is the one its outcome reports.
        return useViewRepository.recordJobRun(current.getId(), jobRunId)
                .compose(v -> useViewRepository.reportObserved(current.getId(),
                                                                      new UseViewState(UseViewStatusType.BUILDING, version),
                                                                      generation, "build job " + jobRunId))
                .compose(v -> Future.fromCompletionStage(handle.getEvents().next().toFuture(), vertx.getOrCreateContext()))
                .mapEmpty();
    }

    /**
     * Runs the build workload of one version with an upload URL for that version's folder in the site of the
     * application's primary UI. Fails when the application has no primary UI, or the workload did not end well.
     *
     * @return the log of the build workload
     */
    private Future<WorkloadLog> build(UseView view, long version) {
        return applicationRepository.requireById(view.getApplicationId(), view.getOrganizationId())
                .compose(application -> siteStorageService.issueFolderUploadUrl(siteHostname(application),
                                                                               bundleFolder(view, version), UPLOAD_URL_TTL))
                .map(uploadUrl -> siteWorkloadFactory.viewBuild(view, uploadUrl))
                .compose(workloadOrchestrationService::deployWorkload)
                .compose(finished -> requireSucceeded(finished).map(new WorkloadLog(finished.getId())));
    }

    private String siteHostname(Application application) {
        if (application.getPrimaryUiId() == null) {
            throw new IllegalStateException("Application " + application.getId()
                    + " has no primary UI, and a view's bundle is stored in the primary UI's site");
        }
        return domainProperties.getDomain().getPublishedSites()
                               .resolveHostname(HostLabelUtil.siteId(new ApplicationKey(application.getOrganizationId(), application.getId()), application.getPrimaryUiId()));
    }

    private static String bundleFolder(UseView view, long version) {
        return viewFolder(view) + "/" + version;
    }

    // Holds a folder for each version of the view
    private static String viewFolder(UseView view) {
        if (!PATH_SAFE.matcher(view.getOwnerId()).matches()) {
            throw new IllegalStateException("The id of the owner of view " + view.getId() + " cannot name a folder");
        }
        return "_kinotic/views/" + view.getOwnerId() + "/" + view.getId();
    }

    // The build writes what is wrong with the source to its log, which is what the next version is corrected from
    private Future<Void> requireSucceeded(Workload finished) {
        Future<Void> ret;
        if (succeeded(finished)) {
            ret = Future.succeededFuture();
        } else {
            String ended = "Build workload " + ended(finished);
            ret = lokiClient.queryRange(TelemetryTenant.of(finished.getOrganizationId()),
                                        TelemetryTenant.workloadLogSelector(finished.getId()),
                                        finished.getCreated().toInstant(), Instant.now(), LOG_LINES)
                            .map(UseViewBuildOrchestrator::logLines)
                            // the log store is not what failed the build
                            .recover(error -> Future.succeededFuture(""))
                            .compose(lines -> Future.failedFuture(new IllegalStateException(lines.isEmpty() ? ended : ended + ":\n" + lines)));
        }
        return ret;
    }

    private static boolean succeeded(Workload finished) {
        return finished.getStatus() == WorkloadStatus.STOPPED && Integer.valueOf(0).equals(finished.getExitCode());
    }

    private static String ended(Workload finished) {
        return finished.getId() + " ended " + finished.getStatus() + " with exit code " + finished.getExitCode();
    }

    // Loki answers one array of [timestamp, line] per stream, so the lines are put back in the order written
    private static String logLines(Buffer queryRange) {
        List<JsonArray> entries = new ArrayList<>();
        JsonArray streams = queryRange.toJsonObject().getJsonObject("data").getJsonArray("result");
        for (int i = 0; i < streams.size(); i++) {
            JsonArray values = streams.getJsonObject(i).getJsonArray("values");
            for (int j = 0; j < values.size(); j++) {
                entries.add(values.getJsonArray(j));
            }
        }
        entries.sort(Comparator.comparing(entry -> Long.parseLong(entry.getString(0))));
        return entries.stream().map(entry -> entry.getString(1)).collect(Collectors.joining("\n"));
    }
}
