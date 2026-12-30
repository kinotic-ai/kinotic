package org.kinotic.management.api.repositories;

import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.domain.api.model.StatusCondition;
import org.kinotic.domain.api.model.WatchEventType;
import org.kinotic.domain.api.model.WatchedParent;
import org.kinotic.domain.api.model.WatchedType;
import org.kinotic.domain.api.utils.CursorPaging;
import org.kinotic.domain.internal.api.repositories.AbstractWatchedRepository;
import org.kinotic.domain.internal.api.repositories.WatchEventRepository;
import org.kinotic.domain.internal.api.repositories.WatchedChange;
import org.kinotic.domain.internal.api.repositories.WatchedIndex;
import org.kinotic.domain.internal.api.repositories.WatchedStateRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.management.api.model.workload.WorkloadProcessEnd;
import org.kinotic.management.api.model.workload.WorkloadRun;
import org.kinotic.management.api.model.workload.WorkloadStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
public class WorkloadRepository extends AbstractWatchedRepository<Workload> {

    private static final WatchedIndex WATCHED = new WatchedIndex(WatchedType.WORKLOAD, "kinotic_workload");

    // The run's fields are the node's; the state the platform keeps is touched the way every other
    // write touches it, in the same shard operation. A write that keeps the run and its status only adds
    // detail to it, an exit code or the node's account of a failure, so updated stays the time the run
    // reached the status. A later run starts with no outcome, so its first write replaces the exit code,
    // failure and process of the run before it, absent ones included
    private static final String RECORD_RUN = """
            boolean laterRun = params.restartCount != null
                    && params.restartCount > (ctx._source.restartCount == null ? 0 : ctx._source.restartCount);
            if (laterRun || ctx._source.status != params.status) {
                ctx._source.updated = params.updated;
            }
            ctx._source.status = params.status;
            if (laterRun || params.exitCode != null) {
                ctx._source.exitCode = params.exitCode;
            }
            if (laterRun || params.failure != null) {
                ctx._source.failure = params.failure;
            }
            if (laterRun || (params.process != null && params.process != ctx._source.process)) {
                ctx._source.process = params.process;
                ctx._source.processUpdated = params.updated;
            }
            if (params.restartCount != null) {
                ctx._source.restartCount = params.restartCount;
            }
            ctx._source.restartAt = params.restartAt;
            touched(ctx._source, state(ctx._source), params);
            """;

    // A workload only moves forward: a later run, or a later status of the recorded run, and the same
    // status adds detail. Anything else is a write made from a read that a later write overtook, and
    // the script declines it in the shard operation that would have applied it. A workload that has ended
    // takes no later run either, for its room is returned. One asked to stop takes nothing but its end,
    // so a restart the node made before it saw the stop never undoes it.
    private static final String UPDATE_RUN = WatchedStateRepository.STATE_FUNCTIONS + """
            int recorded = ctx._source.restartCount == null ? 0 : ctx._source.restartCount;
            int run = params.restartCount == null ? recorded : params.restartCount;
            if (params.terminal.contains(ctx._source.status)
                    || (ctx._source.status == 'STOPPING' && !params.terminal.contains(params.status))) {
                ctx.op = 'noop';
            } else if (run < recorded || (run == recorded && params.rank[params.status] < params.rank[ctx._source.status])) {
                ctx.op = 'noop';
            } else {
            """ + RECORD_RUN + """
            }
            """;

    // A workload ends once: one that has ended keeps its outcome and the script declines, so the caller
    // that returns the workload's room to its node does so exactly once. The end of a run its node has
    // started again since is declined too, for the workload runs on
    private static final String END_RUN = WatchedStateRepository.STATE_FUNCTIONS + """
            int recorded = ctx._source.restartCount == null ? 0 : ctx._source.restartCount;
            if (params.terminal.contains(ctx._source.status) || (params.restartCount != null && params.restartCount < recorded)) {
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

    private static final int OPEN_PAGE_SIZE = 500;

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
     * Counts the workloads {@link #findOpenForNode} lists.
     */
    public Future<Long> countOpenForNode(String nodeId) {
        return count(b -> b.query(openOn(nodeId)));
    }

    /**
     * The workloads on a node that have not ended: the ones assigned to it, holding room there.
     */
    public Future<List<Workload>> findOpenForNode(String nodeId) {
        // read to the end, and failed when a shard does not answer: the node stops every VM the list leaves out
        return CursorPaging.readAll(pageable -> findAll(pageable, b -> b.allowPartialSearchResults(false).query(openOn(nodeId))),
                                    OPEN_PAGE_SIZE, Sort.by("id"));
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
     * The workloads whose run failed, oldest first.
     */
    public Future<Page<Workload>> findFailed(Pageable pageable) {
        return findAll(pageable, b -> b.query(termFilter("status", WorkloadStatus.FAILED.name()))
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

    private Query openOn(String nodeId) {
        return composeFilter(termFilter("nodeId", nodeId), statusIn(WorkloadStatus::isOpen));
    }

    private static Query statusIn(Predicate<WorkloadStatus> which) {
        List<FieldValue> statuses = Stream.of(WorkloadStatus.values())
                                          .filter(which)
                                          .map(status -> FieldValue.of(status.name()))
                                          .toList();
        return Query.of(q -> q.terms(t -> t.field("status").terms(v -> v.value(statuses))));
    }

    /**
     * Records the workload's run and enters the change in the ledger, leaving every other field as it
     * is. A workload only moves forward: a run earlier than the recorded one, or a status earlier than
     * the recorded one of the same run, leaves the record as it is, as does any status but an end for
     * a workload {@link WorkloadStatus#STOPPING}. Visible to search on completion.
     *
     * @param workloadId the workload whose run is reported
     * @param run        what to record of the run
     * @param source     what caused it, for the ledger
     * @return true when the run was recorded, false when the record was already past it
     */
    public Future<Boolean> updateRunSync(String workloadId, WorkloadRun run, String source) {
        return runScript(workloadId, UPDATE_RUN, run, source);
    }

    /**
     * Records the end of the workload, its terminal status, exit code and failure, and enters the
     * change in the ledger; a workload that has already ended keeps its outcome, and one whose recorded
     * run is later than the given one runs on. Visible to search on completion.
     *
     * @param workloadId the workload that ended
     * @param run        what to record of its last run, with a terminal status
     * @param source     what caused it, for the ledger
     * @return true when this write ended the workload, false when it had ended already or runs a later run
     */
    public Future<Boolean> endRunSync(String workloadId, WorkloadRun run, String source) {
        return runScript(workloadId, END_RUN, run, source);
    }

    /**
     * Records why the workload's run failed, replacing an earlier report, leaving every other field as
     * it is.
     * @param workloadId the workload that failed
     * @param reason     why it failed
     */
    public Future<Void> recordFailureReason(String workloadId, String reason) {
        Validate.notBlank(workloadId, "workloadId cannot be blank");
        Map<String, Object> fields = new HashMap<>();
        fields.put("failureReason", reason);
        return crudServiceTemplate.partialUpdateSync(indexName, workloadId, fields, false);
    }

    // The order of a run and its terminal statuses go in as parameters, so the scripts and
    // WorkloadStatus agree on both; a script that declined wrote nothing and enters nothing in the ledger
    private Future<Boolean> runScript(String workloadId, String script, WorkloadRun run, String source) {
        Map<String, Object> params = new HashMap<>();
        params.put("status", run.status().name());
        if (run.exitCode() != null) {
            params.put("exitCode", run.exitCode());
        }
        if (run.failure() != null) {
            // a HashMap, since the message may be null
            Map<String, Object> failed = new HashMap<>();
            failed.put("type", run.failure().type().name());
            failed.put("message", run.failure().message());
            params.put("failure", failed);
        }
        if (run.process() != null) {
            // a HashMap, since the commit and the last end may be null
            Map<String, Object> process = new HashMap<>();
            process.put("commitSha", run.process().commitSha());
            process.put("up", run.process().up());
            process.put("lastEnd", run.process().lastEnd() == null ? null : fieldsOf(run.process().lastEnd()));
            process.put("crashCount", run.process().crashCount());
            params.put("process", process);
        }
        params.put("restartCount", run.restartCount());
        params.put("restartAt", run.restartAt() == null ? null : run.restartAt().toInstant().toString());
        params.put("updated", Instant.now().toString());
        params.put("rank", RANKS);
        params.put("terminal", TERMINAL_STATUSES);
        Map<String, Object> recorded = new LinkedHashMap<>();
        recorded.put("status", run.status());
        recorded.put("exitCode", run.exitCode());
        recorded.put("failure", run.failure());
        recorded.put("process", run.process());
        recorded.put("restartCount", run.restartCount());
        recorded.put("restartAt", run.restartAt());
        return watchedStateRepository.write(document(workloadId), script, params,
                                            new WatchedChange(WatchEventType.STATUS_CHANGED, source, describeRun(run), recorded))
                                     .map(written -> written != null);
    }

    private static Map<String, Object> fieldsOf(WorkloadProcessEnd end) {
        // a HashMap, since the message may be null
        Map<String, Object> ret = new HashMap<>();
        ret.put("type", end.type().name());
        ret.put("exitCode", end.exitCode());
        ret.put("message", end.message());
        return ret;
    }

    private static String describeRun(WorkloadRun run) {
        StringBuilder ret = new StringBuilder("Run ").append(run.status());
        if (run.restartCount() != null && run.restartCount() > 0) {
            ret.append(" after ").append(run.restartCount()).append(" restart(s)");
        }
        if (run.exitCode() != null) {
            ret.append(" with exit code ").append(run.exitCode());
        }
        if (run.failure() != null) {
            ret.append(": ").append(run.failure().describe());
        }
        if (run.process() != null && run.process().crashCount() > 0) {
            ret.append("; its process ended ").append(run.process().crashCount()).append(" time(s) in a row");
            if (run.process().lastEnd() != null) {
                ret.append(": ").append(run.process().lastEnd().describe());
            }
        }
        if (run.restartAt() != null) {
            ret.append("; started again at ").append(run.restartAt().toInstant());
        }
        return ret.toString();
    }

}
