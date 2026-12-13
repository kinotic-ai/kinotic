package org.kinotic.management.api.repositories;

import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.bulk.BulkOperation;
import co.elastic.clients.json.JsonData;
import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.exceptions.AlreadyExistsException;
import org.kinotic.core.api.crud.CursorPageable;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.internal.api.repositories.AbstractApplicationScopedRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.kinotic.management.api.model.vulnerability.AdvisorySeverity;
import org.kinotic.management.api.model.alert.Alert;
import org.kinotic.management.api.model.alert.AlertType;
import org.kinotic.management.api.model.alert.VulnerabilityAlert;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Stores the {@link Alert}s of every organization, one document per problem: a vulnerability alert
 * is keyed by {@code <projectId>~<advisoryId>}, every other alert by its type and subject.
 */
@Component
public class AlertRepository extends AbstractApplicationScopedRepository<Alert> {

    private static final String ID_SEPARATOR = "~";

    // The finding is the scan's and the acknowledgement the organization's, so an acknowledge landing
    // while a scan runs is kept. A finding worse than the stored one, by a higher severity or a package
    // the stored one does not list at any version, unacknowledges the alert in the same shard operation
    private static final String TAKE_FINDING = """
            def stored = ctx._source.finding;
            def listed = new HashSet();
            for (def affected : stored.packages) {
                listed.add(affected.purl.substring(0, affected.purl.lastIndexOf('@')));
            }
            boolean worse = params.rank[params.finding.severity] < params.rank[stored.severity];
            for (def affected : params.finding.packages) {
                worse = worse || !listed.contains(affected.purl.substring(0, affected.purl.lastIndexOf('@')));
            }
            if (worse) {
                ctx._source.acknowledged = false;
            }
            ctx._source.finding = params.finding;
            """;

    // The most severe ranks lowest
    private static final JsonData SEVERITY_RANKS = JsonData.of(Stream.of(AdvisorySeverity.values())
                                                                     .collect(Collectors.toMap(Enum::name, Enum::ordinal)));

    private static final Query VULNERABILITIES = Query.of(q -> q.term(t -> t.field("type").value(AlertType.VULNERABILITY.name())));

    public AlertRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_alert", Alert.class, crudServiceTemplate);
    }

    /**
     * @return the id of the vulnerability alert of the advisory against the project
     */
    public static String alertId(String projectId, String advisoryId) {
        return projectId + ID_SEPARATOR + advisoryId;
    }

    /**
     * @param subjectId the record the problem is with, or null when it is with no one record
     * @return the id of the alert of the given type about the subject
     */
    public static String alertId(AlertType type, String subjectId) {
        return subjectId == null ? type.name() : type.name() + ID_SEPARATOR + subjectId;
    }

    /**
     * Lists the organization's alerts of the given types.
     *
     * @param types    the types to list, empty for every type
     * @param pageable the page to return
     */
    public Future<Page<Alert>> findAllOfTypes(String orgId, Collection<AlertType> types, Pageable pageable) {
        Validate.notBlank(orgId, "orgId cannot be blank");
        return findAll(pageable, b -> b.routing(orgId).query(composeOrgFilter(orgId, typesFilter(types))));
    }

    /**
     * Lists the alerts of the given types of one of the organization's applications.
     *
     * @param types    the types to list, empty for every type
     * @param pageable the page to return
     */
    public Future<Page<Alert>> findAllOfTypesForApplication(String applicationId, String orgId, Collection<AlertType> types, Pageable pageable) {
        Validate.notBlank(applicationId, "applicationId cannot be blank");
        Validate.notBlank(orgId, "orgId cannot be blank");
        return findAll(pageable, b -> b.routing(orgId).query(composeOrgFilter(orgId, applicationIdFilter(applicationId), typesFilter(types))));
    }

    /**
     * Lists the alerts of the given types of one of the organization's projects.
     *
     * @param types    the types to list, empty for every type
     * @param pageable the page to return
     */
    public Future<Page<Alert>> findAllOfTypesForProject(String projectId, String orgId, Collection<AlertType> types, Pageable pageable) {
        Validate.notBlank(projectId, "projectId cannot be blank");
        Validate.notBlank(orgId, "orgId cannot be blank");
        return findAll(pageable, b -> b.routing(orgId).query(composeOrgFilter(orgId, termFilter("projectId", projectId), typesFilter(types))));
    }

    /**
     * Lists the vulnerability alerts of one of the organization's projects.
     *
     * @param pageable the page to return
     */
    public Future<Page<VulnerabilityAlert>> findAllVulnerabilitiesForProject(String projectId, String orgId, Pageable pageable) {
        Validate.notBlank(projectId, "projectId cannot be blank");
        Validate.notBlank(orgId, "orgId cannot be blank");
        return findVulnerabilities(pageable, b -> b.routing(orgId).query(composeOrgFilter(orgId, termFilter("projectId", projectId), VULNERABILITIES)));
    }

    /**
     * Lists the vulnerability alerts of the advisories in every organization.
     *
     * @param pageable the page to return
     */
    public Future<Page<VulnerabilityAlert>> findAllForAdvisories(Collection<String> advisoryIds, Pageable pageable) {
        Validate.notEmpty(advisoryIds, "advisoryIds cannot be empty");
        List<FieldValue> values = advisoryIds.stream().map(FieldValue::of).toList();
        return findVulnerabilities(pageable, b -> b.query(q -> q.terms(t -> t.field("finding.advisoryId").terms(v -> v.value(values)))));
    }

    /**
     * Lists the vulnerability alerts of every organization, each holding only its id, organization
     * and project.
     *
     * @param pageable the page to return; sorted by {@code organizationId} then {@code id}
     */
    public Future<Page<VulnerabilityAlert>> findAllVulnerabilitiesOfEveryOrganization(CursorPageable pageable) {
        return findVulnerabilities(pageable, b -> b.query(VULNERABILITIES)
                                                   // the type is what the document is deserialized by
                                                   .source(src -> src.filter(f -> f.includes("id", "type", "organizationId", "projectId"))));
    }

    private Future<Page<VulnerabilityAlert>> findVulnerabilities(Pageable pageable, Consumer<SearchRequest.Builder> builderConsumer) {
        return crudServiceTemplate.search(indexName, pageable, VulnerabilityAlert.class, builderConsumer);
    }

    /**
     * Counts the organization's alerts of the given types no member has acknowledged.
     *
     * @param types the types to count, empty for every type
     */
    public Future<Long> countUnacknowledged(String orgId, Collection<AlertType> types) {
        Validate.notBlank(orgId, "orgId cannot be blank");
        return count(b -> b.routing(orgId).query(composeOrgFilter(orgId, termFilter("acknowledged", false), typesFilter(types))));
    }

    /**
     * Counts the alerts of the given types of one of the organization's applications no member has
     * acknowledged.
     *
     * @param types the types to count, empty for every type
     */
    public Future<Long> countUnacknowledgedForApplication(String applicationId, String orgId, Collection<AlertType> types) {
        Validate.notBlank(applicationId, "applicationId cannot be blank");
        Validate.notBlank(orgId, "orgId cannot be blank");
        return count(b -> b.routing(orgId).query(composeOrgFilter(orgId,
                                                                  applicationIdFilter(applicationId),
                                                                  termFilter("acknowledged", false),
                                                                  typesFilter(types))));
    }

    /**
     * Counts the alerts of the given types of one of the organization's projects no member has
     * acknowledged.
     *
     * @param types the types to count, empty for every type
     */
    public Future<Long> countUnacknowledgedForProject(String projectId, String orgId, Collection<AlertType> types) {
        Validate.notBlank(projectId, "projectId cannot be blank");
        Validate.notBlank(orgId, "orgId cannot be blank");
        return count(b -> b.routing(orgId).query(composeOrgFilter(orgId,
                                                                  termFilter("projectId", projectId),
                                                                  termFilter("acknowledged", false),
                                                                  typesFilter(types))));
    }

    /**
     * Raises the alert. A problem that already has its alert keeps it, with when it was first found
     * and whether it was acknowledged, and takes the new reason.
     */
    public Future<Void> raise(Alert alert) {
        Validate.notNull(alert, "alert cannot be null");
        String orgId = alert.getOrganizationId();
        return findById(alert.getId(), orgId)
                .compose(stored -> {
                    Future<Void> ret;
                    if (stored == null) {
                        // two raises of one problem can both find no alert; the second to write keeps the
                        // alert the first created, which a member may have acknowledged since
                        ret = create(alert, orgId)
                                .<Void>mapEmpty()
                                .recover(error -> error instanceof AlreadyExistsException
                                        ? takeReasonOrCreate(alert)
                                        : Future.failedFuture(error));
                    } else if (Objects.equals(stored.getReason(), alert.getReason())) {
                        ret = Future.succeededFuture();
                    } else {
                        ret = takeReasonOrCreate(alert);
                    }
                    return ret;
                });
    }

    // The alert read a moment ago may have been cleared since, and the problem found now needs its alert
    private Future<Void> takeReasonOrCreate(Alert alert) {
        String orgId = alert.getOrganizationId();
        Map<String, Object> changed = new HashMap<>();
        changed.put("reason", alert.getReason());
        return crudServiceTemplate.partialUpdateSync(indexName,
                                                     composeDocumentId(alert.getId(), orgId),
                                                     changed,
                                                     false,
                                                     b -> b.routing(orgId))
                                  .recover(error -> CrudServiceTemplate.isMissingDocument(error)
                                          ? create(alert, orgId).<Void>mapEmpty()
                                                                // raised again by another caller in between
                                                                .recover(again -> again instanceof AlreadyExistsException
                                                                        ? Future.succeededFuture()
                                                                        : Future.failedFuture(again))
                                          : Future.failedFuture(error));
    }

    /**
     * Deletes the alert of a problem that is gone. Completes whether or not the problem had an alert.
     */
    public Future<Void> clear(String id, String orgId) {
        return deleteById(id, orgId);
    }

    /**
     * Marks one of the organization's alerts as acknowledged, waiting for it to be visible in search
     * results. Fails when the alert does not exist.
     */
    public Future<Void> acknowledge(String id, String orgId) {
        Validate.notBlank(orgId, "orgId cannot be blank");
        return crudServiceTemplate.partialUpdateSync(indexName,
                                                     composeDocumentId(id, orgId),
                                                     Map.of("acknowledged", true),
                                                     false,
                                                     b -> b.routing(orgId));
    }

    /**
     * Deletes every alert of one of the organization's applications, visible to search on completion.
     * Fails when one could not be deleted, such as one a scan was writing at the time; the others are
     * deleted all the same.
     */
    public Future<Void> deleteAllForApplication(String applicationId, String orgId) {
        Validate.notBlank(applicationId, "applicationId cannot be blank");
        Validate.notBlank(orgId, "orgId cannot be blank");
        return crudServiceTemplate.deleteByQuerySync(indexName, b -> b.routing(orgId)
                                                                     .query(composeOrgFilter(orgId, applicationIdFilter(applicationId))));
    }

    /**
     * Deletes every alert of one of the organization's projects, visible to search on completion.
     * Fails when one could not be deleted, such as one a scan was writing at the time; the others are
     * deleted all the same.
     */
    public Future<Void> deleteAllForProject(String projectId, String orgId) {
        Validate.notBlank(projectId, "projectId cannot be blank");
        Validate.notBlank(orgId, "orgId cannot be blank");
        return crudServiceTemplate.deleteByQuerySync(indexName, b -> b.routing(orgId)
                                                                     .query(composeOrgFilter(orgId, termFilter("projectId", projectId))));
    }

    /**
     * Stores the first vulnerability alerts and deletes the second in one request, waiting for both to be visible
     * in search results. An alert already stored takes the new finding and keeps when it was raised.
     * It keeps whether it was acknowledged too, unless the new finding is worse than the stored one,
     * by a higher severity or an affected package the stored one does not list at any version, which
     * leaves it unacknowledged. An alert already gone is not a failure.
     */
    public Future<Void> saveAndDeleteAll(List<VulnerabilityAlert> saved, List<VulnerabilityAlert> deleted) {
        List<BulkOperation> operations = new ArrayList<>(saved.size() + deleted.size());
        for (VulnerabilityAlert alert : saved) {
            operations.add(BulkOperation.of(b -> b.<VulnerabilityAlert, Map<String, Object>>update(u -> u
                    .index(indexName)
                    .id(composeDocumentId(alert.getId(), alert.getOrganizationId()))
                    .routing(alert.getOrganizationId())
                    .retryOnConflict(CrudServiceTemplate.UPDATE_CONFLICT_RETRIES)
                    .action(a -> a.script(sc -> sc.source(src -> src.scriptString(TAKE_FINDING))
                                                  .params("finding", JsonData.of(alert.getFinding()))
                                                  .params("rank", SEVERITY_RANKS))
                                  .upsert(alert)))));
        }
        operations.addAll(deleteOperations(deleted));
        return crudServiceTemplate.bulkSync(operations);
    }

    /**
     * Deletes the alerts, waiting for the deletions to be visible in search results. An alert
     * already gone is not a failure.
     */
    public Future<Void> deleteAll(List<? extends Alert> alerts) {
        return crudServiceTemplate.bulkSync(deleteOperations(alerts));
    }

    private List<BulkOperation> deleteOperations(List<? extends Alert> alerts) {
        return alerts.stream()
                     .map(alert -> BulkOperation.of(b -> b.delete(d -> d.index(indexName)
                                                                        .id(composeDocumentId(alert.getId(), alert.getOrganizationId()))
                                                                        .routing(alert.getOrganizationId()))))
                     .toList();
    }

    private Query typesFilter(Collection<AlertType> types) {
        Query ret = null;
        if (types != null && !types.isEmpty()) {
            List<FieldValue> values = types.stream().map(type -> FieldValue.of(type.name())).toList();
            ret = Query.of(q -> q.terms(t -> t.field("type").terms(v -> v.value(values))));
        }
        return ret;
    }

}
