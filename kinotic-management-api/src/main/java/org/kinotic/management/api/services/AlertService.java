package org.kinotic.management.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.idl.api.annotations.AuthzCheck;
import org.kinotic.idl.api.annotations.AuthzResource;
import org.kinotic.idl.api.annotations.McpTool;
import org.kinotic.idl.api.utils.AuthzConstants;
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
 *
 * <p>The alerts of one project are checked on that project, and those of an application and its projects on
 * that application. The organization's inbox is checked on the caller's organization: reading and counting it
 * needs {@code can_read_alerts} of the organization, and acknowledging an alert, which is named by its id
 * alone, {@code can_manage_alerts}.
 */
@Publish
@McpTool
@AuthzResource(resourceType = AuthzConstants.ORGANIZATION_TYPE, resourceId = "{@organizationId}")
public interface AlertService {

    /**
     * Lists the vulnerability alerts of one of the caller's organization's projects, the most severe
     * first. A project whose SBOM no advisory affects has none. A project whose dependencies changed
     * keeps the alerts of its earlier SBOM until its next SBOM replaces them.
     *
     * @param projectId a project belonging to the caller's organization
     * @return a future emitting the alerts, empty when the project has none
     */
    @AuthzCheck(resourceType = AuthzConstants.PROJECT_TYPE, resourceId = "{projectId}")
    Future<List<VulnerabilityAlert>> findVulnerabilitiesMostSevereFirst(String projectId);

    /**
     * Lists the alerts of the caller's organization, its inbox.
     *
     * @param types    the types of alert to list, empty for every type
     * @param pageable the page to return, sorted as it asks, e.g. by {@code created} descending for
     *                 the newest first
     * @return a future emitting a page of the alerts
     */
    @AuthzCheck(permission = AuthzConstants.CAN_READ_ALERTS)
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
    @AuthzCheck(resourceType = AuthzConstants.APPLICATION_TYPE, resourceId = "{applicationId}")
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
    @AuthzCheck(resourceType = AuthzConstants.PROJECT_TYPE, resourceId = "{projectId}")
    Future<Page<Alert>> findAllForProject(String projectId, List<AlertType> types, Pageable pageable);

    /**
     * Counts the caller's organization's alerts no member has acknowledged.
     *
     * @param types the types of alert to count, empty for every type
     * @return a future emitting the count
     */
    @AuthzCheck(permission = AuthzConstants.CAN_READ_ALERTS)
    Future<Long> countUnacknowledged(List<AlertType> types);

    /**
     * Counts the alerts of one of the caller's organization's applications and of its projects no
     * member has acknowledged.
     *
     * @param applicationId an application belonging to the caller's organization
     * @param types         the types of alert to count, empty for every type
     * @return a future emitting the count
     */
    @AuthzCheck(resourceType = AuthzConstants.APPLICATION_TYPE, resourceId = "{applicationId}")
    Future<Long> countUnacknowledgedForApplication(String applicationId, List<AlertType> types);

    /**
     * Counts the alerts of one of the caller's organization's projects no member has acknowledged.
     *
     * @param projectId a project belonging to the caller's organization
     * @param types     the types of alert to count, empty for every type
     * @return a future emitting the count
     */
    @AuthzCheck(resourceType = AuthzConstants.PROJECT_TYPE, resourceId = "{projectId}")
    Future<Long> countUnacknowledgedForProject(String projectId, List<AlertType> types);

    /**
     * Marks one of the caller's organization's alerts as seen. The alert stays while the problem it
     * reports lasts.
     *
     * @param alertId an alert of the caller's organization
     * @return a future completing once the alert is acknowledged
     */
    // acknowledging an alert again changes nothing, and only the annotation can say so
    @AuthzCheck(permission = AuthzConstants.CAN_MANAGE_ALERTS)
    @McpTool(idempotentHint = true)
    Future<Void> acknowledge(String alertId);

}
