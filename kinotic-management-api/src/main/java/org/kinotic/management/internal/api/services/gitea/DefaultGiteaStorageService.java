package org.kinotic.management.internal.api.services.gitea;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.management.api.config.GiteaProperties;
import org.kinotic.management.api.services.GiteaStorageService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty("kinotic.managementApi.gitea.apiUrl")
public class DefaultGiteaStorageService implements GiteaStorageService {

    private final GiteaClient giteaClient;
    private final GiteaProperties giteaProperties;

    @Override
    public Future<Boolean> hasRoom(String organization) {
        long limit = giteaProperties.getOrganizationStorageLimit().toBytes();
        return giteaClient.findOrganizationSize(organization).map(size -> size < limit);
    }

}
