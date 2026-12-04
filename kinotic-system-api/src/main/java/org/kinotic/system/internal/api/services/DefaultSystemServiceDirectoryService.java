package org.kinotic.system.internal.api.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.directory.ServiceDirectory;
import org.kinotic.core.api.directory.ServiceDirectoryEntry;
import org.kinotic.system.api.services.SystemServiceDirectoryService;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DefaultSystemServiceDirectoryService implements SystemServiceDirectoryService {

    private final ServiceDirectory serviceDirectory;

    @Override
    public Future<Page<ServiceDirectoryEntry>> findAll(Pageable pageable) {
        // the system scope, both ids null, spans every entry
        return serviceDirectory.findEntriesScopedTo(null, null, pageable)
                               .map(page -> page.map(DefaultSystemServiceDirectoryService::withoutCris));
    }

    // a tool's CRI is only for dispatching calls and is never served in a listing
    private static ServiceDirectoryEntry withoutCris(ServiceDirectoryEntry entry) {
        if (entry.getMcpTools() != null) {
            entry.getMcpTools().forEach(tool -> tool.setCri(null));
        }
        return entry;
    }

}
