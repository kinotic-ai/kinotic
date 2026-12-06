package org.kinotic.migration;

import co.elastic.clients.elasticsearch.ElasticsearchAsyncClient;
import co.elastic.clients.json.JsonData;
import lombok.RequiredArgsConstructor;
import org.kinotic.sql.executor.MigrationExecutor;
import org.kinotic.sql.parsers.MigrationParser;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Set;

/**
 * Prepares the cluster and starts the migration process when the application is ready.
 * Created By Navíd Mitchell 🤪on 1/31/26
 */
@Component
@RequiredArgsConstructor
public class MigrationInitializer {

    private final ElasticsearchAsyncClient elasticsearchAsyncClient;
    private final MigrationExecutor migrationExecutor;
    private final MigrationParser migrationParser;
    private final ApplicationContext applicationContext;
    private final Environment springEnvironment;

    @EventListener
    public void onApplicationReadyEvent(ApplicationReadyEvent event) throws IOException {
        disableAutomaticIndexCreation();

        SystemMigrator systemMigrator = new SystemMigrator(migrationExecutor,
                                                           migrationParser,
                                                           Set.of(springEnvironment.getActiveProfiles()));
        systemMigrator.execute();

        ((ConfigurableApplicationContext) applicationContext).close();
    }

    // Every index is created by a migration or by publishing an entity definition, so a write to an index that
    // does not exist is a write to one that was deleted. Elasticsearch would otherwise create it again, with
    // mappings guessed from the document. The setting is the cluster's, kept across restarts.
    private void disableAutomaticIndexCreation() {
        elasticsearchAsyncClient.cluster()
                                .putSettings(s -> s.persistent("action.auto_create_index", JsonData.of(false)))
                                .join();
    }
}
