package org.kinotic.test.tests.core.application;

import io.vertx.core.Future;
import org.junit.jupiter.api.Test;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.domain.api.model.security.participant.DefaultOrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.model.use.UseConversation;
import org.kinotic.domain.api.model.use.UseEvent;
import org.kinotic.domain.api.model.use.UseEventType;
import org.kinotic.management.api.services.OrganizationUseService;
import org.kinotic.test.support.kinotic.UseChatTestBase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies the limit on the turns a server runs at once: a message sent while the server is at the limit is refused
 * and left out of the conversation and of the sender's daily count, and is answered once a turn has ended.
 */
@SpringBootTest(properties = {"kinotic.domain.use.maxRunningTurns=1",
                              "kinotic.domain.use.memberDailyMessageLimit=1"})
public class UseMaxRunningTurnsTests extends UseChatTestBase {

    private static final String HELD = "Which orders are held at customs?";
    private static final String REFUSED = "Which orders are late?";

    @Autowired
    private OrganizationUseService useService;

    @Test
    public void aMessageOverTheLimitIsRefusedUntilATurnEnds() throws Exception {
        OrganizationParticipant first = member();
        UseConversation firstConversation = await(runAs(first, useService::createConversation));
        OrganizationParticipant second = member();
        UseConversation secondConversation = await(runAs(second, useService::createConversation));

        Future<Runnable> asked = modelWaits(HELD);
        CompletableFuture<List<UseEvent>> running = await(runAs(first, () -> Future.succeededFuture(
                useService.chat(firstConversation.getId(), HELD).collectList().toFuture())));
        Runnable answer = await(asked);

        List<UseEvent> refused = turn(second, () -> useService.chat(secondConversation.getId(), REFUSED));
        assertEquals(List.of(UseEventType.ERROR), refused.stream().map(UseEvent::getType).toList(), describe(refused));
        assertTrue(refused.getFirst().getText().contains("try again"), describe(refused));
        assertTrue(await(runAs(second, () -> useService.findConversation(secondConversation.getId()))).getMessages().isEmpty());

        answer.run();
        List<UseEvent> answered = running.get(60, TimeUnit.SECONDS);
        assertTrue(answered.stream().allMatch(event -> event.getType() == UseEventType.TEXT), describe(answered));

        // the daily limit of one message is still unused, and the conversation is free for the message to be sent again
        List<UseEvent> retried = turn(second, () -> useService.chat(secondConversation.getId(), REFUSED));
        assertTrue(retried.stream().allMatch(event -> event.getType() == UseEventType.TEXT), describe(retried));
    }

    private static OrganizationParticipant member() {
        return new DefaultOrganizationParticipant("member-" + suffix(), TEST_ORG_ID,
                                                  Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY,
                                                         ParticipantConstants.PARTICIPANT_TYPE_USER),
                                                  List.of("ADMIN"));
    }
}
