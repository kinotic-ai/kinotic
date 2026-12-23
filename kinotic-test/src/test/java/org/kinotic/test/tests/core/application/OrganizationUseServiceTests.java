package org.kinotic.test.tests.core.application;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import org.kinotic.authz.api.model.Resource;
import org.kinotic.authz.api.model.Subject;
import org.kinotic.authz.api.model.SubjectType;
import org.kinotic.domain.api.model.security.identity.OrganizationParticipantIdentity;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.services.ApplicationService;
import org.kinotic.management.api.services.ProjectService;
import org.kinotic.management.api.services.security.PermissionService;
import org.kinotic.domain.api.model.Application;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.core.api.utils.KinoticUtil;
import org.kinotic.domain.api.model.security.participant.DefaultOrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.DefaultSystemParticipant;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.SystemParticipant;
import org.kinotic.domain.api.ee.model.use.UseProblemOccurrence;
import org.kinotic.domain.api.model.use.UseConversationReview;
import org.kinotic.domain.api.model.use.UseReviewedConversation;
import org.kinotic.domain.api.model.use.UseToolFailure;
import org.kinotic.domain.api.model.use.UseTranscriptEntry;
import org.kinotic.domain.api.model.use.UseTranscriptEntryType;
import org.kinotic.domain.api.model.use.UseTurnFlagType;
import org.kinotic.domain.api.model.use.UseTurnRecord;
import org.kinotic.domain.api.model.use.UseTurnIssue;
import org.kinotic.system.api.services.SystemUseReviewService;
import org.kinotic.domain.api.model.use.UseApproval;
import org.kinotic.domain.api.model.use.UseConversation;
import org.kinotic.domain.api.model.use.UseEvent;
import org.kinotic.domain.api.model.use.UseEventType;
import org.kinotic.domain.api.model.use.UseMessage;
import org.kinotic.domain.api.model.use.UseTurnOutcome;
import org.kinotic.domain.api.model.use.UseStep;
import org.kinotic.domain.api.model.use.UseMessageRole;
import org.kinotic.domain.api.model.use.UsePreference;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.management.api.services.AlertService;
import org.kinotic.management.api.services.OrganizationUseService;
import org.kinotic.test.support.kinotic.UseChatTestBase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Duration;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Predicate;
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

    // a message the served model answers by committing to a project the organization does not have
    private static final String CHANGE_CODE = "Turn the title blue";
    private static final String OWN_DOMAIN = "Serve it on my own domain";
    private static final String STILL_BLANK = "The sign-in page is still blank";

    // a message the served model answers by acknowledging an alert, which changes something
    private static final String ACKNOWLEDGE = "Acknowledge the disk alert";

    // a message the served model's first answer to is cut off at its output limit
    private static final String LONG_ANSWER = "Write the whole storefront";

    private static final SystemParticipant REVIEWER = new DefaultSystemParticipant("reviewer", Map.of(), List.of("ADMIN"));

    @Autowired
    private OrganizationUseService useService;

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private SystemUseReviewService reviewService;

    @Autowired
    private ProjectService projectService;

    @Autowired
    private PermissionService permissions;

    @BeforeEach
    public void serveCount() {
        modelCallsTool(COUNT,
                       KinoticUtil.mcpToolName(DomainUtil.MANAGEMENT_API_ZONE + "~" + AlertService.class.getName(),
                                               "countUnacknowledged"),
                       "{\\\"types\\\":[]}");
        modelCallsTool(HOW_TO, "readSkill", "{\\\"skill\\\":\\\"entities-and-persistence\\\"}");
        modelCallsTool(SHOW_CODE, "listProjectFiles", "{\\\"projectId\\\":\\\"no-such-project\\\"}");
        modelCallsTool(CHANGE_CODE, "writeProjectFiles",
                       "{\\\"projectId\\\":\\\"no-such-project\\\",\\\"message\\\":\\\"Blue title\\\","
                       + "\\\"files\\\":[{\\\"path\\\":\\\"a.css\\\",\\\"content\\\":\\\"h1{}\\\"}]}");
        modelCallsTool(OWN_DOMAIN, "reportMissingFeature",
                       "{\\\"feature\\\":\\\"Custom domains\\\",\\\"request\\\":\\\"Serve the application on a domain of their own\\\"}");
        modelCallsTool(STILL_BLANK, "reportWrongResult",
                       "{\\\"problem\\\":\\\"Sign-in page stays blank\\\",\\\"complaint\\\":\\\"The page shows nothing after the fix\\\"}");
        modelCallsTool(ACKNOWLEDGE,
                       KinoticUtil.mcpToolName(DomainUtil.MANAGEMENT_API_ZONE + "~" + AlertService.class.getName(), "acknowledge"),
                       "{\\\"alertId\\\":\\\"no-such-alert\\\"}");
        modelIsCutOff(LONG_ANSWER);
    }

    @Test
    public void aReplyWaitsInTheConversationForTheMembersDecisionAndCarriesOnFromIt() throws Exception {
        OrganizationParticipant member = member();
        UseConversation conversation = await(runAs(member, useService::createConversation));

        List<UseEvent> asked = turn(member, () -> useService.chat(conversation.getId(), ACKNOWLEDGE));

        // the turn ends at the action, which is not taken
        assertEquals(UseEventType.APPROVAL_REQUIRED, asked.getLast().getType(), describe(asked));
        UseApproval approval = asked.getLast().getApproval();
        assertNull(toolAnswerCompletion());
        UseMessage waiting = await(runAs(member, () -> useService.findConversation(conversation.getId()))).getMessages().getLast();
        assertEquals(UseTurnOutcome.AWAITING_APPROVAL, waiting.getOutcome());
        assertEquals(approval.getId(), waiting.getApproval().getId());

        List<UseEvent> unknown = turn(member, () -> useService.decideApproval(conversation.getId(), "another-approval", true));
        assertEquals(UseEventType.ERROR, unknown.getLast().getType(), describe(unknown));

        List<UseEvent> declined = turn(member, () -> useService.decideApproval(conversation.getId(), approval.getId(), false));

        // the model is told of the decision and answers, and the reply that waited is the one that carries on
        assertEquals(REPLY, declined.stream().filter(event -> event.getType() == UseEventType.TEXT)
                                    .map(UseEvent::getText).collect(Collectors.joining()), describe(declined));
        assertTrue(toolAnswerCompletion().contains("The user declined this action"), toolAnswerCompletion());
        UseConversation stored = await(runAs(member, () -> useService.findConversation(conversation.getId())));
        assertEquals(List.of(UseMessageRole.USER, UseMessageRole.ASSISTANT),
                     stored.getMessages().stream().map(UseMessage::getRole).toList());
        UseMessage carriedOn = stored.getMessages().getLast();
        assertEquals(REPLY, carriedOn.getText());
        assertEquals(UseTurnOutcome.ANSWERED, carriedOn.getOutcome());
        assertNull(carriedOn.getApproval());
        assertEquals(1, carriedOn.getSteps().size());

        // a decision is taken once
        List<UseEvent> again = turn(member, () -> useService.decideApproval(conversation.getId(), approval.getId(), true));
        assertEquals(UseEventType.ERROR, again.getLast().getType(), describe(again));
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
                    || toolAnswerCompletion().contains("The call did not answer within"), toolAnswerCompletion());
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
    public void kinReadsTheProjectsItsMemberReadsAndChangesTheOnesTheMemberEdits() throws Exception {
        Application application = new Application("kin-app-" + suffix(), "An application Kin builds");
        application.setOrganizationId(TEST_ORG_ID);
        String applicationId = await(runAsOrganization(() -> applicationService.createSync(application))).getId();
        Project project = new Project();
        project.setName("kin-project-" + suffix());
        project.setOrganizationId(TEST_ORG_ID);
        project.setApplicationId(applicationId);
        String projectId = await(runAsOrganization(() -> projectService.createProjectIfNotExist(project))).getId();
        String list = "List the files of " + projectId;
        String change = "Turn the title of " + projectId + " blue";
        modelCallsTool(list, "listProjectFiles", "{\\\"projectId\\\":\\\"" + projectId + "\\\"}");
        modelCallsTool(change, "writeProjectFiles",
                       "{\\\"projectId\\\":\\\"" + projectId + "\\\",\\\"message\\\":\\\"Blue title\\\","
                       + "\\\"files\\\":[{\\\"path\\\":\\\"a.css\\\",\\\"content\\\":\\\"h1{}\\\"}]}");
        String refusedRead = "The organization has no project " + projectId + " that the user may read";
        String refusedChange = "The organization has no project " + projectId + " that the user may change";

        // a member granted nothing on the project has none of its files listed
        OrganizationParticipant outsider = participant(member(TEST_ORG_ID, "kin-outsider"));
        UseConversation outside = await(runAs(outsider, useService::createConversation));
        turn(outsider, () -> useService.chat(outside.getId(), list));
        assertTrue(toolAnswerCompletion().contains(refusedRead), toolAnswerCompletion());
        assertThrows(ExecutionException.class,
                     () -> await(runAs(outsider, () -> useService.createApplicationConversationIfNotExist(applicationId))));

        // a member who reads the project has Kin read it, and commit nothing to it
        OrganizationParticipant reader = memberGranted(ProjectService.RESOURCE_TYPE + "." + AuthzConstants.VIEWER,
                                                       new Resource(ProjectService.RESOURCE_TYPE, projectId));
        UseConversation reading = await(runAs(reader, useService::createConversation));
        turn(reader, () -> useService.chat(reading.getId(), list));
        assertFalse(toolAnswerCompletion().contains(refusedRead), toolAnswerCompletion());
        // the served model answers by the first message it knows, so the change is asked for in a conversation of its own
        UseConversation building = await(runAs(reader, () -> useService.createApplicationConversationIfNotExist(applicationId)));
        turn(reader, () -> useService.chat(building.getId(), change));
        assertTrue(toolAnswerCompletion().contains(refusedChange), toolAnswerCompletion());

        // a member who edits the project has Kin's commit reach it
        OrganizationParticipant editor = memberGranted(ProjectService.RESOURCE_TYPE + "." + AuthzConstants.EDITOR,
                                                       new Resource(ProjectService.RESOURCE_TYPE, projectId));
        UseConversation editing = await(runAs(editor, () -> useService.createApplicationConversationIfNotExist(applicationId)));
        turn(editor, () -> useService.chat(editing.getId(), change));
        assertFalse(toolAnswerCompletion().contains(refusedChange), toolAnswerCompletion());
    }

    @Test
    public void codeIsChangedInAnApplicationsConversationAlone() throws Exception {
        OrganizationParticipant member = member();
        Application application = new Application("kin-app-" + suffix(), "An application Kin builds");
        application.setOrganizationId(TEST_ORG_ID);
        String applicationId = await(runAsOrganization(() -> applicationService.createSync(application))).getId();
        UseConversation building = await(runAs(member, () -> useService.createApplicationConversationIfNotExist(applicationId)));
        UseConversation asking = await(runAs(member, useService::createConversation));

        List<UseEvent> built = turn(member, () -> useService.chat(building.getId(), CHANGE_CODE));

        // the commit tool ran, and refused a project the organization does not have
        assertTrue(built.stream().noneMatch(event -> event.getType() == UseEventType.ERROR), describe(built));
        assertTrue(toolAnswerCompletion().contains("The organization has no project no-such-project"), toolAnswerCompletion());

        List<UseEvent> asked = turn(member, () -> useService.chat(asking.getId(), CHANGE_CODE));

        assertTrue(asked.stream().noneMatch(event -> event.getType() == UseEventType.ERROR), describe(asked));
        assertTrue(toolAnswerCompletion().contains("There is no tool named writeProjectFiles"), toolAnswerCompletion());
    }

    @Test
    public void anAnswerCutOffAtTheOutputLimitIsCarriedOn() throws Exception {
        OrganizationParticipant member = member();
        UseConversation conversation = await(runAs(member, useService::createConversation));

        List<UseEvent> events = turn(member, () -> useService.chat(conversation.getId(), LONG_ANSWER));

        assertTrue(events.stream().noneMatch(event -> event.getType() == UseEventType.ERROR), describe(events));
        assertTrue(events.stream().filter(event -> event.getType() == UseEventType.TEXT)
                         .map(UseEvent::getText).collect(Collectors.joining()).endsWith(REPLY), describe(events));
        UseConversation stored = await(runAs(member, () -> useService.findConversation(conversation.getId())));
        assertEquals(UseTurnOutcome.ANSWERED, stored.getMessages().getLast().getOutcome());
    }

    @Test
    public void aReplyKeepsItsToolCallsForTheTurnsAfterIt() throws Exception {
        OrganizationParticipant member = member();
        UseConversation conversation = await(runAs(member, useService::createConversation));
        String countTool = KinoticUtil.mcpToolName(DomainUtil.MANAGEMENT_API_ZONE + "~" + AlertService.class.getName(),
                                                   "countUnacknowledged");

        turn(member, () -> useService.chat(conversation.getId(), COUNT));

        UseConversation stored = await(runAs(member, () -> useService.findConversation(conversation.getId())));
        assertEquals(List.of(countTool), stored.getMessages().getLast().getSteps().stream().map(UseStep::getTool).toList());

        turn(member, () -> useService.chat(conversation.getId(), HOW_TO));

        // the second turn's model was sent the first reply with the record of its call
        assertTrue(toolAnswerCompletion().contains("Recorded by Kinotic") && toolAnswerCompletion().contains(countTool),
                   toolAnswerCompletion());
    }

    @Test
    public void aMessageSentAgainAfterItsReplyIsFlagged() throws Exception {
        OrganizationParticipant member = member();
        Application application = new Application("kin-app-" + suffix(), "An application Kin builds");
        application.setOrganizationId(TEST_ORG_ID);
        String applicationId = await(runAsOrganization(() -> applicationService.createSync(application))).getId();
        UseConversation building = await(runAs(member, () -> useService.createApplicationConversationIfNotExist(applicationId)));

        turn(member, () -> useService.chat(building.getId(), OWN_DOMAIN));
        turn(member, () -> useService.chat(building.getId(), OWN_DOMAIN));

        List<UseTurnRecord> turns = eventually(
                () -> await(runAs(REVIEWER, () -> reviewService.readConversation(TEST_ORG_ID, building.getId()))).review().getTurns(),
                found -> found.size() == 2);
        assertFalse(turns.getFirst().getFlags().contains(UseTurnFlagType.RETRIED));
        assertTrue(turns.getLast().getFlags().contains(UseTurnFlagType.RETRIED));
    }

    @Test
    public void aTurnThatReportsWhatKinoticCannotDoIsFlagged() throws Exception {
        OrganizationParticipant member = member();
        Application application = new Application("kin-app-" + suffix(), "An application Kin builds");
        application.setOrganizationId(TEST_ORG_ID);
        String applicationId = await(runAsOrganization(() -> applicationService.createSync(application))).getId();
        UseConversation building = await(runAs(member, () -> useService.createApplicationConversationIfNotExist(applicationId)));

        turn(member, () -> useService.chat(building.getId(), OWN_DOMAIN));

        UseTurnRecord turn = eventually(
                () -> await(runAs(REVIEWER, () -> reviewService.readConversation(TEST_ORG_ID, building.getId()))),
                found -> true).review().getTurns().getFirst();
        UseTurnIssue issue = turn.getIssues().getFirst();
        assertEquals(UseTurnFlagType.MISSING_FEATURE, issue.getFlag());
        assertEquals("Custom domains", issue.getSubject());
        assertEquals("Serve the application on a domain of their own", issue.getDetail());
        assertEquals(List.of(UseTurnFlagType.MISSING_FEATURE), turn.getFlags());

        // the missing feature is a problem of the builds under its name, which no turn gets past
        UseProblemOccurrence occurrence = eventually(
                () -> await(runAs(REVIEWER, () -> reviewService.findProblems(new Date(0)))).stream()
                        .filter(summary -> summary.problem().flag() == UseTurnFlagType.MISSING_FEATURE
                                           && "Custom domains".equals(summary.problem().signature()))
                        .flatMap(summary -> summary.occurrences().stream())
                        .filter(found -> found.conversationId().equals(building.getId()))
                        .findFirst().orElse(null),
                Objects::nonNull);
        assertEquals(0, occurrence.turn());
        assertEquals("Serve the application on a domain of their own", occurrence.detail());
        assertFalse(occurrence.recovered());
    }

    @Test
    public void aTurnThatReportsWhatTheMemberSaysIsWrongIsFlagged() throws Exception {
        OrganizationParticipant member = member();
        Application application = new Application("kin-app-" + suffix(), "An application Kin builds");
        application.setOrganizationId(TEST_ORG_ID);
        String applicationId = await(runAsOrganization(() -> applicationService.createSync(application))).getId();
        UseConversation building = await(runAs(member, () -> useService.createApplicationConversationIfNotExist(applicationId)));

        turn(member, () -> useService.chat(building.getId(), STILL_BLANK));

        UseTurnRecord turn = eventually(
                () -> await(runAs(REVIEWER, () -> reviewService.readConversation(TEST_ORG_ID, building.getId()))),
                found -> true).review().getTurns().getFirst();
        assertEquals(List.of(UseTurnFlagType.WRONG_RESULT), turn.getFlags());
        assertEquals("Sign-in page stays blank", turn.getIssues().getFirst().getSubject());

        // what members say is wrong is one problem of the builds, and each occurrence says what
        UseProblemOccurrence occurrence = eventually(
                () -> await(runAs(REVIEWER, () -> reviewService.findProblems(new Date(0)))).stream()
                        .filter(summary -> summary.problem().flag() == UseTurnFlagType.WRONG_RESULT)
                        .flatMap(summary -> summary.occurrences().stream())
                        .filter(found -> found.conversationId().equals(building.getId()))
                        .findFirst().orElse(null),
                Objects::nonNull);
        assertEquals("Sign-in page stays blank: The page shows nothing after the fix", occurrence.detail());
        assertFalse(occurrence.recovered());
    }

    @Test
    public void aSystemUserReviewsTheConversationsApplicationsAreBuiltIn() throws Exception {
        OrganizationParticipant member = member();
        Application application = new Application("kin-app-" + suffix(), "An application Kin builds");
        application.setOrganizationId(TEST_ORG_ID);
        String applicationId = await(runAsOrganization(() -> applicationService.createSync(application))).getId();
        UseConversation building = await(runAs(member, () -> useService.createApplicationConversationIfNotExist(applicationId)));
        UseConversation asking = await(runAs(member, useService::createConversation));

        turn(member, () -> useService.chat(building.getId(), CHANGE_CODE));
        turn(member, () -> useService.chat(asking.getId(), COUNT));

        // a turn is recorded for review once it has ended, apart from the reply it streamed
        UseReviewedConversation reviewed = eventually(
                () -> await(runAs(REVIEWER, () -> reviewService.readConversation(TEST_ORG_ID, building.getId()))),
                found -> true);
        UseTurnRecord turn = reviewed.review().getTurns().getFirst();
        assertEquals(applicationId, reviewed.review().getApplicationId());
        assertEquals(UseTurnOutcome.ANSWERED, turn.getOutcome());
        assertEquals(0, turn.getMessageIndex());
        assertEquals(1, turn.getReplyIndex());
        assertEquals(1, turn.getToolCalls());
        // the call that committed, and the answer that followed its result
        assertEquals(2, turn.getModelCalls().size());
        assertNotNull(turn.getPromptHash());
        assertNotNull(turn.getSkillsVersion());
        // the commit named a project the organization does not have
        assertEquals(List.of(UseTurnFlagType.TOOL_FAILED), turn.getFlags());
        assertEquals(List.of(UseTurnFlagType.TOOL_FAILED), reviewed.review().getFlags());
        assertEquals(CHANGE_CODE, reviewed.conversation().getMessages().getFirst().getText());
        UseStep step = reviewed.conversation().getMessages().getLast().getSteps().getFirst();
        assertTrue(step.isFailed());
        assertNotNull(step.getStarted());
        UseToolFailure failure = turn.getFailures().getFirst();
        assertEquals("writeProjectFiles", failure.getTool());
        assertTrue(failure.getError().contains("The organization has no project no-such-project"), failure.getError());
        assertFalse(failure.isRecovered());

        // the turn's transcript holds the call with all of its arguments, then what Kin said after it
        List<UseTranscriptEntry> transcript = eventually(
                () -> await(runAs(REVIEWER, () -> reviewService.findTurnTranscript(TEST_ORG_ID, building.getId(), 0))),
                found -> !found.isEmpty());
        assertEquals(List.of(UseTranscriptEntryType.TOOL_CALL, UseTranscriptEntryType.ANSWER),
                     transcript.stream().map(UseTranscriptEntry::getType).toList());
        assertEquals("writeProjectFiles", transcript.getFirst().getTool());
        assertTrue(transcript.getFirst().getInput().contains("h1{}"), transcript.getFirst().getInput());
        assertTrue(transcript.getFirst().isFailed());
        assertEquals("You have three late orders.", transcript.getLast().getText());

        // the failed commit is a problem of the builds, told apart by its tool and what it answered
        UseProblemOccurrence occurrence = eventually(
                () -> await(runAs(REVIEWER, () -> reviewService.findProblems(new Date(0)))).stream()
                        .filter(summary -> "writeProjectFiles".equals(summary.problem().tool())
                                           && "The organization has no project no-such-project that the user may change".equals(summary.problem().signature()))
                        .flatMap(summary -> summary.occurrences().stream())
                        .filter(found -> found.conversationId().equals(building.getId()))
                        .findFirst().orElse(null),
                Objects::nonNull);
        assertEquals(0, occurrence.turn());
        assertFalse(occurrence.recovered());
        assertTrue(occurrence.latestTurn());

        List<String> flagged = eventually(
                () -> await(runAs(REVIEWER, () -> reviewService.findReviews(
                        TEST_ORG_ID, List.of(UseTurnFlagType.STEP_LIMIT, UseTurnFlagType.TOOL_FAILED), Pageable.ofSize(100))))
                        .getContent().stream().map(UseConversationReview::getId).toList(),
                found -> found.contains(building.getId()));
        // a conversation about the organization is no build, and is not there to review
        assertFalse(flagged.contains(asking.getId()));
        assertThrows(ExecutionException.class,
                     () -> await(runAs(REVIEWER, () -> reviewService.readConversation(TEST_ORG_ID, asking.getId()))));

        // the review and the transcript go with the conversation its owner deletes
        await(runAs(member, () -> useService.deleteConversation(building.getId())));
        assertThrows(ExecutionException.class,
                     () -> await(runAs(REVIEWER, () -> reviewService.readConversation(TEST_ORG_ID, building.getId()))));
        assertTrue(await(runAs(REVIEWER, () -> reviewService.findTurnTranscript(TEST_ORG_ID, building.getId(), 0))).isEmpty());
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

    // what the read returns once it succeeds with something ready, tried for as long as a record written after
    // its turn ended and a refresh of its index may take
    private static <T> T eventually(Callable<T> read, Predicate<T> ready) throws Exception {
        long deadline = System.currentTimeMillis() + Duration.ofSeconds(20).toMillis();
        T ret = null;
        Exception failure = null;
        while (ret == null && System.currentTimeMillis() < deadline) {
            try {
                T found = read.call();
                if (ready.test(found)) {
                    ret = found;
                }
            } catch (ExecutionException e) {
                failure = e;
            }
            if (ret == null) {
                Thread.sleep(250);
            }
        }
        if (ret == null) {
            throw new AssertionError("Nothing ready was read in time", failure);
        }
        return ret;
    }

    // a member who administers the test organization, as the founder who builds with Kin does
    private OrganizationParticipant member() throws Exception {
        return memberGranted(AuthzConstants.ORGANIZATION_ADMIN_ROLE, new Resource(AuthzConstants.ORGANIZATION_TYPE, TEST_ORG_ID));
    }

    // a member of the test organization holding the one role on the one resource
    private OrganizationParticipant memberGranted(String roleId, Resource resource) throws Exception {
        OrganizationParticipantIdentity identity = member(TEST_ORG_ID, "kin-member");
        await(runAsOrganization(() -> permissions.grant(new Subject(SubjectType.USER, identity.getId()), roleId, resource)));
        return participant(identity);
    }

    private static OrganizationParticipant participant(OrganizationParticipantIdentity identity) {
        return new DefaultOrganizationParticipant(identity.getId(), TEST_ORG_ID,
                                                  Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY,
                                                         ParticipantConstants.PARTICIPANT_TYPE_USER),
                                                  List.of("ADMIN"));
    }
}
