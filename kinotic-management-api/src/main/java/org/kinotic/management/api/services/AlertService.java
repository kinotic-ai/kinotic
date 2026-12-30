package org.kinotic.management.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.idl.api.annotations.McpTool;
import org.kinotic.management.api.model.alert.Alert;
import org.kinotic.management.api.model.alert.AlertType;
import org.kinotic.management.api.model.alert.VulnerabilityAlert;

import java.util.List;

/**
 * The alerts of the caller's organization: what needs a member's attention in its applications and
 * projects, each kept while the problem it reports lasts. A vulnerability alert stands for an
 * advisory that affects packages of a project's SBOM; advisories are read from OSV as they are
 * published and changed, and every SBOM is checked against them when it is recorded. A microservice
 * alert stands for a microservice whose deployment failed or whose VM keeps exiting.
 */
@Publish
@McpTool
public interface AlertService {

    /**
     * Lists the vulnerability alerts of one of the caller's organization's projects, the most severe
     * first. A project whose SBOM no advisory affects has none. A project whose dependencies changed
     * keeps the alerts of its earlier SBOM until its next SBOM replaces them.
     *
     * @param projectId a project belonging to the caller's organization
     * @return a future emitting the alerts, empty when the project has none
     */
    Future<List<VulnerabilityAlert>> findVulnerabilitiesMostSevereFirst(String projectId);

    /**
     * Lists the alerts of the caller's organization, its inbox.
     *
     * @param types    the types of alert to list, empty for every type
     * @param pageable the page to return, sorted as it asks, e.g. by {@code created} descending for
     *                 the newest first
     * @return a future emitting a page of the alerts
     */
    Future<Page<Alert>> findAll(List<AlertType> types, Pageable pageable);

    /**
     * Lists the alerts of one of the caller's organization's applications and of its projects.
     *
     * @param applicationId an application belonging to the caller's organization
     * @param types         the types of alert to list, empty for every type
     * @param pageable      the page to return, sorted as it asks, e.g. by {@code created} descending
     *                      for the newest first
     * @return a future emitting a page of the alerts
     */
    Future<Page<Alert>> findAllForApplication(String applicationId, List<AlertType> types, Pageable pageable);

    /**
     * Lists the alerts of one of the caller's organization's projects.
     *
     * @param projectId a project belonging to the caller's organization
     * @param types     the types of alert to list, empty for every type
     * @param pageable  the page to return, sorted as it asks, e.g. by {@code created} descending for
     *                  the newest first
     * @return a future emitting a page of the alerts
     */
    Future<Page<Alert>> findAllForProject(String projectId, List<AlertType> types, Pageable pageable);

    /**
     * Counts the caller's organization's alerts no member has acknowledged.
     *
     * @param types the types of alert to count, empty for every type
     * @return a future emitting the count
     */
    Future<Long> countUnacknowledged(List<AlertType> types);

    /**
     * Counts the alerts of one of the caller's organization's applications and of its projects no
     * member has acknowledged.
     *
     * @param applicationId an application belonging to the caller's organization
     * @param types         the types of alert to count, empty for every type
     * @return a future emitting the count
     */
    Future<Long> countUnacknowledgedForApplication(String applicationId, List<AlertType> types);

    /**
     * Counts the alerts of one of the caller's organization's projects no member has acknowledged.
     *
     * @param projectId a project belonging to the caller's organization
     * @param types     the types of alert to count, empty for every type
     * @return a future emitting the count
     */
    Future<Long> countUnacknowledgedForProject(String projectId, List<AlertType> types);

    /**
     * Marks one of the caller's organization's alerts as seen. The alert stays while the problem it
     * reports lasts.
     *
     * @param alertId an alert of the caller's organization
     * @return a future completing once the alert is acknowledged
     */
    // acknowledging an alert again changes nothing, and only the annotation can say so
    @McpTool(idempotentHint = true)
    Future<Void> acknowledge(String alertId);

}
