package org.kinotic.management.api.repositories;

import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.StatusCondition;
import org.kinotic.domain.api.model.WatchEventType;
import org.kinotic.domain.api.model.WatchedParent;
import org.kinotic.domain.api.model.WatchedType;
import org.kinotic.domain.internal.api.repositories.AbstractWatchedRepository;
import org.kinotic.domain.internal.api.repositories.WatchEventRepository;
import org.kinotic.domain.internal.api.repositories.WatchedChange;
import org.kinotic.domain.internal.api.repositories.WatchedIndex;
import org.kinotic.domain.internal.api.repositories.WatchedStateRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.management.api.model.workload.WorkloadFailure;
import org.kinotic.management.api.model.workload.WorkloadFailureType;
import org.kinotic.management.api.model.workload.WorkloadStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
public class WorkloadRepository extends AbstractWatchedRepository<Workload> {

    private static final WatchedIndex WATCHED = new WatchedIndex(WatchedType.WORKLOAD, "kinotic_workload");

    // The run's fields are the node's; the state the platform keeps is touched the way every other
    // write touches it, in the same shard operation. A write that keeps the status only adds detail to
    // it, an exit code or the node's account of a failure, so updated stays the time the status was
    // reached, which a restart's backoff counts from
    private static final String RECORD_RUN = """
            if (ctx._source.status != params.status) {
                ctx._source.updated = params.updated;
            }
            ctx._source.status = params.status;
            if (params.exitCode != null) {
                ctx._source.exitCode = params.exitCode;
            }
            if (params.failure != null) {
                ctx._source.failure = params.failure;
            }
            touched(ctx._source, state(ctx._source), params);
            """;

    // A run only moves forward: a status ranked below the recorded one is a write made from a read
    // that a later write overtook, and the script declines it in the shard operation that would have
    // applied it. The same rank is a status the record holds already, or its exit code arriving.
    private static final String UPDATE_RUN = WatchedStateRepository.STATE_FUNCTIONS + """
            if (params.rank[params.status] < params.rank[ctx._source.status]) {
                ctx.op = 'noop';
            } else {
            """ + RECORD_RUN + """
            }
            """;

    // A run ends once: one that has ended keeps its outcome and the script declines, so the caller
    // that returns the run's room to its node does so exactly once
    private static final String END_RUN = WatchedStateRepository.STATE_FUNCTIONS + """
            if (params.terminal.contains(ctx._source.status)) {
                ctx.op = 'noop';
            } else {
            """ + RECORD_RUN + """
            }
            """;

    // A condition describes the run, so a run that has ended declines one: the node's worker marks the
    // runs a search found open, and a run that ended between the search and the write keeps its outcome
    private static final String SET_CONDITION_ON_OPEN_RUN = WatchedStateRepository.STATE_FUNCTIONS + """
            if (params.open.contains(ctx._source.status)) {
            """ + WatchedStateRepository.ADD_CONDITION + """
            } else {
                ctx.op = 'noop';
            }
            """;

    private static final List<String> OPEN_STATUSES = Stream.of(WorkloadStatus.values())
                                                            .filter(WorkloadStatus::isOpen)
                                                            .map(Enum::name)
                                                            .toList();

    private static final List<String> TERMINAL_STATUSES = Stream.of(WorkloadStatus.values())
                                                                .filter(WorkloadStatus::isComplete)
                                                                .map(Enum::name)
                                                                .toList();

    private static final Map<String, Integer> RANKS = Stream.of(WorkloadStatus.values())
                                                            .collect(Collectors.toMap(Enum::name, WorkloadStatus::getRank));

    public WorkloadRepository(CrudServiceTemplate crudServiceTemplate,
                              WatchedStateRepository watchedStateRepository,
                              WatchEventRepository watchEventRepository) {
        super(WATCHED, Workload.class, crudServiceTemplate, watchedStateRepository, watchEventRepository);
    }

    @Override
    public String scopeOf(Workload record) {
        return record.getOrganizationId();
    }

    /**
     * Sets the condition on the workload while its run is open and records it; a run that has ended
     * keeps its outcome and declines the condition, as does a workload already carrying one of its
     * type. Visible to search on completion.
     *
     * @param id        the workload
     * @param condition the condition to set
     * @param source    what caused it, for the ledger
     * @return true when the condition was set
     */
    @Override
    public Future<Boolean> setCondition(String id, StatusCondition condition, String source) {
        return watchedStateRepository.setCondition(document(id), condition, source, SET_CONDITION_ON_OPEN_RUN,
                                                   Map.of("open", OPEN_STATUSES));
    }

    @Override
    public Future<Workload> save(Workload workload) {
        return super.save(stamped(workload));
    }

    @Override
    public Future<Workload> saveSync(Workload workload) {
        return super.saveSync(stamped(workload));
    }

    @Override
    public Future<Workload> create(Workload workload) {
        return super.create(stamped(workload));
    }

    @Override
    public Future<Workload> createSync(Workload workload) {
        return super.createSync(stamped(workload));
    }

    // A record gets its id on its first write and its timestamps on every write, whichever caller writes it
    private static Workload stamped(Workload workload) {
        Validate.notNull(workload, "workload cannot be null");
        if (workload.getId() == null) {
            workload.setId(UUID.randomUUID().toString());
        }
        Date now = new Date();
        workload.setUpdated(now);
        if (workload.getCreated() == null) {
            workload.setCreated(now);
        }
        return workload;
    }

    public Future<Page<Workload>> findAllForNode(String nodeId, Pageable pageable) {
        return findAll(pageable, b -> b.query(termFilter("nodeId", nodeId)));
    }

    /**
     * Counts the workloads on a node whose run has not ended: the ones still holding a VM there.
     */
    public Future<Long> countRunningForNode(String nodeId) {
        return count(b -> b.query(composeFilter(termFilter("nodeId", nodeId),
                                                statusIn(status -> status.isOpen()))));
    }

    /**
     * The workloads made by the given record that failed since the given time with one of the given
     * failure types, newest first.
     *
     * @param parent the record that made the workloads
     * @param since  the earliest end to include, in epoch milliseconds
     * @param types  the failure types to include
     * @param limit  the most workloads to return
     * @return the failed workloads, the most recently ended first
     */
    public Future<List<Workload>> findFailedFor(WatchedParent parent, long since, Set<WorkloadFailureType> types, int limit) {
        Validate.notNull(parent, "parent cannot be null");
        Validate.notEmpty(types, "types cannot be empty");
        return findAll(Pageable.create(0, limit, null),
                       b -> b.query(composeFilter(failedFor(parent, since), failureTypeIn(types)))
                             .sort(so -> so.field(f -> f.field("updated").order(SortOrder.Desc))))
                .map(Page::getContent);
    }

    /**
     * Counts the workloads made by the given record that failed since the given time with a failure
     * type other than the given ones, or with none recorded.
     *
     * @param parent   the record that made the workloads
     * @param since    the earliest end to count, in epoch milliseconds
     * @param excluded the failure types not to count
     * @return the number of such workloads
     */
    public Future<Long> countFailedForExcept(WatchedParent parent, long since, Set<WorkloadFailureType> excluded) {
        Validate.notNull(parent, "parent cannot be null");
        Validate.notEmpty(excluded, "excluded cannot be empty");
        Query typed = failureTypeIn(excluded);
        return count(b -> b.query(Query.of(q -> q.bool(bq -> bq.filter(failedFor(parent, since)).mustNot(typed)))));
    }

    private Query failedFor(WatchedParent parent, long since) {
        String after = Instant.ofEpochMilli(since).toString();
        return composeFilter(termFilter("state.parent", parent.value()),
                             termFilter("status", WorkloadStatus.FAILED.name()),
                             Query.of(q -> q.range(r -> r.date(d -> d.field("updated").gte(after)))));
    }

    private static Query failureTypeIn(Set<WorkloadFailureType> types) {
        List<FieldValue> values = types.stream().map(type -> FieldValue.of(type.name())).toList();
        return Query.of(q -> q.terms(t -> t.field("failure.type").terms(v -> v.value(values))));
    }

    /**
     * The workloads whose run ended before the cutoff, oldest first: the ones the cleanup
     * deletes.
     */
    public Future<Page<Workload>> findEndedBefore(Date cutoff, Pageable pageable) {
        String before = cutoff.toInstant().toString();
        return findAll(pageable, b -> b.query(composeFilter(statusIn(WorkloadStatus::isComplete),
                                                            Query.of(q -> q.range(r -> r.date(d -> d.field("updated").lt(before))))))
                                       .sort(so -> so.field(f -> f.field("updated").order(SortOrder.Asc))));
    }

    /**
     * The workloads made by the given record whose run has ended.
     */
    public Future<Page<Workload>> findEndedFor(WatchedParent parent, Pageable pageable) {
        Validate.notNull(parent, "parent cannot be null");
        return findAll(pageable, b -> b.query(composeFilter(termFilter("state.parent", parent.value()),
                                                            statusIn(WorkloadStatus::isComplete))));
    }

    /**
     * The workloads run for the given application whose run has ended.
     */
    public Future<Page<Workload>> findEndedForApplication(String applicationId, String organizationId, Pageable pageable) {
        Validate.notBlank(applicationId, "applicationId cannot be blank");
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        return findAll(pageable, b -> b.query(composeFilter(termFilter("organizationId", organizationId),
                                                            termFilter("applicationId", applicationId),
                                                            statusIn(WorkloadStatus::isComplete))));
    }

    private static Query statusIn(Predicate<WorkloadStatus> which) {
        List<FieldValue> statuses = Stream.of(WorkloadStatus.values())
                                          .filter(which)
                                          .map(status -> FieldValue.of(status.name()))
                                          .toList();
        return Query.of(q -> q.terms(t -> t.field("status").terms(v -> v.value(statuses))));
    }

    /**
     * Records the status, exit code and failure of the workload's run and enters the change in the
     * ledger, leaving every other field as it is; a run only moves forward, so a status earlier than
     * the recorded one leaves the record as it is. Visible to search on completion.
     *
     * @param workloadId the workload whose run is reported
     * @param status     the run's status
     * @param exitCode   the run's exit code, or null to leave the recorded one as it is
     * @param failure    why the run failed, or null to leave the recorded one as it is
     * @param source     what caused it, for the ledger
     * @return true when the run was recorded, false when the record was already past the status
     */
    public Future<Boolean> updateRunSync(String workloadId, WorkloadStatus status, Integer exitCode, WorkloadFailure failure, String source) {
        return runScript(workloadId, UPDATE_RUN, status, exitCode, failure, source);
    }

    /**
     * Records the end of the workload's run, its terminal status, exit code and failure, and enters
     * the change in the ledger; a run that has already ended keeps its outcome. Visible to search on
     * completion.
     *
     * @param workloadId the workload whose run ended
     * @param status     the terminal status
     * @param exitCode   the run's exit code, or null to leave the recorded one as it is
     * @param failure    why the run failed, or null to leave the recorded one as it is
     * @param source     what caused it, for the ledger
     * @return true when this write ended the run, false when it had ended already
     */
    public Future<Boolean> endRunSync(String workloadId, WorkloadStatus status, Integer exitCode, WorkloadFailure failure, String source) {
        return runScript(workloadId, END_RUN, status, exitCode, failure, source);
    }

    // The order of a run and its terminal statuses go in as parameters, so the scripts and
    // WorkloadStatus agree on both; a script that declined wrote nothing and enters nothing in the ledger
    private Future<Boolean> runScript(String workloadId, String script, WorkloadStatus status, Integer exitCode,
                                      WorkloadFailure failure, String source) {
        Map<String, Object> params = new HashMap<>();
        params.put("status", status.name());
        if (exitCode != null) {
            params.put("exitCode", exitCode);
        }
        if (failure != null) {
            // a HashMap, since the message may be null
            Map<String, Object> failed = new HashMap<>();
            failed.put("type", failure.type().name());
            failed.put("message", failure.message());
            params.put("failure", failed);
        }
        params.put("updated", Instant.now().toString());
        params.put("rank", RANKS);
        params.put("terminal", TERMINAL_STATUSES);
        Map<String, Object> run = new LinkedHashMap<>();
        run.put("status", status);
        run.put("exitCode", exitCode);
        run.put("failure", failure);
        return watchedStateRepository.write(document(workloadId), script, params,
                                            new WatchedChange(WatchEventType.STATUS_CHANGED, source, describeRun(status, exitCode, failure), run))
                                     .map(written -> written != null);
    }

    private static String describeRun(WorkloadStatus status, Integer exitCode, WorkloadFailure failure) {
        StringBuilder ret = new StringBuilder("Run ").append(status);
        if (exitCode != null) {
            ret.append(" with exit code ").append(exitCode);
        }
        if (failure != null) {
            ret.append(": ").append(failure.type().getDescription());
            if (failure.message() != null) {
                ret.append(": ").append(failure.message());
            }
        }
        return ret.toString();
    }

}
