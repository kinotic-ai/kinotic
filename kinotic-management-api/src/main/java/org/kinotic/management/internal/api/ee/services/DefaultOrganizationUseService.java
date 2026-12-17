package org.kinotic.management.internal.api.ee.services;

import io.vertx.core.Future;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.security.SecurityContext;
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
import org.kinotic.domain.api.model.use.UseConversation;
import org.kinotic.domain.api.model.use.UseEvent;
import org.kinotic.domain.api.model.use.UsePreference;
import org.kinotic.domain.api.services.EntitlementService;
import org.kinotic.management.api.services.OrganizationUseService;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

@Component
@RequiredArgsConstructor
public class DefaultOrganizationUseService implements OrganizationUseService {

    private static final String SYSTEM_PROMPT_RESOURCE = "prompts/organization-experience.md";

    private final SecurityContext securityContext;
    private final EntitlementService entitlementService;
    private final UseConversationService conversationService;
    private final UseChatClientFactory chatClientFactory;
    private final UseDirectoryTools directoryTools;
    private final UsePreferenceTools preferenceTools;
    private final UsePreferenceService preferenceService;

    private final String systemPrompt = loadSystemPrompt();

    @Override
    public Future<Boolean> isOffered() {
        return Future.succeededFuture(entitlementService.allows(EnterpriseFeature.USER_SPECIFIC_EXPERIENCE));
    }

    @Override
    public Future<UseConversation> createConversation() {
        return conversationService.createConversation(requireMember(), null);
    }

    @Override
    public Future<Page<UseConversation>> findConversations(Pageable pageable) {
        return conversationService.findConversations(requireMember(), pageable);
    }

    @Override
    public Future<UseConversation> findConversation(String conversationId) {
        return conversationService.requireOwned(requireMember(), conversationId);
    }

    @Override
    public Future<Void> deleteConversation(String conversationId) {
        return conversationService.deleteConversation(requireMember(), conversationId);
    }

    @Override
    public Flux<UseEvent> chat(String conversationId, String message) {
        return Flux.defer(() -> {
                       OrganizationParticipant participant = requireMember();
                       return conversationService.chat(participant, conversationId, message, () -> assistantFor(participant));
                   })
                   .onErrorResume(e -> UseConversationService.failure(conversationId, e));
    }

    @Override
    public Flux<UseEvent> followRunningTurn(String conversationId) {
        return Flux.defer(() -> conversationService.followRunningTurn(requireMember(), conversationId))
                   .onErrorResume(e -> UseConversationService.failure(conversationId, e));
    }

    @Override
    public Future<Void> decideApproval(String conversationId, String approvalId, boolean approved) {
        return conversationService.decideApproval(requireMember(), conversationId, approvalId, approved);
    }

    @Override
    public Future<List<UsePreference>> findPreferences() {
        return preferenceService.findPreferences(requireMember());
    }

    @Override
    public Future<UsePreference> savePreference(String text) {
        return preferenceService.savePreference(requireMember(), text);
    }

    @Override
    public Future<Void> deletePreference(String preferenceId) {
        return preferenceService.deletePreference(requireMember(), preferenceId);
    }

    // the calling member, failing unless the license turns the User Specific Experience on now
    private OrganizationParticipant requireMember() {
        OrganizationParticipant participant = securityContext.requireParticipant(OrganizationParticipant.class);
        if (!entitlementService.allows(EnterpriseFeature.USER_SPECIFIC_EXPERIENCE)) {
            throw new UseUnavailableException("Kin needs a Kinotic Enterprise License that turns on "
                                              + EnterpriseFeature.USER_SPECIFIC_EXPERIENCE);
        }
        return participant;
    }

    // the model, and the functions the organization's members may call as MCP tools
    private Future<UseAssistant> assistantFor(OrganizationParticipant participant) {
        return Future.all(chatClientFactory.chatClient(), directoryTools.findTools(participant.getOrganizationId(), null))
                     .map(found -> {
                         List<UseTool> tools = new ArrayList<>(found.<List<UseTool>>resultAt(1));
                         tools.addAll(preferenceTools.tools());
                         return new UseAssistant(found.resultAt(0), systemPrompt, tools);
                     });
    }

    private static String loadSystemPrompt() {
        try {
            return new ClassPathResource(SYSTEM_PROMPT_RESOURCE).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to read " + SYSTEM_PROMPT_RESOURCE, e);
        }
    }

}
