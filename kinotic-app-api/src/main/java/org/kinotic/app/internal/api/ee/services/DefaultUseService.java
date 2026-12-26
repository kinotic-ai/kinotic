package org.kinotic.app.internal.api.ee.services;

import org.kinotic.domain.api.ee.exceptions.UseUnavailableException;
import org.kinotic.domain.api.model.use.UseConversation;
import io.vertx.core.Future;
import org.kinotic.app.api.services.UseService;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.ee.services.use.AbstractUseService;
import org.kinotic.domain.api.ee.services.use.UseAssistant;
import org.kinotic.domain.api.ee.services.use.UseChatClientFactory;
import org.kinotic.domain.api.ee.services.use.UseConversationService;
import org.kinotic.domain.api.ee.services.use.UsePreferenceService;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.model.license.EnterpriseFeature;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.kinotic.domain.api.model.use.UseViewInfo;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.services.EntitlementService;
import org.springframework.stereotype.Component;


@Component
public class DefaultUseService extends AbstractUseService<ApplicationParticipant> implements UseService {

    private final SecurityContext securityContext;
    private final ApplicationRepository applicationRepository;
    private final EntitlementService entitlementService;
    private final UseChatClientFactory chatClientFactory;
    private final UseToolCatalog toolCatalog;
    private final UseViewService viewService;

    private final String systemPrompt = readPrompt("prompts/user-experience.md");

    public DefaultUseService(UseConversationService conversationService,
                             UsePreferenceService preferenceService,
                             SecurityContext securityContext,
                             ApplicationRepository applicationRepository,
                             EntitlementService entitlementService,
                             UseChatClientFactory chatClientFactory,
                             UseToolCatalog toolCatalog,
                             UseViewService viewService) {
        super(conversationService, preferenceService);
        this.securityContext = securityContext;
        this.applicationRepository = applicationRepository;
        this.entitlementService = entitlementService;
        this.chatClientFactory = chatClientFactory;
        this.toolCatalog = toolCatalog;
        this.viewService = viewService;
    }

    @Override
    public Future<Page<UseViewInfo>> findViews(Pageable pageable) {
        ApplicationParticipant participant = caller();
        return requireOffered(participant).compose(v -> viewService.findViews(participant, pageable));
    }

    @Override
    public Future<UseViewInfo> findView(String viewId) {
        ApplicationParticipant participant = caller();
        return requireOffered(participant).compose(v -> viewService.findOwned(participant, viewId))
                                          .map(view -> view != null ? UseViewService.describe(view) : null);
    }

    @Override
    public Future<Void> pinView(String viewId, boolean pinned) {
        ApplicationParticipant participant = caller();
        return requireOffered(participant).compose(v -> viewService.pinView(participant, viewId, pinned));
    }

    @Override
    public Future<Void> deleteView(String viewId) {
        ApplicationParticipant participant = caller();
        return requireOffered(participant).compose(v -> viewService.deleteView(participant, viewId));
    }

    @Override
    public Future<UseViewInfo> restoreViewVersion(String viewId, long version) {
        ApplicationParticipant participant = caller();
        return requireOffered(participant).compose(v -> viewService.restoreVersion(participant, viewId, version))
                                          .map(UseViewService::describe);
    }

    @Override
    protected ApplicationParticipant caller() {
        return securityContext.requireParticipant(ApplicationParticipant.class);
    }

    // fails unless the caller's application offers the User Specific Experience and the license turns it on now
    @Override
    protected Future<Void> requireOffered(ApplicationParticipant caller) {
        return applicationRepository.requireById(caller.getApplicationId(), caller.getOrganizationId())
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
                                        return null;
                                    });
    }

    // the model and the tools of the caller's application
    @Override
    protected Future<UseAssistant> assistantFor(ApplicationParticipant caller, UseConversation conversation) {
        ApplicationKey application = new ApplicationKey(caller.getOrganizationId(), caller.getApplicationId());
        return Future.all(chatClientFactory.chatClient(), toolCatalog.findTools(application))
                     .map(found -> new UseAssistant(found.resultAt(0), systemPrompt, found.resultAt(1), true,
                                                    (turn, transcript) -> Future.succeededFuture()));
    }
}
