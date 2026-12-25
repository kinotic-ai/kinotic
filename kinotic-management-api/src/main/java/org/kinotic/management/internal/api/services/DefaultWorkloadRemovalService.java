package org.kinotic.management.internal.api.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.WatchedParent;
import org.kinotic.management.api.model.telemetry.TelemetryTenant;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.management.api.repositories.WorkloadRepository;
import org.kinotic.management.api.services.WorkloadRemovalService;
import org.kinotic.management.api.services.telemetry.LokiClient;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultWorkloadRemovalService implements WorkloadRemovalService {

    private static final int BATCH_SIZE = 100;

    // Workload ids one Loki delete request names: the selector travels in the URL
    private static final int LOG_DELETE_BATCH = 50;

    private final WorkloadRepository workloadRepository;
    private final LokiClient lokiClient;

    @Override
    public Future<Void> deleteAll(List<String> workloadIds) {
        Validate.notEmpty(workloadIds, "Workload ids cannot be empty");

        return Future.all(workloadIds.stream().map(workloadRepository::findById).toList())
                .compose(found -> {
                    List<Workload> workloads = found.list();
                    Future<Void> ret = Future.succeededFuture();
                    for (int i = 0; i < workloads.size() && ret.succeeded(); i++) {
                        Workload workload = workloads.get(i);
                        if (workload == null) {
                            ret = Future.failedFuture(new IllegalArgumentException("Workload not found: " + workloadIds.get(i)));
                        } else if (workload.getStatus().isOpen()) {
                            ret = Future.failedFuture(new IllegalStateException("Workload " + workload.getId() + " is " + workload.getStatus()
                                    + "; stop or destroy it before deleting it"));
                        }
                    }
                    if (ret.succeeded()) {
                        ret = delete(workloads);
                    }
                    return ret;
                });
    }

    @Override
    public Future<Void> deleteEndedMadeBy(WatchedParent parent) {
        Validate.notNull(parent, "parent cannot be null");
        return deleteListed(pageable -> workloadRepository.findEndedFor(parent, pageable), Integer.MAX_VALUE);
    }

    @Override
    public Future<Void> deleteEndedForApplication(String applicationId, String organizationId) {
        Validate.notBlank(applicationId, "applicationId cannot be blank");
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        return deleteListed(pageable -> workloadRepository.findEndedForApplication(applicationId, organizationId, pageable), Integer.MAX_VALUE);
    }

    @Override
    public Future<Void> deleteEndedBefore(Date cutoff, int limit) {
        Validate.notNull(cutoff, "cutoff cannot be null");
        Validate.isTrue(limit > 0, "limit must be positive");
        return deleteListed(pageable -> workloadRepository.findEndedBefore(cutoff, pageable), limit);
    }

    @Override
    public Future<Void> deleteFailed(int limit) {
        Validate.isTrue(limit > 0, "limit must be positive");
        return deleteListed(workloadRepository::findFailed, limit);
    }

    // The listing's first page is deleted as one batch and read again once it is gone, until a page comes back
    // short or the limit is spent. A run that has ended stays ended, so what a page lists is deleted as listed.
    private Future<Void> deleteListed(Function<Pageable, Future<Page<Workload>>> ended, int limit) {
        int batchSize = Math.min(BATCH_SIZE, limit);
        return ended.apply(Pageable.create(0, batchSize, null))
                    .compose(page -> {
                        List<Workload> workloads = page.getContent();
                        Future<Void> ret;
                        if (workloads.isEmpty()) {
                            ret = Future.succeededFuture();
                        } else {
                            ret = delete(workloads)
                                    .onSuccess(v -> log.info("Deleted {} ended workloads with their logs", workloads.size()))
                                    .compose(v -> workloads.size() == batchSize && limit > batchSize
                                            ? deleteListed(ended, limit - batchSize)
                                            : Future.succeededFuture());
                        }
                        return ret;
                    });
    }

    private Future<Void> delete(List<Workload> workloads) {
        return deleteLogs(workloads)
                .compose(v -> Future.all(workloads.stream().map(workload -> workloadRepository.deleteById(workload.getId())).toList()))
                // one refresh for the batch, so a listing made right after no longer shows any of them
                .compose(v -> workloadRepository.syncIndex());
    }

    // One delete request per organization, in selectors of bounded length: Loki filters every pending
    // request against every query in the tenant until its compactor has applied it
    private Future<Void> deleteLogs(List<Workload> workloads) {
        Map<String, List<String>> idsByTenant = new LinkedHashMap<>();
        for (Workload workload : workloads) {
            idsByTenant.computeIfAbsent(TelemetryTenant.of(workload.getOrganizationId()), tenant -> new ArrayList<>()).add(workload.getId());
        }
        long now = System.currentTimeMillis();
        Future<Void> ret = Future.succeededFuture();
        for (Map.Entry<String, List<String>> tenant : idsByTenant.entrySet()) {
            List<String> ids = tenant.getValue();
            for (int from = 0; from < ids.size(); from += LOG_DELETE_BATCH) {
                List<String> batch = ids.subList(from, Math.min(ids.size(), from + LOG_DELETE_BATCH));
                ret = ret.compose(v -> lokiClient.delete(tenant.getKey(), TelemetryTenant.workloadLogSelector(batch), 0, now));
            }
        }
        return ret;
    }
}
