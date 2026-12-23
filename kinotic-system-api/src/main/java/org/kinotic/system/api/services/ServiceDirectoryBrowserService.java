package org.kinotic.system.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.idl.api.annotations.AuthzResource;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.directory.ServiceDirectoryEntry;

/**
 * The service directory as system users browse it: every service registered in it, the system's own and those
 * of every organization's applications, each with its definition, its MCP tools and whether it is online.
 * <p>
 * Published in the system zone, which only SYSTEM participants and the system's own cluster members may address.
 */
@Publish
@AuthzResource(resourceType = AuthzConstants.SYSTEM_TYPE, resourceId = AuthzConstants.SYSTEM_OBJECT_ID, permission = AuthzConstants.CAN_READ_CLUSTER)
public interface ServiceDirectoryBrowserService {

    /**
     * Returns every entry in the service directory, a page at a time, whatever scope the service belongs to. Each
     * entry's MCP tools are listed without their CRI.
     *
     * @param pageable the page settings to use
     * @return a page of {@link ServiceDirectoryEntry}s
     */
    Future<Page<ServiceDirectoryEntry>> findAll(Pageable pageable);

}
