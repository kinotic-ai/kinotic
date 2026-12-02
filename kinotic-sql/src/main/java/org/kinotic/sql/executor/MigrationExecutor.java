package org.kinotic.sql.executor;

import co.elastic.clients.elasticsearch.ElasticsearchAsyncClient;
import co.elastic.clients.elasticsearch._types.Conflicts;
import co.elastic.clients.elasticsearch._types.Refresh;
import co.elastic.clients.json.JsonData;
import co.elastic.clients.elasticsearch.core.search.TotalHits;
import co.elastic.clients.elasticsearch.indices.ExistsRequest;
import org.kinotic.sql.domain.Migration;
import org.kinotic.sql.domain.MigrationContent;
import org.kinotic.sql.domain.Statement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * Executes migrations against Elasticsearch, ensuring idempotency by tracking applied versions.
 * 
 * This executor supports two types of migrations:
 * 1. System-level migrations - Applied during application startup via the SystemMigrator
 * 2. Project-specific migrations - Can be applied on-demand at runtime from external sources
 * 
 * Each project tracks its own set of applied migrations independently, allowing for
 * isolated migration per project. A project id is unique only within its organization, so
 * history is keyed by organization and project. Each record of a project's migration names the
 * project's application, so an application's history is deleted with it.
 * 
 * Created by Navíd Mitchell 🤝 Grok on 3/31/25.
 */
@Component
public class MigrationExecutor {
    private static final Logger log = LoggerFactory.getLogger(MigrationExecutor.class);
    private static final String MIGRATION_INDEX = "migration_history";
    public static final String SYSTEM_PROJECT = "structures_system";
    /** The organization the system migrations are recorded under; no organization may take this id. */
    public static final String SYSTEM_ORGANIZATION = "system";

    private final ElasticsearchAsyncClient client;
    private final List<StatementExecutor<?, ?>> executors;

    public MigrationExecutor(ElasticsearchAsyncClient client, 
                             List<StatementExecutor<?, ?>> executors) {
        this.client = client;
        this.executors = executors;
    }

    /**
     * Ensures that the migration tracking index exists in Elasticsearch, with history keyed by organization and
     * project and naming the project's application. An index from before history carried the organization or the
     * application gets the fields mapped and its system rows
     * attributed to the system organization; a project's rows name no organization, which nothing can attribute,
     * so the future fails while any remain rather than let that project's migrations read as unapplied and run
     * again: the cluster is rebuilt.
     * @return CompletableFuture<Boolean> that completes with true if index was created, false if it already existed
     */
    public CompletableFuture<Boolean> ensureMigrationIndexExists() {
        return client.indices().exists(ExistsRequest.of(r -> r.index(MIGRATION_INDEX)))
            .thenCompose(exists -> {
                if (!exists.value()) {
                    log.info("Creating migration history index...");
                    return client.indices().create(c -> c
                            .index(MIGRATION_INDEX)
                            .mappings(m -> m
                                    .properties("version", p -> p.integer(i -> i))
                                    .properties("organizationId", p -> p.keyword(k -> k))
                                    .properties("applicationId", p -> p.keyword(k -> k))
                                    .properties("projectId", p -> p.keyword(k -> k))
                                    .properties("appliedAt", p -> p.date(d -> d))
                                    .properties("name", p -> p.keyword(k -> k))
                                    .properties("durationMs", p -> p.long_(l -> l))
                            )
                    ).thenApply(response -> true);
                }
                // a term query on organizationId or applicationId only matches once the field is mapped as a keyword;
                // the mapping is the same whether it exists already or not, so the put is a no-op after the first
                return client.indices().putMapping(m -> m.index(MIGRATION_INDEX)
                                                        .properties("organizationId", p -> p.keyword(k -> k))
                                                        .properties("applicationId", p -> p.keyword(k -> k)))
                        .thenCompose(mapped -> client.updateByQuery(u -> u
                                .index(MIGRATION_INDEX)
                                .refresh(true)
                                .conflicts(Conflicts.Proceed)
                                .query(q -> q.bool(b -> b.must(m -> m.term(t -> t.field("projectId").value(SYSTEM_PROJECT)))
                                                          .mustNot(m -> m.exists(e -> e.field("organizationId")))))
                                .script(s -> s.source(src -> src.scriptString("ctx._source.organizationId = params.organizationId"))
                                              .params("organizationId", JsonData.of(SYSTEM_ORGANIZATION)))))
                        .thenApply(response -> {
                            // a partial backfill would read the rows it missed as unapplied and run their migrations again
                            if (Boolean.TRUE.equals(response.timedOut()) || !response.failures().isEmpty()) {
                                throw new IllegalStateException("The migration history backfill did not complete: "
                                                                + response.failures().size() + " failure(s), timed out: " + response.timedOut());
                            }
                            return false;
                        })
                        .thenCompose(created -> client.count(c -> c.index(MIGRATION_INDEX)
                                                                   .query(q -> q.bool(b -> b.mustNot(m -> m.exists(e -> e.field("organizationId"))))))
                                                      .thenApply(unattributed -> {
                                                          // a project's rows name no organization and are read as unapplied, so their
                                                          // migrations would run again; only a rebuild of the cluster takes them
                                                          if (unattributed.count() > 0) {
                                                              throw new IllegalStateException("The migration history holds " + unattributed.count()
                                                                      + " project row(s) naming no organization; rebuild the cluster before migrating");
                                                          }
                                                          return created;
                                                      }));
            });
    }

    /**
     * Executes system-level migrations that apply to the entire application
     */
    public CompletableFuture<Void> executeSystemMigrations(List<Migration> migrations) {
        return executeMigrationsForProject(migrations, SYSTEM_ORGANIZATION, null, SYSTEM_PROJECT);
    }

    /**
     * Executes project-specific migrations
     * These will be executed on request for a specific project
     *
     * @param migrations     the migrations of the project, applied in the order of their versions
     * @param organizationId the organization the project belongs to
     * @param applicationId  the application the project belongs to, which the record of each migration names
     * @param projectId      the project identifier
     */
    public CompletableFuture<Void> executeProjectMigrations(List<Migration> migrations, String organizationId, String applicationId, String projectId) {
        // FIXME: make sure migrations are not currently running for the same project
        // Was thinking we can use Apache Ignite distributed lock or ACID cache transactions for this
        if (organizationId == null || organizationId.isEmpty()) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Organization ID cannot be null or empty"));
        }
        if (applicationId == null || applicationId.isEmpty()) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Application ID cannot be null or empty"));
        }
        if (projectId == null || projectId.isEmpty()) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Project ID cannot be null or empty"));
        }
        return executeMigrationsForProject(migrations, organizationId, applicationId, projectId);
    }

    /**
     * Executes migrations for a specific project context
     */
    private CompletableFuture<Void> executeMigrationsForProject(List<Migration> migrations, String organizationId, String applicationId, String projectId) {
        log.info("Executing migrations for project {} of organization {}", projectId, organizationId);

        // Always make a copy so we don't sort the original reference
        List<Migration> sortedMigrations = new ArrayList<>(migrations);
        sortedMigrations.sort(Comparator.comparingInt(Migration::getVersion));

        // Track seen versions to detect duplicates
        Set<Integer> seenVersions = new HashSet<>();
        CompletableFuture<Void> chain = CompletableFuture.completedFuture(null);

        for (Migration migration : sortedMigrations) {
            Integer version = migration.getVersion();

            if (!isValidVersion(version)) {
                throw new IllegalArgumentException("Invalid migration version for " + migration.getName() + ": " + version);
            }

            if (!seenVersions.add(version)) {
                throw new IllegalStateException("Duplicate migration version found: " + version + " (" + migration.getName() + ")");
            }

            chain = chain.thenCompose(v -> isMigrationAppliedAsync(String.valueOf(version), organizationId, projectId)
                .thenCompose(applied -> {
                    if (!applied) {
                        log.info("Applying migration {} for project {}", version, projectId);

                        MigrationContent content = migration.getContent();
                        long start = System.currentTimeMillis();

                        CompletableFuture<Void> statementChain = CompletableFuture.completedFuture(null);
                        for (Statement statement : content.statements()) {
                            statementChain = statementChain.thenCompose(v2 -> executeStatement(statement));
                        }

                        return statementChain.thenCompose(v2 -> {
                            long duration = System.currentTimeMillis() - start;

                            return recordMigrationAsync(new MigrationRecord(version, organizationId, applicationId, projectId,
                                                                            System.currentTimeMillis(), migration.getName(), duration));
                        });
                    } else {
                        log.debug("Migration {} already applied for project {}", version, projectId);

                        return CompletableFuture.completedFuture(null);
                    }
                }));
        }

        return chain;
    }

    private boolean isValidVersion(Integer version) {
        return version != null && version > 0;
    }

    @SuppressWarnings("unchecked")
    private CompletableFuture<Void> executeStatement(Statement statement) {
        StatementExecutor<Statement, ?> executor = (StatementExecutor<Statement, ?>) findExecutor(statement);
        if (executor != null) {
            return executor.executeMigration(statement)
                .thenApply(r -> null)
                .handle((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to execute statement: {} - Error: {}", statement.getClass().getSimpleName(), ex.getMessage(), ex);
                        throw new RuntimeException("Statement execution failed: " + statement.getClass().getSimpleName() + " - " + ex.getMessage(), ex);
                    }
                    return null;
                });
        } else {
            CompletableFuture<Void> failed = new CompletableFuture<>();
            failed.completeExceptionally(new IllegalStateException("No executor found for statement: " + statement.getClass().getSimpleName()));
            return failed;
        }
    }

    private StatementExecutor<?, ?> findExecutor(Statement statement) {
        return executors.stream()
                        .filter(e -> e.supports(statement))
                        .findFirst()
                        .orElse(null);
    }

    public CompletableFuture<Boolean> isMigrationAppliedAsync(String version, String organizationId, String projectId) {
        return client.search(s -> s
                .index(MIGRATION_INDEX)
                .query(q -> q
                        .bool(b -> b
                                .must(m -> m.term(t -> t.field("version").value(version)))
                                .must(m -> m.term(t -> t.field("organizationId").value(organizationId)))
                                .must(m -> m.term(t -> t.field("projectId").value(projectId)))
                        )
                ),
                Object.class
        ).thenApply(response -> {
            TotalHits totalHits = response.hits().total();
            return totalHits != null && totalHits.value() > 0;
        });
    }

    /**
     * Gets the highest migration version that has been applied to a project.
     * 
     * @param organizationId the organization the project belongs to
     * @param projectId      the project identifier
     * @return CompletableFuture<Integer> that completes with the highest applied migration version, or null if no migrations have been applied
     */
    public CompletableFuture<Integer> getLastAppliedMigrationVersion(String organizationId, String projectId) {
        return client.search(s -> s
                .index(MIGRATION_INDEX)
                .query(q -> q
                        .bool(b -> b
                                .must(m -> m.term(t -> t.field("organizationId").value(organizationId)))
                                .must(m -> m.term(t -> t.field("projectId").value(projectId)))
                        )
                )
                .sort(sort -> sort
                        .field(f -> f.field("version").order(co.elastic.clients.elasticsearch._types.SortOrder.Desc))
                )
                .size(1),
                MigrationRecord.class
        ).thenApply(response -> {
            if (response.hits().hits().isEmpty()) {
                return null;
            }
            MigrationRecord record = response.hits().hits().get(0).source();
            return record != null ? record.version() : null;
        });
    }

    /**
     * Deletes the record of every migration applied to the projects of an application, so each of them is applied
     * again when a project of that id next executes its migrations. The deletion is visible to search when the
     * future completes, which fails when a record was left.
     *
     * @param organizationId the organization the application belongs to
     * @param applicationId  the application identifier
     */
    public CompletableFuture<Void> deleteApplicationMigrationHistory(String organizationId, String applicationId) {
        if (organizationId == null || organizationId.isEmpty()) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Organization ID cannot be null or empty"));
        }
        if (applicationId == null || applicationId.isEmpty()) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Application ID cannot be null or empty"));
        }
        return client.deleteByQuery(d -> d
                .index(MIGRATION_INDEX)
                .refresh(true)
                .conflicts(Conflicts.Proceed)
                .query(q -> q.bool(b -> b
                        .must(m -> m.term(t -> t.field("organizationId").value(organizationId)))
                        .must(m -> m.term(t -> t.field("applicationId").value(applicationId)))))
        ).thenApply(response -> {
            // a record left behind would keep its migration from being applied again
            long conflicts = response.versionConflicts() != null ? response.versionConflicts() : 0;
            if (Boolean.TRUE.equals(response.timedOut()) || conflicts > 0 || !response.failures().isEmpty()) {
                throw new IllegalStateException("The migration history of application " + applicationId + " was not deleted: "
                                                + response.failures().size() + " failure(s), " + conflicts
                                                + " record(s) changed by another writer, timed out: " + response.timedOut());
            }
            return null;
        });
    }

    private CompletableFuture<Void> recordMigrationAsync(MigrationRecord record) {
        return client.index(i -> i
                .index(MIGRATION_INDEX)
                .document(record)
                .refresh(Refresh.WaitFor)
        ).thenApply(response -> null);
    }

    // Enhanced record to track migrations by project with timestamp; applicationId is null for a system migration
    public record MigrationRecord(int version, String organizationId, String applicationId, String projectId, long appliedAt, String name, long durationMs) {}
}
