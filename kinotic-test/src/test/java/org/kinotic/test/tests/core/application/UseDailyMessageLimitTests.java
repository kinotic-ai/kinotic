package org.kinotic.test.tests.core.application;

import org.junit.jupiter.api.Test;
import org.kinotic.app.api.services.UseService;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.kinotic.domain.api.model.security.participant.DefaultApplicationParticipant;
import org.kinotic.domain.api.model.security.participant.DefaultOrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.model.use.UseConversation;
import org.kinotic.domain.api.model.use.UseEvent;
import org.kinotic.domain.api.model.use.UseEventType;
import org.kinotic.management.api.services.ApplicationService;
import org.kinotic.management.api.services.OrganizationUseService;
import org.kinotic.test.support.kinotic.UseChatTestBase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies the daily message limits of the User Specific Experience: a message over a limit is refused and left
 * out of the conversation, a member's limit is their own, and the users of all of an organization's applications
 * share one.
 */
@SpringBootTest(properties = {"kinotic.domain.use.memberDailyMessageLimit=2",
                              "kinotic.domain.use.applicationDailyMessageLimit=2"})
public class UseDailyMessageLimitTests extends UseChatTestBase {

    @Autowired
    private OrganizationUseService useService;
    @Autowired
    private UseService applicationUseService;
    @Autowired
    private ApplicationService applicationService;

    @Test
    public void aMessageOverTheLimitIsRefusedAndOnlyForItsSender() throws Exception {
        OrganizationParticipant member = member();
        UseConversation conversation = await(runAs(member, useService::createConversation));

        for (String message : List.of("Which orders are late?", "And which are early?")) {
            List<UseEvent> events = turn(member, () -> useService.chat(conversation.getId(), message));
            assertTrue(events.stream().allMatch(event -> event.getType() == UseEventType.TEXT), describe(events));
        }
        List<UseEvent> refused = turn(member, () -> useService.chat(conversation.getId(), "And which are on time?"));

        assertEquals(List.of(UseEventType.ERROR), refused.stream().map(UseEvent::getType).toList(), describe(refused));
        assertTrue(refused.getFirst().getText().contains("limit of 2 messages"), describe(refused));
        assertEquals(4, await(runAs(member, () -> useService.findConversation(conversation.getId()))).getMessages().size());

        OrganizationParticipant other = member();
        UseConversation othersConversation = await(runAs(other, useService::createConversation));
        List<UseEvent> events = turn(other, () -> useService.chat(othersConversation.getId(), "Which orders are late?"));
        assertTrue(events.stream().allMatch(event -> event.getType() == UseEventType.TEXT), describe(events));
    }

    @Test
    public void theUsersOfAnOrganizationsApplicationsShareOneLimit() throws Exception {
        for (int i = 0; i < 2; i++) {
            ApplicationParticipant user = user(application());
            UseConversation conversation = await(runAs(user, applicationUseService::createConversation));
            List<UseEvent> events = turn(user, () -> applicationUseService.chat(conversation.getId(), "Which orders are late?"));
            assertTrue(events.stream().allMatch(event -> event.getType() == UseEventType.TEXT), describe(events));
        }
        ApplicationParticipant third = user(application());
        UseConversation conversation = await(runAs(third, applicationUseService::createConversation));
        List<UseEvent> refused = turn(third, () -> applicationUseService.chat(conversation.getId(), "Which orders are late?"));

        assertEquals(List.of(UseEventType.ERROR), refused.stream().map(UseEvent::getType).toList(), describe(refused));
        assertTrue(refused.getFirst().getText().contains("limit of 2 messages"), describe(refused));
        assertTrue(await(runAs(third, () -> applicationUseService.findConversation(conversation.getId()))).getMessages().isEmpty());

        // the applications' shared count leaves a member's own allowance as it is
        OrganizationParticipant member = member();
        UseConversation membersConversation = await(runAs(member, useService::createConversation));
        List<UseEvent> events = turn(member, () -> useService.chat(membersConversation.getId(), "Which orders are late?"));
        assertTrue(events.stream().allMatch(event -> event.getType() == UseEventType.TEXT), describe(events));
    }

    private String application() throws Exception {
        Application application = new Application("limit-app-" + suffix(), "Daily message limit application")
                .setUseEnabled(true);
        application.setOrganizationId(TEST_ORG_ID);
        return await(runAsOrganization(() -> applicationService.createSync(application))).getId();
    }

    private static ApplicationParticipant user(String applicationId) {
        String id = "user-" + suffix();
        return new DefaultApplicationParticipant(id, TEST_ORG_ID, applicationId, "tenant-" + id,
                                                 Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY,
                                                        ParticipantConstants.PARTICIPANT_TYPE_USER),
                                                 List.of("USER"));
    }

    private static OrganizationParticipant member() {
        return new DefaultOrganizationParticipant("member-" + suffix(), TEST_ORG_ID,
                                                  Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY,
                                                         ParticipantConstants.PARTICIPANT_TYPE_USER),
                                                  List.of("ADMIN"));
    }
}
