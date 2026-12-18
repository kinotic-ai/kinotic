package org.kinotic.system.internal.api.ee.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.ee.services.use.UseReviewService;
import org.kinotic.domain.api.model.use.UseConversationReview;
import org.kinotic.domain.api.model.use.UseReviewedConversation;
import org.kinotic.domain.api.model.use.UseTurnFlagType;
import org.kinotic.system.api.services.SystemUseReviewService;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DefaultSystemUseReviewService implements SystemUseReviewService {

    private final UseReviewService reviewService;

    @Override
    public Future<Page<UseConversationReview>> findReviews(String organizationId, UseTurnFlagType flag, Pageable pageable) {
        return reviewService.findReviews(organizationId, flag, pageable);
    }

    @Override
    public Future<UseReviewedConversation> readConversation(String organizationId, String conversationId) {
        return reviewService.readConversation(organizationId, conversationId);
    }
}
