package org.kinotic.management.api.services;

import io.vertx.core.Future;

/**
 * Accounts for the storage organizations use on the Gitea server the system hosts repositories on.
 */
public interface GiteaStorageService {

    /**
     * Says whether an organization's repositories on Gitea hold less than
     * {@code kinotic.managementApi.gitea.organizationStorageLimit} together, which is when it may push to them.
     *
     * @param organization the organization's name on Gitea, the owner of its repositories
     * @return a future emitting whether the organization has room; an organization Gitea does not know has
     */
    Future<Boolean> hasRoom(String organization);

}
