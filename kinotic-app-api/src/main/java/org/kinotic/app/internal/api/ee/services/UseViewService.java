package org.kinotic.app.internal.api.ee.services;

import org.kinotic.domain.api.ee.services.use.UseUnavailableException;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.Validate;
import org.kinotic.domain.api.model.use.UseViewInfo;
import org.kinotic.domain.api.ee.model.use.UseViewHistory;
import org.kinotic.domain.api.ee.model.use.UseViewVersion;
import org.kinotic.domain.api.ee.repositories.UseViewHistoryRepository;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.model.ReconcileState;
import org.kinotic.domain.api.model.use.UseView;
import org.kinotic.domain.api.model.use.UseViewState;
import org.kinotic.domain.api.model.use.UseViewStatusType;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.kinotic.domain.api.repositories.UseViewRepository;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * The views the assistant wrote for the users of an application, each kept to the user who owns it: every call
 * names the user, and reads or changes that user's views in the application they are signed in to.
 */
@Component
@RequiredArgsConstructor
public class UseViewService {

    private static final String NO_VIEW = "That view does not exist";
    private static final String SAVE_RUNNING = "That view is still being saved. Try again once it is built.";
    private static final String SAVE_LOCK_PREFIX = "use.view.save:";
    private static final Duration SAVE_LOCK_TIMEOUT = Duration.ofSeconds(2);

    /** Longer than placing and booting the build workload and bundling a view takes. */
    private static final Duration BUILD_TIMEOUT = Duration.ofMinutes(3);
    private static final Duration BUILD_POLL_INTERVAL = Duration.ofSeconds(1);
    // the versions of a view its owner can go back to
    private static final int MAX_VERSIONS_KEPT = 20;

    private final UseViewRepository viewRepository;
    private final UseViewHistoryRepository historyRepository;
    private final Vertx vertx;

    /**
     * @return a page of the user's views, the most recently changed first
     */
    public Future<Page<UseViewInfo>> findViews(ApplicationParticipant participant, Pageable pageable) {
        return viewRepository.findAllForOwner(new ApplicationKey(participant.getOrganizationId(), participant.getApplicationId()),
                                              participant.getId(), pageable)
                             .map(page -> page.map(UseViewService::describe));
    }

    /**
     * @return the view, or null unless the user owns it in the application they are signed in to
     */
    public Future<UseView> findOwned(ApplicationParticipant participant, String viewId) {
        Validate.notBlank(viewId, "viewId is required");
        return viewRepository.findById(viewId).map(view -> {
            boolean owned = view != null
                    && view.getState().getDeletionRequested() == null
                    && participant.getOrganizationId().equals(view.getOrganizationId())
                    && participant.getApplicationId().equals(view.getApplicationId())
                    && participant.getId().equals(view.getOwnerId());
            return owned ? view : null;
        });
    }

    /**
     * @return the view, failing unless the user owns it in the application they are signed in to
     */
    public Future<UseView> requireOwned(ApplicationParticipant participant, String viewId) {
        return findOwned(participant, viewId).map(view -> {
            if (view == null) {
                throw new UseUnavailableException(NO_VIEW);
            }
            return view;
        });
    }

    /**
     * Stores the source as the next version of the user's view, or as the first version of a new view when
     * {@code viewId} is null, and waits for that version's build.
     *
     * @return the view once the build of the version ended, built or failed; fails when the build did not end
     * within three minutes
     */
    public Future<UseView> saveVersion(ApplicationParticipant participant, String viewId, String name,
                                              String description, String source) {
        Validate.notBlank(name, "name is required");
        Validate.notBlank(source, "source is required");
        Future<UseView> ret;
        if (viewId == null) {
            Date now = new Date();
            ret = buildVersion(participant, new UseView().setId(UUID.randomUUID().toString())
                                                         .setOrganizationId(participant.getOrganizationId())
                                                         .setApplicationId(participant.getApplicationId())
                                                         .setOwnerId(participant.getId())
                                                         .setCreated(now)
                                                         .setUpdated(now),
                               name, description, source);
        } else {
            // two saves that both read the view at one version would store their sources under the same next
            // version, so a view takes one save at a time across the cluster and the view is read under the lock
            ret = vertx.sharedData()
                       .getLockWithTimeout(SAVE_LOCK_PREFIX + viewId, SAVE_LOCK_TIMEOUT.toMillis())
                       .recover(e -> Future.failedFuture(new UseUnavailableException(SAVE_RUNNING)))
                       .compose(lock -> requireOwned(participant, viewId)
                               .compose(view -> buildVersion(participant, view, name, description, source))
                               .onComplete(saved -> lock.release()));
        }
        return ret;
    }

    // stores the source as the view's next version, waits for its build, and keeps the version for undo when it built
    private Future<UseView> buildVersion(ApplicationParticipant participant, UseView view, String name,
                                         String description, String source) {
        return viewRepository.saveVersion(view.setName(name).setDescription(description).setSource(source),
                                          "version saved by " + participant.getId())
                             .compose(saved -> awaitBuild(saved.getId(), saved.getState().getGeneration(),
                                                          System.currentTimeMillis() + BUILD_TIMEOUT.toMillis())
                                     .compose(ended -> {
                                         Future<UseView> ret;
                                         // a save made after this one's wait timed out can end a later wait, and
                                         // what it built is that save's source
                                         if (ended.getState().getObservedGeneration() == saved.getState().getGeneration()
                                                 && ended.getState().getObserved().phase() == UseViewStatusType.BUILT) {
                                             ret = recordVersion(saved, name, description, source).map(ended);
                                         } else {
                                             ret = Future.succeededFuture(ended);
                                         }
                                         return ret;
                                     }));
    }

    // the versions of the user's view that it can be restored to, which are the ones that built, the oldest first
    private Future<List<UseViewVersion>> findVersions(ApplicationParticipant participant, String viewId) {
        return requireOwned(participant, viewId)
                .compose(view -> historyRepository.findById(view.getId(), view.getOrganizationId()))
                .map(history -> history != null ? history.getVersions() : List.<UseViewVersion>of());
    }

    /**
     * Saves an earlier version of the user's view again as its next version, and waits for that version's build.
     * The version saved again is {@code version}, or the latest one before it where {@code version} did not build
     * or is no longer kept.
     *
     * @return the view once the build ended, as {@link #saveVersion} returns it; fails when the view keeps no
     * version that early
     */
    public Future<UseView> restoreVersion(ApplicationParticipant participant, String viewId, long version) {
        return findVersions(participant, viewId).compose(versions -> {
            UseViewVersion restored = versions.stream()
                                                     .filter(kept -> kept.version() <= version)
                                                     .reduce((earlier, later) -> later)
                                                     .orElseThrow(() -> new UseUnavailableException(
                                                             "The view keeps no version " + version + " or earlier"));
            return saveVersion(participant, viewId, restored.name(), restored.description(), restored.source());
        });
    }

    /**
     * Records whether the user keeps the view among their saved views.
     */
    public Future<Void> pinView(ApplicationParticipant participant, String viewId, boolean pinned) {
        return requireOwned(participant, viewId).compose(view -> viewRepository.recordPinned(view.getId(), pinned));
    }

    /**
     * Removes the user's view.
     */
    public Future<Void> deleteView(ApplicationParticipant participant, String viewId) {
        return requireOwned(participant, viewId)
                .compose(view -> historyRepository.deleteById(view.getId(), view.getOrganizationId())
                                                  .compose(v -> viewRepository.requestDeletion(view.getId(),
                                                                                               "deleted by " + participant.getId())));
    }

    /**
     * @return what the application's page needs of the view to list and load it
     */
    public static UseViewInfo describe(UseView view) {
        UseViewState observed = view.getState().getObserved();
        return new UseViewInfo(view.getId(), view.getName(), view.getDescription(), view.isPinned(), view.getUrl(),
                                      UseViewState.versionOf(view.getState().getDesired()),
                                      observed != null ? observed.phase() : UseViewStatusType.BUILDING,
                                      view.getFailure(), view.getUpdated());
    }

    // adds the version just built to the view's history, which keeps the most recent MAX_VERSIONS_KEPT
    private Future<UseView> recordVersion(UseView saved, String name, String description, String source) {
        return historyRepository.findById(saved.getId(), saved.getOrganizationId()).compose(existing -> {
            UseViewHistory history = existing != null ? existing : new UseViewHistory()
                    .setId(saved.getId())
                    .setOrganizationId(saved.getOrganizationId())
                    .setApplicationId(saved.getApplicationId());
            List<UseViewVersion> versions = new ArrayList<>(history.getVersions());
            versions.add(new UseViewVersion(UseViewState.versionOf(saved.getState().getDesired()),
                                                   name, description, source, new Date()));
            history.setVersions(versions.subList(Math.max(0, versions.size() - MAX_VERSIONS_KEPT), versions.size()));
            return historyRepository.save(history, saved.getOrganizationId());
        }).map(saved);
    }

    // The worker answers a saved version by reporting the generation of intent it built or failed to build
    private Future<UseView> awaitBuild(String viewId, long generation, long deadline) {
        return viewRepository.findById(viewId).compose(view -> {
            ReconcileState<UseViewState> state = view.getState();
            Future<UseView> ret;
            if (state.getObservedGeneration() >= generation && state.getObserved().phase() != UseViewStatusType.BUILDING) {
                ret = Future.succeededFuture(view);
            } else if (System.currentTimeMillis() > deadline) {
                ret = Future.failedFuture(new UseUnavailableException("The view was not built within "
                        + BUILD_TIMEOUT.toMinutes() + " minutes"));
            } else {
                ret = vertx.timer(BUILD_POLL_INTERVAL.toMillis()).compose(v -> awaitBuild(viewId, generation, deadline));
            }
            return ret;
        });
    }
}
