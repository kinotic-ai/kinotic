package org.kinotic.domain.api.ee.services.use;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.ee.repositories.UseConversationRepository;
import org.kinotic.domain.api.ee.repositories.UseConversationReviewRepository;
import org.kinotic.domain.api.ee.repositories.UseReviewReadRepository;
import org.kinotic.domain.api.model.use.UseConversation;
import org.kinotic.domain.api.model.use.UseConversationReview;
import org.kinotic.domain.api.model.use.UseReviewRead;
import org.kinotic.domain.api.model.use.UseReviewedConversation;
import org.kinotic.domain.api.model.use.UseTurnFlagType;
import org.kinotic.domain.api.model.use.UseTurnRecord;
import org.kinotic.domain.api.ee.model.use.UseTurnSummary;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The record kept of the conversations in which applications are built with Kin, for the system's reviewers: what
 * each turn did, and who opened a conversation to read it. Only a conversation with a recorded turn can be opened
 * here. Does not check who the reader is: the caller answers for the reader being a system user.
 */
@Component
@RequiredArgsConstructor
public class UseReviewService {

    private static final int LATEST_READS = 20;
    private static final int SUMMARY_PAGE_SIZE = 50;

    private final UseConversationReviewRepository reviewRepository;
    private final UseReviewReadRepository readRepository;
    private final UseConversationRepository conversationRepository;

    /**
     * Adds a turn to the review of its conversation, which is started with the conversation's first recorded turn.
     *
     * @param conversation the conversation the turn belongs to, which is about an application
     * @param turn         what the turn did
     */
    public Future<Void> recordTurn(UseConversation conversation, UseTurnRecord turn) {
        Validate.notNull(conversation.getApplicationId(), "The conversation is about no application");
        String organizationId = conversation.getOrganizationId();
        // read and saved without a lock: a conversation's turns run one at a time, and each is recorded here
        // before the conversation takes its next
        return reviewRepository.findById(conversation.getId(), organizationId)
                               .compose(found -> {
                                   UseConversationReview review = found != null ? found : new UseConversationReview()
                                           .setId(conversation.getId())
                                           .setOrganizationId(organizationId)
                                           .setApplicationId(conversation.getApplicationId())
                                           .setOwnerId(conversation.getOwnerId())
                                           .setCreated(turn.getStarted());
                                   review.getTurns().add(turn);
                                   Set<UseTurnFlagType> flags = new LinkedHashSet<>(review.getFlags());
                                   flags.addAll(turn.getFlags());
                                   review.setFlags(List.copyOf(flags))
                                         .setTitle(conversation.getTitle())
                                         .setUpdated(turn.getEnded());
                                   return reviewRepository.save(review, organizationId);
                               })
                               .mapEmpty();
    }

    /**
     * The reviews of the conversations of every organization, the most recently continued first. Each comes with
     * its turns, and without the model calls of those turns.
     *
     * @param organizationId the organization whose conversations to return, or null for every organization's
     * @param flag           the flag a conversation must carry, or null for every conversation
     */
    public Future<Page<UseConversationReview>> findReviews(String organizationId, UseTurnFlagType flag, Pageable pageable) {
        return reviewRepository.findAllAcrossOrganizations(organizationId, flag, pageable);
    }

    /**
     * Adds up the turns of an organization's reviewed conversations that started at or after a time.
     *
     * @param organizationId the organization whose conversations to add up
     * @param since          the earliest start of a turn to count
     */
    public Future<UseTurnSummary> summarizeTurns(String organizationId, Date since) {
        Validate.notBlank(organizationId, "organizationId is required");
        Validate.notNull(since, "since is required");
        return summarizeTurns(organizationId, since, 0, UseTurnSummary.NONE);
    }

    private Future<UseTurnSummary> summarizeTurns(String organizationId, Date since, int pageNumber, UseTurnSummary counted) {
        return reviewRepository.findAllAcrossOrganizations(organizationId, null, Pageable.create(pageNumber, SUMMARY_PAGE_SIZE, null))
                               .compose(page -> {
                                   UseTurnSummary summary = counted;
                                   boolean reachedOlder = page.getContent().size() < SUMMARY_PAGE_SIZE;
                                   for (UseConversationReview review : page.getContent()) {
                                       // the reviews come most recently continued first, so one last continued
                                       // before the time ends the reviews that hold a turn to count
                                       if (review.getUpdated().before(since)) {
                                           reachedOlder = true;
                                       } else {
                                           for (UseTurnRecord turn : review.getTurns()) {
                                               if (!turn.getStarted().before(since)) {
                                                   summary = summary.plus(turn);
                                               }
                                           }
                                       }
                                   }
                                   return reachedOlder
                                           ? Future.succeededFuture(summary)
                                           : summarizeTurns(organizationId, since, pageNumber + 1, summary);
                               });
    }

    /**
     * Opens a reviewed conversation, and records that the reader did.
     *
     * @param readerId       the id of the system user who opens the conversation
     * @param organizationId the organization the conversation belongs to
     * @param conversationId the id of the conversation
     * @return the conversation with its review and its latest reads; fails when the organization has no reviewed
     * conversation with the id
     */
    public Future<UseReviewedConversation> readConversation(String readerId, String organizationId, String conversationId) {
        Validate.notBlank(readerId, "readerId is required");
        Validate.notBlank(conversationId, "conversationId is required");
        return reviewRepository.findById(conversationId, organizationId).compose(review -> {
            Validate.isTrue(review != null, "The organization has no reviewed conversation %s", conversationId);
            UseReviewRead read = new UseReviewRead().setId(UUID.randomUUID().toString())
                                                    .setOrganizationId(organizationId)
                                                    .setApplicationId(review.getApplicationId())
                                                    .setConversationId(conversationId)
                                                    .setReaderId(readerId)
                                                    .setRead(new Date());
            // the read is recorded before anything of the conversation is returned, and refreshed so that it is
            // among the reads returned with it
            return readRepository.createSync(read, organizationId)
                                 .compose(recorded -> Future.all(conversationRepository.findById(conversationId, organizationId),
                                                                 readRepository.findAllForConversation(conversationId, organizationId,
                                                                                                       Pageable.ofSize(LATEST_READS))))
                                 .map(found -> {
                                     UseConversation conversation = found.resultAt(0);
                                     // its owner deleted the conversation while it was being opened
                                     Validate.isTrue(conversation != null, "The organization has no reviewed conversation %s",
                                                     conversationId);
                                     return new UseReviewedConversation(review, conversation,
                                                                        found.<Page<UseReviewRead>>resultAt(1).getContent());
                                 });
        });
    }
}
