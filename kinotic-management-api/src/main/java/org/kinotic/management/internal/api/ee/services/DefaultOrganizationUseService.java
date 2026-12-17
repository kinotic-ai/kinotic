package org.kinotic.management.internal.api.ee.services;

import io.vertx.core.Future;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.ee.services.use.AbstractUseService;
import org.kinotic.domain.api.ee.services.use.UseAssistant;
import org.kinotic.domain.api.ee.services.use.UseChatClientFactory;
import org.kinotic.domain.api.ee.services.use.UseConversationService;
import org.kinotic.domain.api.ee.services.use.UseDirectoryTools;
import org.kinotic.domain.api.ee.services.use.UsePreferenceService;
import org.kinotic.domain.api.ee.services.use.UsePreferenceTools;
import org.kinotic.domain.api.ee.services.use.UseTool;
import org.kinotic.domain.api.ee.services.use.UseUnavailableException;
import org.kinotic.domain.api.model.license.EnterpriseFeature;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.services.EntitlementService;
import org.kinotic.management.api.services.OrganizationUseService;
import org.kinotic.management.internal.api.ee.services.skills.AgentPluginSkills;
import org.kinotic.management.internal.api.ee.services.skills.SkillSet;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class DefaultOrganizationUseService extends AbstractUseService<OrganizationParticipant> implements OrganizationUseService {

    private final SecurityContext securityContext;
    private final EntitlementService entitlementService;
    private final UseChatClientFactory chatClientFactory;
    private final UseDirectoryTools directoryTools;
    private final UsePreferenceTools preferenceTools;
    private final AgentPluginSkills agentPluginSkills;

    private final String systemPrompt = readPrompt("prompts/organization-experience.md");

    public DefaultOrganizationUseService(UseConversationService conversationService,
                                         UsePreferenceService preferenceService,
                                         SecurityContext securityContext,
                                         EntitlementService entitlementService,
                                         UseChatClientFactory chatClientFactory,
                                         UseDirectoryTools directoryTools,
                                         UsePreferenceTools preferenceTools,
                                         AgentPluginSkills agentPluginSkills) {
        super(conversationService, preferenceService);
        this.securityContext = securityContext;
        this.entitlementService = entitlementService;
        this.chatClientFactory = chatClientFactory;
        this.directoryTools = directoryTools;
        this.preferenceTools = preferenceTools;
        this.agentPluginSkills = agentPluginSkills;
    }

    @Override
    public Future<Boolean> isOffered() {
        return Future.succeededFuture(entitlementService.allows(EnterpriseFeature.USER_SPECIFIC_EXPERIENCE));
    }

    @Override
    protected OrganizationParticipant caller() {
        return securityContext.requireParticipant(OrganizationParticipant.class);
    }

    @Override
    protected Future<Void> requireOffered(OrganizationParticipant caller) {
        Future<Void> ret;
        if (entitlementService.allows(EnterpriseFeature.USER_SPECIFIC_EXPERIENCE)) {
            ret = Future.succeededFuture();
        } else {
            ret = Future.failedFuture(new UseUnavailableException("Kin needs a Kinotic Enterprise License that turns on "
                                                                  + EnterpriseFeature.USER_SPECIFIC_EXPERIENCE));
        }
        return ret;
    }

    // the model, the functions the organization's members may call as MCP tools, and Kinotic's skills, which the
    // prompt lists as they are when the turn starts
    @Override
    protected Future<UseAssistant> assistantFor(OrganizationParticipant caller) {
        return Future.all(chatClientFactory.chatClient(), directoryTools.findTools(caller.getOrganizationId(), null))
                     .map(found -> {
                         List<UseTool> tools = new ArrayList<>(found.<List<UseTool>>resultAt(1));
                         tools.addAll(preferenceTools.tools());
                         tools.add(agentPluginSkills.tool());
                         SkillSet skills = agentPluginSkills.skills();
                         return new UseAssistant(found.resultAt(0), systemPrompt + "\n" + skills.catalog(), tools);
                     });
    }

}
