package org.kinotic.management.internal.api.ee.services;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.domain.api.ee.exceptions.UseUnavailableException;
import org.kinotic.domain.api.ee.services.use.UseBuildBudgetService;
import org.kinotic.domain.api.ee.model.use.UseTokenUsage;
import org.kinotic.domain.api.model.use.UseConversation;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.springframework.ai.chat.client.ChatClient;
import io.vertx.core.Future;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.ee.services.use.AbstractUseService;
import org.kinotic.domain.api.ee.services.use.UseAssistant;
import org.kinotic.domain.api.ee.services.use.UseChatClientFactory;
import org.kinotic.domain.api.ee.services.use.UseConversationService;
import org.kinotic.domain.api.ee.services.use.UseDirectoryTools;
import org.kinotic.domain.api.ee.services.use.UsePreferenceService;
import org.kinotic.domain.api.ee.services.use.UsePreferenceTools;
import org.kinotic.domain.api.ee.services.use.UseReviewService;
import org.kinotic.domain.api.ee.services.use.UseTool;
import org.kinotic.domain.api.model.license.EnterpriseFeature;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.services.EntitlementService;
import org.kinotic.management.api.services.OrganizationUseService;
import org.kinotic.management.internal.api.ee.model.SkillSet;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@Slf4j
public class DefaultOrganizationUseService extends AbstractUseService<OrganizationParticipant> implements OrganizationUseService {

    private final SecurityContext securityContext;
    private final EntitlementService entitlementService;
    private final UseChatClientFactory chatClientFactory;
    private final UseDirectoryTools directoryTools;
    private final UsePreferenceTools preferenceTools;
    private final AgentPluginSkillService agentPluginSkillService;
    private final UseBuilderTools builderTools;
    private final UseBuildBudgetService buildBudgetService;
    private final ApplicationRepository applicationRepository;
    private final UseConversationService conversationService;
    private final UseReviewService reviewService;

    // the LLM configuration of the model that builds, which a system user adds beside the one Kin answers through
    static final String BUILD_LLM_CONFIGURATION_NAME = "user-specific-experience-build";

    private final String systemPrompt = readPrompt("prompts/organization-experience.md");
    private final String buildingPrompt = readPrompt("prompts/organization-building.md");
    private final String questionsPrompt = readPrompt("prompts/organization-questions.md");

    public DefaultOrganizationUseService(UseConversationService conversationService,
                                         UsePreferenceService preferenceService,
                                         SecurityContext securityContext,
                                         EntitlementService entitlementService,
                                         UseChatClientFactory chatClientFactory,
                                         UseDirectoryTools directoryTools,
                                         UsePreferenceTools preferenceTools,
                                         AgentPluginSkillService agentPluginSkillService,
                                         UseBuilderTools builderTools,
                                         UseBuildBudgetService buildBudgetService,
                                         ApplicationRepository applicationRepository,
                                         UseReviewService reviewService) {
        super(conversationService, preferenceService);
        this.securityContext = securityContext;
        this.entitlementService = entitlementService;
        this.chatClientFactory = chatClientFactory;
        this.directoryTools = directoryTools;
        this.preferenceTools = preferenceTools;
        this.agentPluginSkillService = agentPluginSkillService;
        this.builderTools = builderTools;
        this.buildBudgetService = buildBudgetService;
        this.applicationRepository = applicationRepository;
        this.conversationService = conversationService;
        this.reviewService = reviewService;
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

    @Override
    public Future<UseConversation> createApplicationConversationIfNotExist(String applicationId) {
        Validate.notBlank(applicationId, "applicationId is required");
        OrganizationParticipant caller = caller();
        return requireOffered(caller)
                .compose(v -> applicationRepository.findById(applicationId, caller.getOrganizationId()))
                .compose(application -> {
                    Validate.isTrue(application != null, "The organization has no application %s", applicationId);
                    return conversationService.findOrCreateConversation(caller, applicationId);
                });
    }

    // the functions the organization's members may call as MCP tools, Kinotic's skills, which the prompt lists as
    // they are when the turn starts, and the tools that read a project's files. A conversation about an application
    // is the one that application is built in: its turns also commit, deploy and report what Kinotic cannot do and what the user says is wrong, are
    // answered by the model that builds when the system has one, count against the organization's build budget, and
    // are recorded for review
    @Override
    protected Future<UseAssistant> assistantFor(OrganizationParticipant caller, UseConversation conversation) {
        String organizationId = caller.getOrganizationId();
        return Future.all(chatClientFactory.chatClient(),
                          directoryTools.findTools(organizationId, null),
                          chatClientFactory.findChatClient(BUILD_LLM_CONFIGURATION_NAME))
                     .compose(found -> {
                         ChatClient answerClient = found.resultAt(0);
                         ChatClient buildClient = found.resultAt(2);
                         List<UseTool> tools = new ArrayList<>(found.<List<UseTool>>resultAt(1));
                         tools.addAll(preferenceTools.tools());
                         tools.add(agentPluginSkillService.tool());
                         tools.addAll(builderTools.readTools());
                         SkillSet skills = agentPluginSkillService.findSkills();
                         String prompt = systemPrompt + "\n" + agentPluginSkillService.catalogOf(skills) + "\n";
                         Future<UseAssistant> ret;
                         if (conversation.getApplicationId() == null) {
                             ret = Future.succeededFuture(new UseAssistant(answerClient, prompt + questionsPrompt, tools, true,
                                                                           (turn, transcript) -> Future.succeededFuture()));
                         } else {
                             tools.addAll(builderTools.writeTools());
                             tools.addAll(builderTools.reportTools());
                             String buildPrompt = prompt + "\nThis conversation is about the application " + conversation.getApplicationId()
                                                  + ", which the user is building with you. Find its projects before you read or change its code.\n"
                                                  + buildingPrompt;
                             String skillsVersion = skills.version();
                             if (buildClient == null) {
                                 ret = Future.succeededFuture(new UseAssistant(answerClient, buildPrompt, tools, false, (turn, transcript) ->
                                         reviewService.recordTurn(conversation, turn.setLlmConfiguration(UseChatClientFactory.LLM_CONFIGURATION_NAME)
                                                                           .setSkillsVersion(skillsVersion)
                                                                           .setCommits(builderTools.countCommits(transcript)), transcript)));
                             } else {
                                 ret = buildBudgetService.requireBudget(organizationId)
                                                  .map(v -> new UseAssistant(buildClient, buildPrompt, tools, false, (turn, transcript) -> {
                                                      UseTokenUsage usage = new UseTokenUsage(turn.getInputTokens(), turn.getCacheReadTokens(),
                                                                                              turn.getCacheWriteTokens(), turn.getOutputTokens());
                                                      buildBudgetService.recordSpend(organizationId, usage)
                                                                        .onFailure(e -> log.warn("Could not record what a build of organization {} cost",
                                                                                                 organizationId, e));
                                                      return reviewService.recordTurn(conversation, turn.setLlmConfiguration(BUILD_LLM_CONFIGURATION_NAME)
                                                                                               .setSkillsVersion(skillsVersion)
                                                                                               .setCommits(builderTools.countCommits(transcript))
                                                                                               .setCostMicroDollars(buildBudgetService.costOf(usage)),
                                                                               transcript);
                                                  }));
                             }
                         }
                         return ret;
                     });
    }

}
