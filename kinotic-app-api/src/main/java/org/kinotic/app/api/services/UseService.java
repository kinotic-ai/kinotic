package org.kinotic.app.api.services;

import java.util.List;
import io.vertx.core.Future;
import org.kinotic.domain.api.model.use.UseConversation;
import org.kinotic.domain.api.model.use.UseEvent;
import org.kinotic.domain.api.model.use.UsePreference;
import org.kinotic.domain.api.model.use.UseViewInfo;
import org.kinotic.domain.api.model.use.UseEventType;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.core.api.annotations.Version;
import org.kinotic.core.api.annotations.Zone;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.idl.api.annotations.AuthzUnchecked;
import reactor.core.publisher.Flux;

/**
 * The User Specific Experience of an application: the conversations a signed-in user of the application holds with
 * Kin, its assistant. Every call acts for the calling user alone, who reads and continues only the conversations
 * they started. Every call fails while the application does not offer the User Specific Experience, or no installed
 * Kinotic Enterprise License turns it on.
 */
@Publish
@AuthzUnchecked
@Version("1.0.0")
@Zone(DomainUtil.APP_API_ZONE)
public interface UseService {

    /**
     * Starts a conversation of the calling user.
     *
     * @return the new conversation, which holds no messages
     */
    Future<UseConversation> createConversation();

    /**
     * @return the calling user's conversations, the most recently updated first
     */
    Future<Page<UseConversation>> findConversations(Pageable pageable);

    /**
     * @param conversationId the conversation's id
     * @return the conversation; fails for an id that names no conversation of the calling user
     */
    Future<UseConversation> findConversation(String conversationId);

    /**
     * Deletes a conversation of the calling user. Fails while a turn of the conversation is running, and for an id
     * that names no conversation of the calling user.
     *
     * @param conversationId the conversation's id
     */
    Future<Void> deleteConversation(String conversationId);

    /**
     * Sends the user's message and streams the assistant's turn: its reply as {@link UseEventType#TEXT}
     * chunks, interleaved with what it is doing. The assistant calls the functions the application's services
     * offer as tools, as the calling user. A function that only reads runs at once; before any other, the turn
     * ends with an {@link UseEventType#APPROVAL_REQUIRED} event, and the reply waits in the conversation for
     * {@link #decideApproval}, however long the user takes. The turn runs to its end whether or not the stream is
     * still subscribed, and records its reply in the conversation. The stream completes when the turn is over, and ends with an {@link UseEventType#ERROR}
     * event when the turn fails or a turn of the conversation is already running.
     *
     * @param conversationId the id of a conversation of the calling user
     * @param message        what the user asked for
     * @return the turn's events
     */
    Flux<UseEvent> chat(String conversationId, String message);

    /**
     * Streams the conversation's running turn as {@link #chat} does, from the turn's first event: the events it has
     * sent so far, then the rest as they happen. Completes at once when no turn of the conversation is running, as
     * when the turn ended before the call, whose reply the conversation then holds.
     *
     * @param conversationId the id of a conversation of the calling user
     * @return the running turn's events
     */
    Flux<UseEvent> followRunningTurn(String conversationId);

    /**
     * Approves or declines the action the conversation's last reply waits on, and streams the turn that carries the
     * reply on as {@link #chat} streams a turn. An approved action is taken first; a declined one is not taken, and
     * the assistant is told the user declined it. A message sent in place of a decision ends the wait, and the
     * action is not taken.
     *
     * @param conversationId the id of a conversation of the calling user
     * @param approvalId     the id of the approval, from its {@link UseEventType#APPROVAL_REQUIRED} event or the
     *                       conversation's last message
     * @param approved       whether the assistant may take the action
     * @return the turn's events, which end with an {@link UseEventType#ERROR} event when the conversation waits on
     * no approval with the id
     */
    Flux<UseEvent> decideApproval(String conversationId, String approvalId, boolean approved);

    /**
     * Lists the views the assistant wrote for the calling user in the application, the most recently changed
     * first.
     *
     * @param pageable the page to return
     * @return a page of the user's views
     */
    Future<Page<UseViewInfo>> findViews(Pageable pageable);

    /**
     * Returns one of the calling user's views, as a conversation that showed it needs it to show it again.
     *
     * @param viewId the view
     * @return the view, or null when the user has no view with the id
     */
    Future<UseViewInfo> findView(String viewId);

    /**
     * Records whether the calling user keeps one of their views among their saved views.
     *
     * @param viewId the view
     * @param pinned whether the user keeps it
     * @return a future that completes once it is recorded
     */
    Future<Void> pinView(String viewId, boolean pinned);

    /**
     * Removes one of the calling user's views.
     *
     * @param viewId the view
     * @return a future that completes once the removal is asked for
     */
    Future<Void> deleteView(String viewId);

    /**
     * Puts one of the calling user's views back to an earlier version, by saving that version again as the
     * view's next version and waiting for its build.
     *
     * @param viewId  the view
     * @param version the number of the version to go back to, among the 20 most recent
     * @return the view once the build ended, built or failed; fails when the view keeps no such version
     */
    Future<UseViewInfo> restoreViewVersion(String viewId, long version);

    /**
     * Lists what the calling user asked the assistant to remember in the application, which the assistant
     * follows in every turn.
     *
     * @return the user's preferences, the oldest first
     */
    Future<List<UsePreference>> findPreferences();

    /**
     * Remembers a preference of the calling user.
     *
     * @param text the preference, at most 500 characters
     * @return the stored preference; fails when the user already has 50
     */
    Future<UsePreference> savePreference(String text);

    /**
     * Forgets one of the calling user's preferences.
     *
     * @param preferenceId the preference
     * @return a future that completes once it is forgotten
     */
    Future<Void> deletePreference(String preferenceId);
}
