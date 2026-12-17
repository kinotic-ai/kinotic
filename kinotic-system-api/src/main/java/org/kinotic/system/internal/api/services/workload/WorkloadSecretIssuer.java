package org.kinotic.system.internal.api.services.workload;

import io.vertx.core.Future;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.management.api.model.workload.WorkloadType;

import java.util.Map;
import java.util.Set;

/**
 * Issues the secret environment variables of one start of a workload's VM, for the workload types it
 * names. Each start is issued afresh: a credential that can be rotated is rotated, and one that expires
 * is issued for that start alone.
 */
public interface WorkloadSecretIssuer {

    /**
     * The workload types this issuer issues the secrets of; no two issuers share one.
     */
    Set<WorkloadType> issuedTypes();

    /**
     * Issues the secrets of one start of the workload.
     *
     * @param workload the workload about to be started, of one of {@link #issuedTypes()}
     * @return a future emitting the variables by name
     */
    Future<Map<String, String>> issueSecrets(Workload workload);
}
