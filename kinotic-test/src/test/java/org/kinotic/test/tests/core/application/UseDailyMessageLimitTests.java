package org.kinotic.test.tests.core.application;

import org.junit.jupiter.api.Test;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.domain.api.ee.repositories.UseTurnUsageRepository;
import org.kinotic.domain.api.model.security.participant.DefaultOrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.model.use.UseConversation;
import org.kinotic.domain.api.model.use.UseEvent;
import org.kinotic.domain.api.model.use.UseEventType;
import org.kinotic.management.api.services.OrganizationUseService;
import org.kinotic.test.support.kinotic.UseChatTestBase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies the daily message limit of the User Specific Experience: each message a user sends Kin is recorded as
 * a turn, a message over the limit is refused and left out of the conversation, and the limit is each user's own.
 */
@SpringBootTest(properties = "kinotic.domain.use.dailyMessageLimit=2")
public class UseDailyMessageLimitTests extends UseChatTestBase {

    @Autowired
    private OrganizationUseService useService;

    @Autowired
    private UseTurnUsageRepository turnUsages;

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
        assertEquals(2L, await(turnUsages.countForOwnerSince(TEST_ORG_ID, member.getId(),
                                                            Instant.now().minus(1, ChronoUnit.HOURS))));
        assertEquals(4, await(runAs(member, () -> useService.findConversation(conversation.getId()))).getMessages().size());

        OrganizationParticipant other = member();
        UseConversation othersConversation = await(runAs(other, useService::createConversation));
        List<UseEvent> events = turn(other, () -> useService.chat(othersConversation.getId(), "Which orders are late?"));
        assertTrue(events.stream().allMatch(event -> event.getType() == UseEventType.TEXT), describe(events));
    }

    private static OrganizationParticipant member() {
        return new DefaultOrganizationParticipant("member-" + suffix(), TEST_ORG_ID,
                                                  Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY,
                                                         ParticipantConstants.PARTICIPANT_TYPE_USER),
                                                  List.of("ADMIN"));
    }
}
