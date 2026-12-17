package org.kinotic.test.tests.core.application;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import org.kinotic.management.api.services.ApplicationService;
import org.kinotic.domain.api.model.Application;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.core.api.utils.KinoticUtil;
import org.kinotic.domain.api.model.security.participant.DefaultOrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.model.use.UseConversation;
import org.kinotic.domain.api.model.use.UseEvent;
import org.kinotic.domain.api.model.use.UseEventType;
import org.kinotic.domain.api.model.use.UseMessage;
import org.kinotic.domain.api.model.use.UseMessageRole;
import org.kinotic.domain.api.model.use.UsePreference;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.management.api.services.AlertService;
import org.kinotic.management.api.services.OrganizationUseService;
import org.kinotic.test.support.kinotic.UseChatTestBase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies a chat turn of an organization's member with Kin: the turn streams the model's reply and records it in
 * the member's conversation, which names no application, a function the organization's members may call as an MCP
 * tool is run when the model calls it, and a conversation and a preference are their owner's alone.
 */
@SpringBootTest
public class OrganizationUseServiceTests extends UseChatTestBase {

    // a message the served model answers by calling the tool of AlertService.countUnacknowledged
    private static final String COUNT = "How many alerts are waiting on us?";

    // a message the served model answers by reading one of Kinotic's skills
    private static final String HOW_TO = "How do I add an entity to my project?";

    // a message the served model answers by listing the files of a project the organization does not have
    private static final String SHOW_CODE = "What files does my project hold?";

    // a message the served model answers by handing a change to the model that builds
    private static final String CHANGE_CODE = "Turn the title blue";

    // the LLM configuration of the model that builds
    private static final String BUILD_LLM_CONFIGURATION_NAME = "user-specific-experience-build";

    @Autowired
    private OrganizationUseService useService;

    @Autowired
    private ApplicationService applicationService;

    @BeforeEach
    public void serveCount() {
        modelCallsTool(COUNT,
                       KinoticUtil.mcpToolName(DomainUtil.MANAGEMENT_API_ZONE + "~" + AlertService.class.getName(),
                                               "countUnacknowledged"),
                       "{\\\"types\\\":[]}");
        modelCallsTool(HOW_TO, "readSkill", "{\\\"skill\\\":\\\"entities-and-persistence\\\"}");
        modelCallsTool(SHOW_CODE, "listProjectFiles", "{\\\"projectId\\\":\\\"no-such-project\\\"}");
        modelCallsTool(CHANGE_CODE, "build", "{\\\"instructions\\\":\\\"Make the title of project p1 blue\\\"}");
    }

    @Test
    public void kinIsOffered() throws Exception {
        assertTrue(await(runAs(member(), useService::isOffered)));
    }

    @Test
    public void aTurnStreamsTheReplyAndRecordsItInTheConversation() throws Exception {
        OrganizationParticipant member = member();
        UseConversation conversation = await(runAs(member, useService::createConversation));
        assertNull(conversation.getApplicationId());

        List<UseEvent> events = turn(member, () -> useService.chat(conversation.getId(), "Which orders are late?"));

        assertTrue(events.stream().allMatch(event -> event.getType() == UseEventType.TEXT), describe(events));
        assertEquals(REPLY, events.stream().map(UseEvent::getText).collect(Collectors.joining()));
        UseConversation stored = await(runAs(member, () -> useService.findConversation(conversation.getId())));
        assertEquals(List.of(UseMessageRole.USER, UseMessageRole.ASSISTANT),
                     stored.getMessages().stream().map(UseMessage::getRole).toList());
        assertEquals(REPLY, stored.getMessages().getLast().getText());
    }

    @Test
    public void aManagementFunctionTheModelCallsIsRunAsTheMember() throws Exception {
        OrganizationParticipant member = member();
        UseConversation conversation = await(runAs(member, useService::createConversation));

        List<UseEvent> events = turn(member, () -> useService.chat(conversation.getId(), COUNT));

        // counting only reads, so the tool runs with no approval asked for
        assertEquals(UseEventType.PROGRESS, events.getFirst().getType(), describe(events));
        assertTrue(events.stream().noneMatch(event -> event.getType() == UseEventType.ERROR
                                                      || event.getType() == UseEventType.APPROVAL_REQUIRED),
                   describe(events));
        assertEquals(REPLY, events.stream().filter(event -> event.getType() == UseEventType.TEXT)
                                  .map(UseEvent::getText).collect(Collectors.joining()));
        // a call that fails is answered to the model as text, so the answer it was sent tells the two apart
        assertNotNull(toolAnswerCompletion());
        assertFalse(toolAnswerCompletion().contains("The function failed: ")
                    || toolAnswerCompletion().contains("The function did not answer within"), toolAnswerCompletion());
    }

    @Test
    public void kinIsToldOfKinoticsSkillsAndReadsTheOneTheModelAsksFor() throws Exception {
        OrganizationParticipant member = member();
        UseConversation conversation = await(runAs(member, useService::createConversation));

        List<UseEvent> events = turn(member, () -> useService.chat(conversation.getId(), HOW_TO));

        assertEquals(UseEventType.PROGRESS, events.getFirst().getType(), describe(events));
        assertNotNull(toolAnswerCompletion());
        // the prompt lists the skill, and the tool answered with the skill's main file, which names its other files
        assertTrue(toolAnswerCompletion().contains("- entities-and-persistence: "), toolAnswerCompletion());
        assertTrue(toolAnswerCompletion().contains("The skill's other files:"), toolAnswerCompletion());
    }

    @Test
    public void aMemberHasOneConversationAboutAnApplication() throws Exception {
        OrganizationParticipant member = member();
        Application application = new Application("kin-app-" + suffix(), "An application Kin builds");
        application.setOrganizationId(TEST_ORG_ID);
        String applicationId = await(runAsOrganization(() -> applicationService.createSync(application))).getId();

        UseConversation started = await(runAs(member, () -> useService.createApplicationConversationIfNotExist(applicationId)));
        UseConversation found = await(runAs(member, () -> useService.createApplicationConversationIfNotExist(applicationId)));

        assertEquals(applicationId, started.getApplicationId());
        assertEquals(started.getId(), found.getId());
        assertNotEquals(started.getId(),
                        await(runAs(member(), () -> useService.createApplicationConversationIfNotExist(applicationId))).getId());
        assertThrows(ExecutionException.class,
                     () -> await(runAs(member, () -> useService.createApplicationConversationIfNotExist("no-such-application"))));
    }

    @Test
    public void kinReadsTheFilesOfTheOrganizationsProjectsAlone() throws Exception {
        OrganizationParticipant member = member();
        UseConversation conversation = await(runAs(member, useService::createConversation));

        List<UseEvent> events = turn(member, () -> useService.chat(conversation.getId(), SHOW_CODE));

        assertTrue(events.stream().noneMatch(event -> event.getType() == UseEventType.ERROR), describe(events));
        assertNotNull(toolAnswerCompletion());
        assertTrue(toolAnswerCompletion().contains("The organization has no project no-such-project"), toolAnswerCompletion());
    }

    @Test
    public void aChangeIsHandedToTheModelThatBuildsWhenThereIsOne() throws Exception {
        configureModel(BUILD_LLM_CONFIGURATION_NAME);
        try {
            OrganizationParticipant member = member();
            UseConversation conversation = await(runAs(member, useService::createConversation));

            List<UseEvent> events = turn(member, () -> useService.chat(conversation.getId(), CHANGE_CODE));

            assertTrue(events.stream().noneMatch(event -> event.getType() == UseEventType.ERROR), describe(events));
            assertNotNull(toolAnswerCompletion());
            // the model that builds was asked with the instructions alone, and its answer is the tool's
            assertTrue(toolAnswerCompletion().contains(REPLY), toolAnswerCompletion());
            assertFalse(toolAnswerCompletion().contains("The call failed: "), toolAnswerCompletion());
        } finally {
            removeModel(BUILD_LLM_CONFIGURATION_NAME);
        }
    }

    @Test
    public void aConversationAndAPreferenceAreTheirOwnersAlone() throws Exception {
        OrganizationParticipant owner = member();
        OrganizationParticipant other = member();
        UseConversation conversation = await(runAs(owner, useService::createConversation));
        UsePreference preference = await(runAs(owner, () -> useService.savePreference("Name the project in every answer")));

        assertThrows(ExecutionException.class,
                     () -> await(runAs(other, () -> useService.findConversation(conversation.getId()))));
        List<UseEvent> events = turn(other, () -> useService.chat(conversation.getId(), "Which orders are late?"));
        assertEquals(List.of(UseEventType.ERROR), events.stream().map(UseEvent::getType).toList());
        assertTrue(await(runAs(other, () -> useService.findConversations(Pageable.ofSize(10)))).getContent().isEmpty());
        assertTrue(await(runAs(other, useService::findPreferences)).isEmpty());
        assertEquals(List.of(conversation.getId()),
                     await(runAs(owner, () -> useService.findConversations(Pageable.ofSize(10))))
                             .getContent().stream().map(UseConversation::getId).toList());
        assertEquals(List.of(preference.getId()),
                     await(runAs(owner, useService::findPreferences)).stream().map(UsePreference::getId).toList());
    }

    private static OrganizationParticipant member() {
        return new DefaultOrganizationParticipant("member-" + suffix(), TEST_ORG_ID,
                                                  Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY,
                                                         ParticipantConstants.PARTICIPANT_TYPE_USER),
                                                  List.of("ADMIN"));
    }
}
