package org.kinotic.app.internal.api.ee.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.domain.api.ee.services.use.UseDirectoryTools;
import org.kinotic.domain.api.ee.services.use.UsePreferenceTools;
import org.kinotic.domain.api.ee.services.use.UseTool;
import org.kinotic.domain.api.model.ApplicationKey;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * The tools the assistant may call in each application: the {@link UseEntityTools}, {@link UseServiceTools},
 * {@link UseViewTools} and {@link UsePreferenceTools} every application has, and one for every function the
 * service directory lists as an MCP tool callable by the application's users.
 */
@Component
@RequiredArgsConstructor
public class UseToolCatalog {

    private final UseDirectoryTools directoryTools;
    private final UseEntityTools entityTools;
    private final UseServiceTools serviceTools;
    private final UseViewTools viewTools;
    private final UsePreferenceTools preferenceTools;

    /**
     * @return the application's tools, which hold no user: each call takes its user from its chat turn
     */
    public Future<List<UseTool>> findTools(ApplicationKey application) {
        return directoryTools.findTools(application.organizationId(), application.applicationId()).map(listed -> {
            List<UseTool> ret = new ArrayList<>(entityTools.tools());
            ret.addAll(serviceTools.tools());
            ret.addAll(viewTools.tools());
            ret.addAll(preferenceTools.tools());
            ret.addAll(listed);
            return ret;
        });
    }

    /**
     * Forgets the application's listed tools, so its next chat turn builds them from the directory as it is then.
     */
    public void invalidate(ApplicationKey application) {
        directoryTools.invalidate(application.organizationId(), application.applicationId());
    }
}
