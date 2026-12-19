package org.kinotic.domain.api.ee.services.use;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.ee.model.use.UseProblem;
import org.kinotic.domain.api.ee.model.use.UseProblemOccurrence;
import org.kinotic.domain.api.ee.model.use.UseProblemSummary;
import org.kinotic.domain.api.ee.repositories.UseConversationRepository;
import org.kinotic.domain.api.ee.repositories.UseConversationReviewRepository;
import org.kinotic.domain.api.ee.repositories.UseTurnTranscriptRepository;
import org.kinotic.domain.api.model.use.UseConversation;
import org.kinotic.domain.api.model.use.UseConversationReview;
import org.kinotic.domain.api.model.use.UseReviewedConversation;
import org.kinotic.domain.api.model.use.UseToolFailure;
import org.kinotic.domain.api.model.use.UseTranscriptEntry;
import org.kinotic.domain.api.model.use.UseTurnFlagType;
import org.kinotic.domain.api.model.use.UseTurnRecord;
import org.kinotic.domain.api.model.use.UseReportedIssue;
import org.kinotic.domain.api.model.use.UseTurnTranscript;
import org.kinotic.domain.api.ee.model.use.UseTurnSummary;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * The record kept of the conversations in which applications are built with Kin, for the system's reviewers: what
 * each turn did, everything the assistant said and did in it, and what goes wrong across them. Only a conversation
 * with a recorded turn can be opened here. Does not check who the reader is: the caller answers for the reader
 * being a system user.
 */
@Component
@RequiredArgsConstructor
public class UseReviewService {

    private static final int REVIEW_PAGE_SIZE = 50;
    private static final int MAX_PROBLEM_OCCURRENCES = 20;
    private static final int MAX_SIGNATURE = 160;
    // a turn with one of these stopped at it; a turn with any other flag went on
    private static final Set<UseTurnFlagType> STOPPING_FLAGS = EnumSet.of(UseTurnFlagType.CUT_OFF, UseTurnFlagType.STEP_LIMIT,
                                                                          UseTurnFlagType.FAILED, UseTurnFlagType.NO_REPLY);
    // a turn with one of these has a problem for each failed call or reported issue it recorded, in place of one for the flag
    private static final Set<UseTurnFlagType> DETAILED_FLAGS = EnumSet.of(UseTurnFlagType.TOOL_FAILED, UseTurnFlagType.MISSING_FEATURE,
                                                                          UseTurnFlagType.WRONG_RESULT);
    private static final Comparator<UseProblemSummary> MOST_HARMFUL_FIRST =
            Comparator.comparingLong(UseProblemSummary::unrecoveredTurns)
                      .thenComparingLong(UseProblemSummary::conversations)
                      .thenComparingLong(UseProblemSummary::turns)
                      .reversed();
    // what a failing call's answer starts with whatever failed
    private static final Pattern FAILURE_PREFIX = Pattern.compile("^The (?:function|call) failed: ");
    private static final Pattern QUOTED = Pattern.compile("'[^']*'|\"[^\"]*\"|`[^`]*`");
    // a word with a slash in it, or a file name with its extension
    private static final Pattern PATH = Pattern.compile("\\S*/\\S+|\\b[\\w-]+(?:\\.[\\w-]+)*\\.[a-z]{2,4}\\b");
    // a UUID, or the hexadecimal id of a commit
    private static final Pattern ID = Pattern.compile(
            "\\b[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}\\b|\\b(?=[0-9a-f]*\\d)[0-9a-f]{7,40}\\b");
    private static final Pattern NUMBER = Pattern.compile("\\b\\d+\\b");

    private final UseConversationReviewRepository reviewRepository;
    private final UseConversationRepository conversationRepository;
    private final UseTurnTranscriptRepository transcriptRepository;

    /**
     * Adds a turn to the review of its conversation, which is started with the conversation's first recorded turn,
     * and keeps the turn's transcript.
     *
     * @param conversation the conversation the turn belongs to, which is about an application
     * @param turn         what the turn did
     * @param transcript   what the assistant said and did in the turn, in full
     */
    public Future<Void> recordTurn(UseConversation conversation, UseTurnRecord turn, List<UseTranscriptEntry> transcript) {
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
                                   int position = review.getTurns().size();
                                   review.getTurns().add(turn);
                                   Set<UseTurnFlagType> flags = new LinkedHashSet<>(review.getFlags());
                                   flags.addAll(turn.getFlags());
                                   review.setFlags(List.copyOf(flags))
                                         .setTitle(conversation.getTitle())
                                         .setUpdated(turn.getEnded());
                                   // the review goes first, so a transcript is only ever kept for a turn that is recorded
                                   return reviewRepository.save(review, organizationId)
                                                          .compose(saved -> recordTranscript(review, position, turn, transcript));
                               });
    }

    private Future<Void> recordTranscript(UseConversationReview review, int position, UseTurnRecord turn,
                                          List<UseTranscriptEntry> transcript) {
        Future<Void> ret;
        if (transcript.isEmpty()) {
            ret = Future.succeededFuture();
        } else {
            ret = transcriptRepository.record(new UseTurnTranscript().setId(review.getId() + ":" + position)
                                                                     .setOrganizationId(review.getOrganizationId())
                                                                     .setApplicationId(review.getApplicationId())
                                                                     .setConversationId(review.getId())
                                                                     .setTurn(position)
                                                                     .setStarted(turn.getStarted())
                                                                     .setEntries(transcript));
        }
        return ret;
    }

    /**
     * The reviews of the conversations of every organization, the most recently continued first. Each comes with
     * its turns, and without the model calls of those turns.
     *
     * @param organizationId the organization whose conversations to return, or null for every organization's
     * @param flags          the flags of which a conversation must carry at least one; null or empty for every
     *                       conversation
     */
    public Future<Page<UseConversationReview>> findReviews(String organizationId, List<UseTurnFlagType> flags, Pageable pageable) {
        return reviewRepository.findAllAcrossOrganizations(organizationId, flags != null ? flags : List.of(), pageable);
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
        AtomicReference<UseTurnSummary> summary = new AtomicReference<>(UseTurnSummary.NONE);
        return forEachReviewSince(organizationId, since, 0, review -> {
            for (UseTurnRecord turn : review.getTurns()) {
                if (!turn.getStarted().before(since)) {
                    summary.set(summary.get().plus(turn));
                }
            }
        }).map(done -> summary.get());
    }

    /**
     * What went wrong in the turns of every organization's reviewed conversations that started at or after a time:
     * each flag a turn carries that is a {@link UseTurnFlagType#isProblem() problem}, each way a tool call failed,
     * and each thing a user asked for that Kinotic cannot do. A failed call is told apart by its tool and by what it
     * answered, with the names, paths, ids and numbers of the answer left out, and a missing feature by its name. No
     * turn gets past a missing feature or past a result its user says is wrong.
     *
     * @param since the earliest start of a turn to count
     * @return the problems, those that most turns did not get past first
     */
    public Future<List<UseProblemSummary>> findProblems(Date since) {
        Validate.notNull(since, "since is required");
        Map<UseProblem, List<UseProblemOccurrence>> found = new HashMap<>();
        return forEachReviewSince(null, since, 0, review -> collectProblems(review, since, found))
                .map(done -> found.entrySet().stream()
                                  .map(problem -> summarize(problem.getKey(), problem.getValue()))
                                  .sorted(MOST_HARMFUL_FIRST)
                                  .toList());
    }

    // gives the consumer each review continued at or after the time, a page at a time
    private Future<Void> forEachReviewSince(String organizationId, Date since, int pageNumber, Consumer<UseConversationReview> consumer) {
        return reviewRepository.findAllAcrossOrganizations(organizationId, List.of(), Pageable.create(pageNumber, REVIEW_PAGE_SIZE, null))
                               .compose(page -> {
                                   boolean reachedOlder = page.getContent().size() < REVIEW_PAGE_SIZE;
                                   for (UseConversationReview review : page.getContent()) {
                                       // the reviews come most recently continued first, so one last continued
                                       // before the time ends the reviews that hold a turn of the time
                                       if (review.getUpdated().before(since)) {
                                           reachedOlder = true;
                                       } else {
                                           consumer.accept(review);
                                       }
                                   }
                                   return reachedOlder
                                           ? Future.succeededFuture()
                                           : forEachReviewSince(organizationId, since, pageNumber + 1, consumer);
                               });
    }

    // adds an occurrence to each problem a turn of the review had at or after the time
    private static void collectProblems(UseConversationReview review, Date since, Map<UseProblem, List<UseProblemOccurrence>> found) {
        List<UseTurnRecord> turns = review.getTurns();
        for (int position = 0; position < turns.size(); position++) {
            UseTurnRecord turn = turns.get(position);
            if (!turn.getStarted().before(since)) {
                boolean latestTurn = position == turns.size() - 1;
                // a problem counts once for the turn, however often it happened in it
                Map<UseProblem, UseProblemOccurrence> ofTurn = new LinkedHashMap<>();
                for (UseTurnFlagType flag : turn.getFlags()) {
                    if (flag.isProblem() && !DETAILED_FLAGS.contains(flag)) {
                        ofTurn.put(new UseProblem(flag, null, null, null),
                                   occurrence(review, position, null, !STOPPING_FLAGS.contains(flag), latestTurn));
                    }
                }
                // a failure that happened again later in the turn replaces the earlier one, so the occurrence says
                // whether the turn got past the last of them
                for (UseToolFailure failure : turn.getFailures()) {
                    ofTurn.put(new UseProblem(UseTurnFlagType.TOOL_FAILED, failure.getTool(), failure.getTitle(), signature(failure.getError())),
                               occurrence(review, position, failure.getError(), failure.isRecovered(), latestTurn));
                }
                for (UseReportedIssue issue : turn.getReportedIssues()) {
                    // a missing feature is the same problem wherever it has the same name; what users say is wrong
                    // with a build differs each time, so those are one problem and each occurrence says what
                    boolean named = issue.getFlag() == UseTurnFlagType.MISSING_FEATURE;
                    ofTurn.put(new UseProblem(issue.getFlag(), null, null, named ? issue.getSubject() : null),
                               occurrence(review, position, named ? issue.getDetail() : issue.getSubject() + ": " + issue.getDetail(),
                                          false, latestTurn));
                }
                ofTurn.forEach((problem, occurrence) -> found.computeIfAbsent(problem, first -> new ArrayList<>()).add(occurrence));
            }
        }
    }

    private static UseProblemOccurrence occurrence(UseConversationReview review, int position, String error, boolean recovered,
                                                   boolean latestTurn) {
        return new UseProblemOccurrence(review.getOrganizationId(), review.getId(), review.getApplicationId(), review.getTitle(),
                                        position, review.getTurns().get(position).getStarted(), error, recovered, latestTurn);
    }

    // what a failed call answered, without what differs from one failure of the same sort to the next
    private static String signature(String error) {
        String ret = FAILURE_PREFIX.matcher(StringUtils.defaultString(error)).replaceFirst("");
        ret = QUOTED.matcher(ret).replaceAll("'…'");
        ret = PATH.matcher(ret).replaceAll("<path>");
        ret = ID.matcher(ret).replaceAll("<id>");
        ret = NUMBER.matcher(ret).replaceAll("<n>");
        return StringUtils.abbreviate(StringUtils.normalizeSpace(ret), MAX_SIGNATURE);
    }

    private static UseProblemSummary summarize(UseProblem problem, List<UseProblemOccurrence> occurrences) {
        List<UseProblemOccurrence> latestFirst = occurrences.stream()
                                                            .sorted(Comparator.comparing(UseProblemOccurrence::started).reversed())
                                                            .toList();
        return new UseProblemSummary(problem,
                                     occurrences.size(),
                                     occurrences.stream().map(UseProblemOccurrence::conversationId).distinct().count(),
                                     occurrences.stream().map(UseProblemOccurrence::organizationId).distinct().count(),
                                     occurrences.stream().filter(occurrence -> !occurrence.recovered()).count(),
                                     occurrences.stream().filter(occurrence -> occurrence.latestTurn() && !occurrence.recovered()).count(),
                                     latestFirst.getFirst().started(),
                                     latestFirst.stream().limit(MAX_PROBLEM_OCCURRENCES).toList());
    }

    /**
     * Opens a reviewed conversation.
     *
     * @param organizationId the organization the conversation belongs to
     * @param conversationId the id of the conversation
     * @return the conversation with its review; fails when the organization has no reviewed conversation with the id
     */
    public Future<UseReviewedConversation> readConversation(String organizationId, String conversationId) {
        Validate.notBlank(conversationId, "conversationId is required");
        return reviewRepository.findById(conversationId, organizationId).compose(review -> {
            Validate.isTrue(review != null, "The organization has no reviewed conversation %s", conversationId);
            return conversationRepository.findById(conversationId, organizationId).map(conversation -> {
                // its owner deleted the conversation while it was being opened
                Validate.isTrue(conversation != null, "The organization has no reviewed conversation %s", conversationId);
                return new UseReviewedConversation(review, conversation);
            });
        });
    }

    /**
     * Everything the assistant said and did in one turn of a reviewed conversation, in full: the words of each
     * answer of the model and each tool call with all of its arguments and all of its answer.
     *
     * @param organizationId the organization the conversation belongs to
     * @param conversationId the id of the conversation
     * @param turn           the position of the turn in the turns of the conversation's review
     * @return the turn's transcript in the order the assistant said and did it; empty when none is kept for the
     * turn, as for one that ran more than about thirty days ago
     */
    public Future<List<UseTranscriptEntry>> findTurnTranscript(String organizationId, String conversationId, int turn) {
        return transcriptRepository.findByTurn(organizationId, conversationId, turn)
                                   .map(transcript -> transcript != null ? transcript.getEntries() : List.of());
    }
}
