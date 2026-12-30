package org.kinotic.test.tests.core.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kinotic.domain.api.model.use.UseConversation;
import org.kinotic.domain.api.model.use.UseEvent;
import org.kinotic.domain.api.model.use.UseEventType;
import org.kinotic.domain.api.model.use.UseMessage;
import org.kinotic.domain.api.model.use.UseMessageRole;
import org.kinotic.domain.api.model.use.UsePreference;
import org.kinotic.app.api.services.UseService;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.kinotic.domain.api.model.security.participant.DefaultApplicationParticipant;
import org.kinotic.management.api.services.ApplicationService;
import org.kinotic.test.support.kinotic.UseChatTestBase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies a chat turn of the User Specific Experience against a model served over the OpenAI wire format by this
 * test: the turn streams the model's reply and records it in the user's conversation, a tool the model calls is run
 * and its answer sent back to the model, a conversation is its owner's alone, and an application that does not offer
 * the experience refuses every call.
 */
@SpringBootTest
public class UseServiceTests extends UseChatTestBase {

    // a message the served model answers by calling the savePreference tool
    private static final String REMEMBER = "Remember that I want dates day first";

    @Autowired
    private UseService useService;
    @Autowired
    private ApplicationService applicationService;

    @BeforeEach
    public void serveRemember() {
        modelCallsTool(REMEMBER, "savePreference", "{\\\"text\\\":\\\"Dates day first\\\"}");
    }

    @Test
    public void aTurnStreamsTheReplyAndRecordsItInTheConversation() throws Exception {
        ApplicationParticipant user = user(application(true), "user-" + suffix());
        UseConversation conversation = await(runAs(user, useService::createConversation));

        List<UseEvent> events = turn(user, () -> useService.chat(conversation.getId(), "Which orders are late?"));

        assertTrue(events.stream().allMatch(event -> event.getType() == UseEventType.TEXT), describe(events));
        assertEquals(REPLY, events.stream().map(UseEvent::getText).collect(Collectors.joining()));
        UseConversation stored = await(runAs(user, () -> useService.findConversation(conversation.getId())));
        assertEquals("Which orders are late?", stored.getTitle());
        assertEquals(List.of(UseMessageRole.USER, UseMessageRole.ASSISTANT),
                     stored.getMessages().stream().map(UseMessage::getRole).toList());
        assertEquals(REPLY, stored.getMessages().getLast().getText());
        // the turn is over, so following it completes at once
        assertTrue(turn(user, () -> useService.followRunningTurn(conversation.getId())).isEmpty());
    }

    @Test
    public void aToolTheModelCallsIsRunAndAnsweredToTheModel() throws Exception {
        ApplicationParticipant user = user(application(true), "user-" + suffix());
        UseConversation conversation = await(runAs(user, useService::createConversation));

        List<UseEvent> events = turn(user, () -> useService.chat(conversation.getId(), REMEMBER));

        assertEquals(UseEventType.PROGRESS, events.getFirst().getType(), describe(events));
        assertEquals(REPLY, events.stream().filter(event -> event.getType() == UseEventType.TEXT)
                                  .map(UseEvent::getText).collect(Collectors.joining()));
        assertEquals(List.of("Dates day first"),
                     await(runAs(user, useService::findPreferences)).stream().map(UsePreference::getText).toList());
    }

    @Test
    public void aConversationIsItsOwnersAlone() throws Exception {
        String applicationId = application(true);
        ApplicationParticipant owner = user(applicationId, "owner-" + suffix());
        ApplicationParticipant other = user(applicationId, "other-" + suffix());
        UseConversation conversation = await(runAs(owner, useService::createConversation));

        assertThrows(ExecutionException.class,
                     () -> await(runAs(other, () -> useService.findConversation(conversation.getId()))));
        assertThrows(ExecutionException.class,
                     () -> await(runAs(other, () -> useService.deleteConversation(conversation.getId()))));
        List<UseEvent> events = turn(other, () -> useService.chat(conversation.getId(), "Which orders are late?"));
        assertEquals(List.of(UseEventType.ERROR), events.stream().map(UseEvent::getType).toList());
        assertTrue(await(runAs(other, () -> useService.findConversations(Pageable.ofSize(10)))).getContent().isEmpty());
        assertEquals(List.of(conversation.getId()),
                     await(runAs(owner, () -> useService.findConversations(Pageable.ofSize(10))))
                             .getContent().stream().map(UseConversation::getId).toList());
        // the owner's conversation took no message from the other user
        assertTrue(await(runAs(owner, () -> useService.findConversation(conversation.getId()))).getMessages().isEmpty());
    }

    @Test
    public void aPreferenceIsItsOwnersAlone() throws Exception {
        String applicationId = application(true);
        ApplicationParticipant owner = user(applicationId, "owner-" + suffix());
        ApplicationParticipant other = user(applicationId, "other-" + suffix());

        UsePreference saved = await(runAs(owner, () -> useService.savePreference(" Show dates as day, month, year ")));

        assertEquals("Show dates as day, month, year", saved.getText());
        assertEquals(List.of(saved.getId()),
                     await(runAs(owner, useService::findPreferences)).stream().map(UsePreference::getId).toList());
        assertTrue(await(runAs(other, useService::findPreferences)).isEmpty());
        assertThrows(ExecutionException.class,
                     () -> await(runAs(other, () -> useService.deletePreference(saved.getId()))));
        await(runAs(owner, () -> useService.deletePreference(saved.getId())));
        assertTrue(await(runAs(owner, useService::findPreferences)).isEmpty());
    }

    @Test
    public void anApplicationThatDoesNotOfferUseRefusesEveryCall() throws Exception {
        ApplicationParticipant user = user(application(false), "user-" + suffix());

        ExecutionException refused = assertThrows(ExecutionException.class,
                                                  () -> await(runAs(user, useService::createConversation)));
        assertTrue(refused.getCause().getMessage().contains("does not offer"), refused.getCause().getMessage());
        List<UseEvent> events = turn(user, () -> useService.chat("any", "Which orders are late?"));
        assertEquals(List.of(UseEventType.ERROR), events.stream().map(UseEvent::getType).toList());
    }

    private String application(boolean useEnabled) throws Exception {
        Application application = new Application("experience-app-" + suffix(), "User Specific Experience application")
                .setUseEnabled(useEnabled);
        application.setOrganizationId(TEST_ORG_ID);
        return await(runAsOrganization(() -> applicationService.createSync(application))).getId();
    }

    private static ApplicationParticipant user(String applicationId, String id) {
        return new DefaultApplicationParticipant(id, TEST_ORG_ID, applicationId, "tenant-" + id,
                                                 Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY,
                                                        ParticipantConstants.PARTICIPANT_TYPE_USER),
                                                 List.of("USER"));
    }
}
