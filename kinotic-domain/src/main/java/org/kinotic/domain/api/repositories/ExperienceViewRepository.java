package org.kinotic.domain.api.repositories;

import co.elastic.clients.elasticsearch._types.SortOrder;
import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.model.WatchedType;
import org.kinotic.domain.api.model.experience.ExperienceView;
import org.kinotic.domain.api.model.experience.ExperienceViewState;
import org.kinotic.domain.api.model.experience.ExperienceViewStatusType;
import org.kinotic.domain.internal.api.repositories.AbstractReconcilableRepository;
import org.kinotic.domain.internal.api.repositories.ReconcileStateRepository;
import org.kinotic.domain.internal.api.repositories.WatchEventRepository;
import org.kinotic.domain.internal.api.repositories.WatchedIndex;
import org.kinotic.domain.internal.api.repositories.WatchedStateRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * Stores {@link ExperienceView}s, the views an application's users had the assistant write for them. A view is
 * created whole by its first version; every later write is a partial or scripted update, so the state kept on
 * the record is never written back from a read copy.
 */
@Component
public class ExperienceViewRepository extends AbstractReconcilableRepository<ExperienceView, ExperienceViewState> {

    private static final WatchedIndex WATCHED = new WatchedIndex(WatchedType.EXPERIENCE_VIEW, "kinotic_experience_view");

    public ExperienceViewRepository(CrudServiceTemplate crudServiceTemplate,
                                    WatchedStateRepository watchedStateRepository,
                                    WatchEventRepository watchEventRepository,
                                    ReconcileStateRepository reconcileStateRepository) {
        super(WATCHED, ExperienceView.class, crudServiceTemplate, watchedStateRepository, watchEventRepository, reconcileStateRepository);
    }

    @Override
    public String scopeOf(ExperienceView record) {
        return record.getOrganizationId();
    }

    /**
     * The views {@code ownerId} has in the application, the most recently updated first.
     */
    public Future<Page<ExperienceView>> findAllForOwner(ApplicationKey application, String ownerId, Pageable pageable) {
        Validate.notBlank(ownerId, "ownerId cannot be blank");
        return findAll(pageable, b -> b.query(composeFilter(termFilter("organizationId", application.organizationId()),
                                                            termFilter("applicationId", application.applicationId()),
                                                            termFilter("ownerId", ownerId)))
                                       .sort(s -> s.field(f -> f.field("updated").order(SortOrder.Desc))));
    }

    /**
     * Stores the source of the view's next version and asks for it to be built, creating the view when
     * {@code view} has no version yet.
     *
     * @param view   the view as it stands, or as it is to be created, carrying the name, description and source
     *               of the version to store
     * @param source what caused it, for the ledger
     * @return the view as written
     */
    public Future<ExperienceView> saveVersion(ExperienceView view, String source) {
        Validate.notBlank(view.getSource(), "the view's source cannot be blank");
        long version = ExperienceViewState.versionOf(view.getState().getDesired()) + 1;
        ExperienceViewState desired = new ExperienceViewState(ExperienceViewStatusType.BUILT, version);
        Future<ExperienceView> ret;
        if (version == 1) {
            ret = updateDesired(view.getId(), desired, view, source);
        } else {
            Map<String, Object> fields = new HashMap<>();
            fields.put("name", view.getName());
            fields.put("description", view.getDescription());
            fields.put("source", view.getSource());
            // the source is in place before the intent that asks for its build
            ret = partial(view.getId(), fields).compose(v -> updateDesired(view.getId(), desired, null, source));
        }
        return ret;
    }

    /**
     * Records whether the owner keeps the view among their saved views, leaving every other field as it is.
     */
    public Future<Void> recordPinned(String id, boolean pinned) {
        Map<String, Object> fields = new HashMap<>();
        fields.put("pinned", pinned);
        return partial(id, fields);
    }

    /**
     * Records the job run building the view, leaving every other field as it is.
     */
    public Future<Void> recordJobRun(String id, String jobRunId) {
        Validate.notBlank(jobRunId, "jobRunId cannot be blank");
        Map<String, Object> fields = new HashMap<>();
        fields.put("lastJobRunId", jobRunId);
        return partial(id, fields);
    }

    /**
     * Records where the built bundle is loaded from, leaving every other field as it is.
     */
    public Future<Void> recordUrl(String id, String url) {
        Validate.notBlank(url, "url cannot be blank");
        Map<String, Object> fields = new HashMap<>();
        fields.put("url", url);
        return partial(id, fields);
    }

    /**
     * Records why the last build failed, or clears it with null, leaving every other field as it is.
     */
    public Future<Void> recordFailure(String id, String failure) {
        Map<String, Object> fields = new HashMap<>();
        fields.put("failure", failure);
        return partial(id, fields);
    }

    private Future<Void> partial(String id, Map<String, Object> fields) {
        Validate.notBlank(id, "id cannot be blank");
        fields.put("updated", new Date());
        return crudServiceTemplate.partialUpdateSync(indexName, id, fields, false);
    }
}
