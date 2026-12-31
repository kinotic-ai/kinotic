package org.kinotic.system.internal.api.ee.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.ee.model.use.UseProblemSummary;
import org.kinotic.domain.api.ee.services.use.UseReviewService;
import org.kinotic.domain.api.model.use.UseConversationReview;
import org.kinotic.domain.api.model.use.UseReviewedConversation;
import org.kinotic.domain.api.model.use.UseTranscriptEntry;
import org.kinotic.domain.api.model.use.UseTurnFlagType;
import org.kinotic.system.api.services.SystemUseReviewService;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DefaultSystemUseReviewService implements SystemUseReviewService {

    private final UseReviewService reviewService;

    @Override
    public Future<Page<UseConversationReview>> findReviews(String organizationId, List<UseTurnFlagType> flags, Pageable pageable) {
        return reviewService.findReviews(organizationId, flags, pageable);
    }

    @Override
    public Future<Page<UseConversationReview>> findAbandonedReviews(String organizationId, Pageable pageable) {
        return reviewService.findAbandonedReviews(organizationId, pageable);
    }

    @Override
    public Future<UseReviewedConversation> readConversation(String organizationId, String conversationId) {
        return reviewService.readConversation(organizationId, conversationId);
    }

    @Override
    public Future<List<UseTranscriptEntry>> findTurnTranscript(String organizationId, String conversationId, int turn) {
        return reviewService.findTurnTranscript(organizationId, conversationId, turn);
    }

    @Override
    public Future<List<UseProblemSummary>> findProblems(Date since) {
        return reviewService.findProblems(since);
    }
}
