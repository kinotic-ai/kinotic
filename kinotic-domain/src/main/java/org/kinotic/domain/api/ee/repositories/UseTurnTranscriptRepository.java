package org.kinotic.domain.api.ee.repositories;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.Validate;
import org.kinotic.domain.api.model.use.UseTurnTranscript;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.springframework.stereotype.Component;

/**
 * The {@link UseTurnTranscript} of each recorded turn of the conversations in which applications are built with Kin,
 * an append-only data stream that keeps about the last thirty days.
 */
@Component
@RequiredArgsConstructor
public class UseTurnTranscriptRepository {

    private static final String DATA_STREAM = "kinotic_use_turn_transcript";

    private final CrudServiceTemplate crudServiceTemplate;

    /**
     * Appends the transcript under its id, visible to search when the future completes.
     */
    public Future<Void> record(UseTurnTranscript transcript) {
        Validate.notBlank(transcript.getId(), "transcript id cannot be blank");
        // searchable at once, so a delete of its conversation that follows the turn finds it
        return crudServiceTemplate.createSync(DATA_STREAM, transcript.getId(), transcript, null).mapEmpty();
    }

    /**
     * @param turn the position of the turn in the turns of the conversation's review
     * @return the transcript of the turn, or null when none is kept
     */
    public Future<UseTurnTranscript> findByTurn(String organizationId, String conversationId, int turn) {
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        Validate.notBlank(conversationId, "conversationId cannot be blank");
        return crudServiceTemplate.findFirst(DATA_STREAM, UseTurnTranscript.class, b -> b.query(crudServiceTemplate.composeFilter(
                crudServiceTemplate.termFilter("organizationId", organizationId),
                crudServiceTemplate.termFilter("conversationId", conversationId),
                crudServiceTemplate.termFilter("turn", turn))));
    }

    /**
     * Deletes the transcript of every turn of the conversation, visible to search when the future completes.
     */
    public Future<Void> deleteAllForConversation(String conversationId, String organizationId) {
        Validate.notBlank(conversationId, "conversationId cannot be blank");
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        return crudServiceTemplate.deleteByQuerySync(DATA_STREAM, b -> b.query(crudServiceTemplate.composeFilter(
                crudServiceTemplate.termFilter("organizationId", organizationId),
                crudServiceTemplate.termFilter("conversationId", conversationId))));
    }

    /**
     * Deletes the transcript of every turn of every conversation of the organization, visible to search when the
     * future completes.
     */
    public Future<Void> deleteAllForOrganization(String organizationId) {
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        return crudServiceTemplate.deleteByQuerySync(DATA_STREAM, b -> b.query(crudServiceTemplate.termFilter("organizationId", organizationId)));
    }

    /**
     * Deletes the transcript of every turn of every conversation about the application, visible to search when the
     * future completes.
     */
    public Future<Void> deleteAllForApplication(String applicationId, String organizationId) {
        Validate.notBlank(applicationId, "applicationId cannot be blank");
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        return crudServiceTemplate.deleteByQuerySync(DATA_STREAM, b -> b.query(crudServiceTemplate.composeFilter(
                crudServiceTemplate.termFilter("organizationId", organizationId),
                crudServiceTemplate.termFilter("applicationId", applicationId))));
    }
}
