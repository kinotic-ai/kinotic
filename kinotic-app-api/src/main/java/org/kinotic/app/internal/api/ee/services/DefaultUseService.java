package org.kinotic.app.internal.api.ee.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.app.api.services.UseService;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.ee.services.use.UseAssistant;
import org.kinotic.domain.api.ee.services.use.UseChatClientFactory;
import org.kinotic.domain.api.ee.services.use.UseConversationService;
import org.kinotic.domain.api.ee.services.use.UsePreferenceService;
import org.kinotic.domain.api.ee.services.use.UseUnavailableException;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.model.license.EnterpriseFeature;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.kinotic.domain.api.model.use.UseConversation;
import org.kinotic.domain.api.model.use.UseEvent;
import org.kinotic.domain.api.model.use.UsePreference;
import org.kinotic.domain.api.model.use.UseViewInfo;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.services.EntitlementService;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DefaultUseService implements UseService {

    private static final String SYSTEM_PROMPT_RESOURCE = "prompts/user-experience.md";

    private final SecurityContext securityContext;
    private final ApplicationRepository applicationRepository;
    private final EntitlementService entitlementService;
    private final UseConversationService conversationService;
    private final UseChatClientFactory chatClientFactory;
    private final UseToolCatalog toolCatalog;
    private final UseViewService viewService;
    private final UsePreferenceService preferenceService;

    private final String systemPrompt = loadSystemPrompt();

    @Override
    public Future<UseConversation> createConversation() {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant)
                .compose(application -> conversationService.createConversation(participant, participant.getApplicationId()));
    }

    @Override
    public Future<Page<UseConversation>> findConversations(Pageable pageable) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> conversationService.findConversations(participant, pageable));
    }

    @Override
    public Future<UseConversation> findConversation(String conversationId) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> conversationService.requireOwned(participant, conversationId));
    }

    @Override
    public Future<Void> deleteConversation(String conversationId) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> conversationService.deleteConversation(participant, conversationId));
    }

    @Override
    public Future<Page<UseViewInfo>> findViews(Pageable pageable) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> viewService.findViews(participant, pageable));
    }

    @Override
    public Future<UseViewInfo> findView(String viewId) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> viewService.findOwned(participant, viewId))
                                          .map(view -> view != null ? UseViewService.describe(view) : null);
    }

    @Override
    public Future<Void> pinView(String viewId, boolean pinned) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> viewService.pinView(participant, viewId, pinned));
    }

    @Override
    public Future<Void> deleteView(String viewId) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> viewService.deleteView(participant, viewId));
    }

    @Override
    public Future<UseViewInfo> restoreViewVersion(String viewId, long version) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> viewService.restoreVersion(participant, viewId, version))
                                          .map(UseViewService::describe);
    }

    @Override
    public Future<List<UsePreference>> findPreferences() {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> preferenceService.findPreferences(participant));
    }

    @Override
    public Future<UsePreference> savePreference(String text) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> preferenceService.savePreference(participant, text));
    }

    @Override
    public Future<Void> deletePreference(String preferenceId) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> preferenceService.deletePreference(participant, preferenceId));
    }

    @Override
    public Flux<UseEvent> chat(String conversationId, String message) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return Mono.fromCompletionStage(() -> requireOffered(participant).toCompletionStage())
                   .flatMapMany(application -> conversationService.chat(participant, conversationId, message,
                                                                        () -> assistantFor(participant)))
                   .onErrorResume(e -> UseConversationService.failure(conversationId, e));
    }

    @Override
    public Flux<UseEvent> followRunningTurn(String conversationId) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return Mono.fromCompletionStage(() -> requireOffered(participant).toCompletionStage())
                   .flatMapMany(application -> conversationService.followRunningTurn(participant, conversationId))
                   .onErrorResume(e -> UseConversationService.failure(conversationId, e));
    }

    @Override
    public Future<Void> decideApproval(String conversationId, String approvalId, boolean approved) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant)
                .compose(application -> conversationService.decideApproval(participant, conversationId, approvalId, approved));
    }

    // the model and the tools of the participant's application
    private Future<UseAssistant> assistantFor(ApplicationParticipant participant) {
        ApplicationKey application = new ApplicationKey(participant.getOrganizationId(), participant.getApplicationId());
        return Future.all(chatClientFactory.chatClient(), toolCatalog.findTools(application))
                     .map(found -> new UseAssistant(found.resultAt(0), systemPrompt, found.resultAt(1)));
    }

    // the participant's application, failing unless it offers the User Specific Experience and the license turns it on now
    private Future<Application> requireOffered(ApplicationParticipant participant) {
        return applicationRepository.requireById(participant.getApplicationId(), participant.getOrganizationId())
                                    .map(application -> {
                                        if (!application.isUseEnabled()) {
                                            throw new UseUnavailableException(
                                                    "This application does not offer the User Specific Experience");
                                        }
                                        if (!entitlementService.allows(EnterpriseFeature.USER_SPECIFIC_EXPERIENCE)) {
                                            throw new UseUnavailableException(
                                                    "The User Specific Experience needs a Kinotic Enterprise License that turns on "
                                                    + EnterpriseFeature.USER_SPECIFIC_EXPERIENCE);
                                        }
                                        return application;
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
