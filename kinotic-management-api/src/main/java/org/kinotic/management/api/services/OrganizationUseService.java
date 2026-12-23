package org.kinotic.management.api.services;

import io.vertx.core.Future;
import java.util.List;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.idl.api.annotations.AuthzUnchecked;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.use.UseConversation;
import org.kinotic.domain.api.model.use.UseEvent;
import org.kinotic.domain.api.model.use.UseEventType;
import org.kinotic.domain.api.model.use.UsePreference;
import reactor.core.publisher.Flux;

/**
 * The User Specific Experience of an organization: the conversations a signed-in member of the organization holds
 * with Kin, the assistant of the organization's portal. Every call acts for the calling member alone, who reads and
 * continues only the conversations they started. Every call but {@link #isOffered} fails while no installed
 * Kinotic Enterprise License turns the User Specific Experience on.
 */
@Publish
@AuthzUnchecked
public interface OrganizationUseService {

    /**
     * @return whether an installed Kinotic Enterprise License turns the User Specific Experience on, so the
     *         organization's members can talk to Kin
     */
    Future<Boolean> isOffered();

    /**
     * Starts a conversation of the calling member.
     *
     * @return the new conversation, which holds no messages
     */
    Future<UseConversation> createConversation();

    /**
     * @param applicationId the id of an application of the organization
     * @return the conversation the calling member most recently continued about the application, in which Kin
     *         builds it; one is started when the member has none. Fails for an id that names no application of
     *         the organization that the calling member sees
     */
    Future<UseConversation> createApplicationConversationIfNotExist(String applicationId);

    /**
     * @return the calling member's conversations, the most recently updated first
     */
    Future<Page<UseConversation>> findConversations(Pageable pageable);

    /**
     * @param conversationId the conversation's id
     * @return the conversation; fails for an id that names no conversation of the calling member
     */
    Future<UseConversation> findConversation(String conversationId);

    /**
     * Deletes a conversation of the calling member. Fails while a turn of the conversation is running, and for an
     * id that names no conversation of the calling member.
     *
     * @param conversationId the conversation's id
     */
    Future<Void> deleteConversation(String conversationId);

    /**
     * Sends the member's message and streams Kin's turn: its reply as {@link UseEventType#TEXT} chunks, interleaved
     * with what it is doing. Kin calls the functions the organization's members may call as MCP tools, as the
     * calling member. A function that only reads runs at once; before any other, the turn ends with an
     * {@link UseEventType#APPROVAL_REQUIRED} event, and the reply waits in the conversation for
     * {@link #decideApproval}, however long the member takes. The turn runs to its end whether or not the stream is still subscribed, and records
     * its reply in the conversation. The stream completes when the turn is over, and ends with an
     * {@link UseEventType#ERROR} event when the turn fails or a turn of the conversation is already running.
     *
     * @param conversationId the id of a conversation of the calling member
     * @param message        what the member asked for
     * @return the turn's events
     */
    Flux<UseEvent> chat(String conversationId, String message);

    /**
     * Streams the conversation's running turn as {@link #chat} does, from the turn's first event: the events it has
     * sent so far, then the rest as they happen. Completes at once when no turn of the conversation is running, as
     * when the turn ended before the call, whose reply the conversation then holds.
     *
     * @param conversationId the id of a conversation of the calling member
     * @return the running turn's events
     */
    Flux<UseEvent> followRunningTurn(String conversationId);

    /**
     * Approves or declines the action the conversation's last reply waits on, and streams the turn that carries the
     * reply on as {@link #chat} streams a turn. An approved action is taken first; a declined one is not taken, and
     * Kin is told the member declined it. A message sent in place of a decision ends the wait, and the action is
     * not taken.
     *
     * @param conversationId the id of a conversation of the calling member
     * @param approvalId     the id of the approval, from its {@link UseEventType#APPROVAL_REQUIRED} event or the
     *                       conversation's last message
     * @param approved       whether Kin may take the action
     * @return the turn's events, which end with an {@link UseEventType#ERROR} event when the conversation waits on
     * no approval with the id
     */
    Flux<UseEvent> decideApproval(String conversationId, String approvalId, boolean approved);

    /**
     * Lists what the calling member asked Kin to remember, which Kin follows in every turn.
     *
     * @return the member's preferences, the oldest first
     */
    Future<List<UsePreference>> findPreferences();

    /**
     * Remembers a preference of the calling member.
     *
     * @param text the preference, at most 500 characters
     * @return the stored preference; fails when the member already has 50
     */
    Future<UsePreference> savePreference(String text);

    /**
     * Forgets one of the calling member's preferences.
     *
     * @param preferenceId the preference
     * @return a future that completes once it is forgotten
     */
    Future<Void> deletePreference(String preferenceId);

}
