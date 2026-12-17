package org.kinotic.management.internal.api.ee.services;

import io.vertx.core.Vertx;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.domain.api.ee.services.use.UseBuildBudget;
import org.kinotic.domain.api.ee.services.use.UseFunctionTool;
import org.kinotic.domain.api.ee.services.use.UseTokenUsage;
import org.kinotic.domain.api.ee.services.use.UseToolAdvisor;
import org.kinotic.domain.api.model.use.UseConversation;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import reactor.core.publisher.Mono;
import java.time.Duration;
import java.util.stream.Collectors;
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
@Slf4j
public class DefaultOrganizationUseService extends AbstractUseService<OrganizationParticipant> implements OrganizationUseService {

    private final SecurityContext securityContext;
    private final EntitlementService entitlementService;
    private final UseChatClientFactory chatClientFactory;
    private final UseDirectoryTools directoryTools;
    private final UsePreferenceTools preferenceTools;
    private final AgentPluginSkills agentPluginSkills;
    private final UseBuilderTools builderTools;
    private final UseBuildBudget buildBudget;
    private final ApplicationRepository applicationRepository;
    private final UseConversationService conversationService;
    private final Vertx vertx;

    // the LLM configuration of the model that builds, which a system user adds beside the one Kin answers through
    static final String BUILD_LLM_CONFIGURATION_NAME = "user-specific-experience-build";
    // a build commits and waits on a deployment several times
    private static final Duration BUILD_TIMEOUT = Duration.ofMinutes(60);

    private final String systemPrompt = readPrompt("prompts/organization-experience.md");
    private final String buildingPrompt = readPrompt("prompts/organization-building.md");
    private final String handoffPrompt = readPrompt("prompts/organization-build-handoff.md");

    public DefaultOrganizationUseService(UseConversationService conversationService,
                                         UsePreferenceService preferenceService,
                                         SecurityContext securityContext,
                                         EntitlementService entitlementService,
                                         UseChatClientFactory chatClientFactory,
                                         UseDirectoryTools directoryTools,
                                         UsePreferenceTools preferenceTools,
                                         AgentPluginSkills agentPluginSkills,
                                         UseBuilderTools builderTools,
                                         UseBuildBudget buildBudget,
                                         ApplicationRepository applicationRepository,
                                         Vertx vertx) {
        super(conversationService, preferenceService);
        this.securityContext = securityContext;
        this.entitlementService = entitlementService;
        this.chatClientFactory = chatClientFactory;
        this.directoryTools = directoryTools;
        this.preferenceTools = preferenceTools;
        this.agentPluginSkills = agentPluginSkills;
        this.builderTools = builderTools;
        this.buildBudget = buildBudget;
        this.applicationRepository = applicationRepository;
        this.conversationService = conversationService;
        this.vertx = vertx;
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
    // they are when the turn starts, and the tools that build. With a model to build with, the model that answers
    // reads and hands every change to it; without one, the model that answers builds
    @Override
    protected Future<UseAssistant> assistantFor(OrganizationParticipant caller, UseConversation conversation) {
        return Future.all(chatClientFactory.chatClient(),
                          directoryTools.findTools(caller.getOrganizationId(), null),
                          chatClientFactory.findChatClient(BUILD_LLM_CONFIGURATION_NAME))
                     .map(found -> {
                         ChatClient buildClient = found.resultAt(2);
                         List<UseTool> tools = new ArrayList<>(found.<List<UseTool>>resultAt(1));
                         tools.addAll(preferenceTools.tools());
                         tools.add(agentPluginSkills.tool());
                         tools.addAll(builderTools.readTools());
                         String prompt = systemPrompt + "\n" + agentPluginSkills.skills().catalog() + "\n";
                         if (conversation.getApplicationId() != null) {
                             prompt += "\nThis conversation is about the application " + conversation.getApplicationId()
                                       + ", which the user is building with you. Find its projects before you read or change its code.\n";
                         }
                         UseAssistant ret;
                         if (buildClient == null) {
                             tools.addAll(builderTools.writeTools());
                             ret = new UseAssistant(found.resultAt(0), prompt + buildingPrompt, tools);
                         } else {
                             List<UseTool> buildTools = new ArrayList<>(tools);
                             buildTools.addAll(builderTools.writeTools());
                             tools.add(buildTool(new UseAssistant(buildClient, prompt + buildingPrompt, buildTools)));
                             ret = new UseAssistant(found.resultAt(0), prompt + handoffPrompt, tools);
                         }
                         return ret;
                     });
    }

    // hands a change to the assistant that builds, whose tool calls show in the turn as the turn's own, and counts
    // what the build used against the organization's build budget whether or not the build succeeded
    private UseTool buildTool(UseAssistant builder) {
        return new UseFunctionTool(
                "build", "Building",
                "Creates, changes or fixes the code of one of the organization's applications, deploys it, and answers "
                        + "with what it did. It knows nothing of this conversation, so its instructions say everything it needs.",
                "{\"type\": \"object\", \"properties\": {\"instructions\": {\"type\": \"string\", \"description\": "
                        + "\"What to build, change or fix, with the ids of the project and its application, what the user "
                        + "asked for and what is already known\"}}, \"required\": [\"instructions\"]}",
                BUILD_TIMEOUT,
                (input, turn) -> {
                    String instructions = Validate.notBlank((String) input.get("instructions"), "instructions are required");
                    String organizationId = turn.requireParticipant(OrganizationParticipant.class).getOrganizationId();
                    return buildBudget.requireBudget(organizationId).compose(v -> {
                        UseTokenUsage before = turn.usage();
                        Mono<String> built = builder.chatClient()
                                                    .prompt()
                                                    .messages(new SystemMessage(builder.systemPrompt()), new UserMessage(instructions))
                                                    .tools(builder.tools().toArray())
                                                    .advisors(new UseToolAdvisor(turn, builder.tools()))
                                                    .stream()
                                                    .content()
                                                    .collect(Collectors.joining());
                        return Future.fromCompletionStage(built.toFuture(), vertx.getOrCreateContext())
                                     .eventually(() -> buildBudget.recordSpend(organizationId, turn.usage().since(before))
                                                                  .onFailure(e -> log.warn("Could not record what a build of organization {} cost",
                                                                                           organizationId, e)));
                    });
                });
    }

}
