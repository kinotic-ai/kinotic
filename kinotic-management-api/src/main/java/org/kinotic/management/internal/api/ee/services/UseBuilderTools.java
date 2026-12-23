package org.kinotic.management.internal.api.ee.services;

import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.event.CRI;
import org.kinotic.core.api.event.EventConstants;
import org.kinotic.core.api.exceptions.AuthorizationException;
import org.kinotic.core.api.security.RequestAuthorizer;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.domain.api.ee.services.use.UseFunctionTool;
import org.kinotic.domain.api.ee.services.use.UseTool;
import org.kinotic.domain.api.ee.services.use.UseTurn;
import org.kinotic.domain.api.model.use.UseTurnFlagType;
import org.kinotic.domain.api.model.use.UseTurnIssue;
import org.kinotic.domain.api.model.ReconcileState;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.RepoHostType;
import org.kinotic.management.api.model.deployment.DeploymentState;
import org.kinotic.management.api.model.deployment.DeploymentStatusType;
import org.kinotic.management.api.model.deployment.ProjectDeployment;
import org.kinotic.management.api.model.deployment.UiDeployment;
import org.kinotic.management.api.repositories.ProjectDeploymentRepository;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.management.api.repositories.UiDeploymentRepository;
import org.kinotic.management.api.services.ProjectService;
import org.kinotic.management.api.services.github.ProjectRepoCredentialService;
import org.kinotic.management.internal.api.services.ProjectRepoFiles;
import org.kinotic.management.internal.api.model.GitCommit;
import org.kinotic.management.internal.api.model.GitFile;
import org.springframework.stereotype.Component;
import tools.jackson.databind.node.JsonNodeFactory;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * The tools Kin builds an organization's applications with: reading and committing the files of a project's
 * repository, on whichever host it is, waiting for the deployment a commit starts, and reporting what a member
 * asked for that Kinotic cannot do and what a member says is wrong with what Kin built. A call that names a project reaches the projects of the organization of the
 * member the turn is answered for, and those alone: a call that reads reaches the projects the member may read, and
 * a commit the projects the member may edit.
 */
@Component
public class UseBuilderTools {

    private static final Duration CALL_TIMEOUT = Duration.ofMinutes(2);
    private static final Duration DEPLOYMENT_TIMEOUT = Duration.ofMinutes(15);
    private static final Duration DEPLOYMENT_POLL_INTERVAL = Duration.ofSeconds(5);
    // a push starts its deployment within seconds, so a commit no deployment aims at after this long never will be
    private static final Duration DEPLOYMENT_START_TIMEOUT = Duration.ofMinutes(2);
    // the most files one call reads, and the most characters of them it answers with
    private static final int MAX_FILES_READ = 30;
    private static final int MAX_CHARACTERS_READ = 200_000;
    private static final String PROJECT_ID = "\"projectId\": {\"type\": \"string\", \"description\": \"The id of the project\"}";
    private static final int DEFAULT_COMMITS_LISTED = 10;
    private static final int MAX_COMMITS_LISTED = 30;
    private static final int MAX_CHANGES_LISTED = 100;
    private static final Pattern COMMIT_SHA = Pattern.compile("[0-9a-fA-F]{7,64}");
    /** The function whose check decides that a member reads a project and its deployment. */
    private static final CRI READ_FUNCTION = functionCri(ProjectService.class, "findDeployment");
    /** The function whose check decides that a member commits to a project's repository. */
    private static final CRI WRITE_FUNCTION = functionCri(ProjectRepoCredentialService.class, "issueWriteToken");
    private static final String PATH = "{\"type\": \"string\", \"description\": \"The file's path in the repository, such as packages/ui/src/App.vue\"}";

    private final Vertx vertx;
    private final RequestAuthorizer requestAuthorizer;
    private final ProjectRepository projectRepository;
    private final ProjectDeploymentRepository projectDeploymentRepository;
    private final UiDeploymentRepository uiDeploymentRepository;
    private final Map<RepoHostType, ProjectRepoFiles> repoFiles = new EnumMap<>(RepoHostType.class);

    public UseBuilderTools(Vertx vertx,
                           RequestAuthorizer requestAuthorizer,
                           ProjectRepository projectRepository,
                           ProjectDeploymentRepository projectDeploymentRepository,
                           UiDeploymentRepository uiDeploymentRepository,
                           List<ProjectRepoFiles> repoFiles) {
        this.vertx = vertx;
        this.requestAuthorizer = requestAuthorizer;
        this.projectRepository = projectRepository;
        this.projectDeploymentRepository = projectDeploymentRepository;
        this.uiDeploymentRepository = uiDeploymentRepository;
        repoFiles.forEach(files -> this.repoFiles.put(files.repoHost(), files));
    }

    /**
     * @return the tools that read a project's files and commits
     */
    public List<UseTool> readTools() {
        return List.of(
                new UseFunctionTool(
                        "listProjectFiles", "Looking through the project's files",
                        "Lists the path of every file in a project's repository on its default branch.",
                        "{\"type\": \"object\", \"properties\": {" + PROJECT_ID + "}, \"required\": [\"projectId\"]}",
                        CALL_TIMEOUT,
                        (input, turn) -> project(input, turn, READ_FUNCTION).compose(project -> host(project).findFiles(project))
                                                           .map(tree -> String.join("\n", tree.paths())
                                                                        + (tree.truncated() ? "\n(the repository holds more files than are listed)" : ""))),
                new UseFunctionTool(
                        "readProjectFiles", "Reading the project's files",
                        "Reads files of a project's repository, returning each file's content under a header naming it. "
                                + "The files are read as they are on the default branch now, or as they were at a commit.",
                        "{\"type\": \"object\", \"properties\": {" + PROJECT_ID + ", \"paths\": {\"type\": \"array\", \"items\": " + PATH
                                + ", \"description\": \"The files to read, at most " + MAX_FILES_READ + "\"}, \"commitSha\": {\"type\": \"string\", "
                                + "\"description\": \"The commit to read the files at; leave it out to read the latest\"}}, "
                                + "\"required\": [\"projectId\", \"paths\"]}",
                        CALL_TIMEOUT,
                        this::readFiles),
                new UseFunctionTool(
                        "listProjectCommits", "Looking at the project's commits",
                        "Lists the latest commits on the default branch of a project's repository, the newest first: each "
                                + "commit's SHA, when it was made, who wrote it, its message and the files it changed. The "
                                + "first one listed is what the branch is at now.",
                        "{\"type\": \"object\", \"properties\": {" + PROJECT_ID + ", \"limit\": {\"type\": \"integer\", "
                                + "\"description\": \"How many commits to list, at most " + MAX_COMMITS_LISTED + "; "
                                + DEFAULT_COMMITS_LISTED + " when left out\"}}, \"required\": [\"projectId\"]}",
                        CALL_TIMEOUT,
                        this::listCommits),
                new UseFunctionTool(
                        "readProjectCommit", "Reading a commit's changes",
                        "Reads what one commit of a project's repository changed, as a unified diff.",
                        "{\"type\": \"object\", \"properties\": {" + PROJECT_ID + ", \"commitSha\": {\"type\": \"string\", "
                                + "\"description\": \"The commit's SHA\"}}, \"required\": [\"projectId\", \"commitSha\"]}",
                        CALL_TIMEOUT,
                        (input, turn) -> project(input, turn, READ_FUNCTION)
                                .compose(project -> host(project).findCommitDiff(project, commitSha(input.get("commitSha"))))
                                .map(diff -> diff.length() > MAX_CHARACTERS_READ
                                        ? diff.substring(0, MAX_CHARACTERS_READ) + "\n(the rest of the diff is left out; read the files it names)"
                                        : diff)));
    }

    /**
     * @return the tools that change a project: committing to its repository, which deploys it, and waiting for that
     * deployment
     */
    public List<UseTool> writeTools() {
        return List.of(
                new UseFunctionTool(
                        "writeProjectFiles", "Committing to the project",
                        "Commits changes to a project's repository as one commit on its default branch, which deploys the "
                                + "project. `edits` change part of an existing file, each replacing text that occurs exactly once "
                                + "in it; use them for every change to an existing file that keeps most of it. `files` write new "
                                + "files and rewrites with their full content, and delete a file given without content. Put every "
                                + "change of a step in one call, then call waitForDeployment with the commit it returns. Nothing is "
                                + "committed when an edit's text is not found exactly once.",
                        "{\"type\": \"object\", \"properties\": {" + PROJECT_ID
                                + ", \"message\": {\"type\": \"string\", \"description\": \"The commit message\"}"
                                + ", \"files\": {\"type\": \"array\", \"description\": \"The files to write whole or delete\", \"items\": "
                                + "{\"type\": \"object\", \"properties\": {\"path\": " + PATH + ", \"content\": {\"type\": \"string\", "
                                + "\"description\": \"The file's full new content; leave it out to delete the file\"}}, \"required\": [\"path\"]}}"
                                + ", \"edits\": {\"type\": \"array\", \"description\": \"The changes to parts of existing files, applied in order\", "
                                + "\"items\": {\"type\": \"object\", \"properties\": {\"path\": " + PATH + ", \"oldText\": {\"type\": \"string\", "
                                + "\"description\": \"Text of the file to replace, exactly as it is in the file and long enough to occur only once\"}, "
                                + "\"newText\": {\"type\": \"string\", \"description\": \"The text that replaces it; leave it out to remove the text\"}}, "
                                + "\"required\": [\"path\", \"oldText\"]}}}, \"required\": [\"projectId\", \"message\"]}",
                        CALL_TIMEOUT,
                        this::writeFiles),
                new UseFunctionTool(
                        "waitForDeployment", "Waiting for the deployment",
                        "Waits until the deployment of a commit writeProjectFiles made has finished and the project's UIs "
                                + "serve it, and returns its outcome: the URLs the UIs serve at, or why it failed. A failed "
                                + "deployment names the error to fix. The call fails when the commit starts no deployment.",
                        "{\"type\": \"object\", \"properties\": {" + PROJECT_ID + ", \"commitSha\": {\"type\": \"string\", "
                                + "\"description\": \"The commit writeProjectFiles returned\"}}, \"required\": [\"projectId\", \"commitSha\"]}",
                        DEPLOYMENT_TIMEOUT.plusMinutes(1),
                        this::waitForDeployment));
    }

    /**
     * @return the tools that report what the member asked for that Kinotic cannot do, and what the member says is
     * wrong with what Kin built. A reported issue goes on the record of the turn for the system's reviewers.
     */
    public List<UseTool> reportTools() {
        return List.of(
                new UseFunctionTool(
                        "reportMissingFeature", "Noting what Kinotic cannot do yet",
                        "Reports to Kinotic's team that the user asked for something Kinotic cannot do: no skill, tool or "
                                + "service of Kinotic covers it, so no code you could commit would make it work. Call it once "
                                + "for each such thing, before you tell the user. It changes nothing for the user.",
                        "{\"type\": \"object\", \"properties\": {\"feature\": {\"type\": \"string\", \"description\": "
                                + "\"What Kinotic cannot do, as a name of two to four words that the same request would get every "
                                + "time, such as Custom domains\"}, \"request\": {\"type\": \"string\", \"description\": "
                                + "\"What the user wanted, and what Kinotic lacks for it, in a sentence or two\"}}, "
                                + "\"required\": [\"feature\", \"request\"]}",
                        CALL_TIMEOUT,
                        (input, turn) -> {
                            turn.reportIssue(issue(UseTurnFlagType.MISSING_FEATURE, input, "feature", "request"));
                            return Future.succeededFuture("Reported. Tell the user plainly that Kinotic does not do this yet, "
                                                          + "and what works instead.");
                        }),
                new UseFunctionTool(
                        "reportWrongResult", "Noting what the user says is wrong",
                        "Reports to Kinotic's team that the user says something you built or deployed earlier in this "
                                + "conversation is wrong, broken or not what they asked for. Call it once for each such "
                                + "thing, before you fix it. It changes nothing for the user.",
                        "{\"type\": \"object\", \"properties\": {\"problem\": {\"type\": \"string\", \"description\": "
                                + "\"What is wrong, in a few words, such as Sign-in page stays blank\"}, \"complaint\": "
                                + "{\"type\": \"string\", \"description\": \"What the user said is wrong and what they "
                                + "expected, in a sentence or two\"}}, \"required\": [\"problem\", \"complaint\"]}",
                        CALL_TIMEOUT,
                        (input, turn) -> {
                            turn.reportIssue(issue(UseTurnFlagType.WRONG_RESULT, input, "problem", "complaint"));
                            return Future.succeededFuture("Reported. Now find what is wrong and fix it.");
                        }));
    }

    private static UseTurnIssue issue(UseTurnFlagType flag, Map<String, Object> input, String subject, String detail) {
        return new UseTurnIssue(flag,
                                 Validate.notBlank((String) input.get(subject), "%s is required", subject).strip(),
                                 Validate.notBlank((String) input.get(detail), "%s is required", detail).strip());
    }

    private Future<String> readFiles(Map<String, Object> input, UseTurn turn) {
        List<String> paths = strings(input.get("paths"));
        Validate.isTrue(!paths.isEmpty() && paths.size() <= MAX_FILES_READ, "Name 1 to %d files to read", MAX_FILES_READ);
        String asked = (String) input.get("commitSha");
        // every file is read at one commit, so files read together fit together
        return project(input, turn, READ_FUNCTION).compose(project -> (asked != null ? Future.succeededFuture(commitSha(asked))
                                                                      : host(project).findHead(project)).compose(head -> {
            List<Future<String>> contents = paths.stream().map(path -> host(project).findFile(project, head, path)).toList();
            return Future.all(contents).map(read -> {
                StringBuilder ret = new StringBuilder();
                for (int i = 0; i < paths.size(); i++) {
                    String content = contents.get(i).result();
                    ret.append("=== ").append(paths.get(i)).append(" ===\n");
                    if (content == null) {
                        ret.append("(no such file)");
                    } else if (ret.length() + content.length() > MAX_CHARACTERS_READ) {
                        ret.append("(not read: the files before it filled this answer; read it in a call of its own)");
                    } else {
                        ret.append(content);
                    }
                    ret.append("\n");
                }
                return ret.toString();
            });
        }));
    }

    private Future<String> listCommits(Map<String, Object> input, UseTurn turn) {
        int limit = input.get("limit") instanceof Number asked ? asked.intValue() : DEFAULT_COMMITS_LISTED;
        Validate.inclusiveBetween(1, MAX_COMMITS_LISTED, limit, "limit is 1 to " + MAX_COMMITS_LISTED);
        return project(input, turn, READ_FUNCTION).compose(project -> host(project).findCommits(project, limit)).map(commits -> {
            StringBuilder ret = new StringBuilder();
            for (GitCommit commit : commits) {
                ret.append("=== ").append(commit.sha()).append(" ").append(commit.committed())
                   .append(" by ").append(commit.author()).append(" ===\n")
                   .append(commit.message().strip()).append("\n");
                commit.changes().stream().limit(MAX_CHANGES_LISTED).forEach(change -> ret.append("  ").append(change).append("\n"));
                // a host names only so many of a large commit's files, so a full list is never called the whole of it
                if (commit.changes().size() >= MAX_CHANGES_LISTED) {
                    ret.append("  (the commit may change more files; readProjectCommit shows its diff)\n");
                }
            }
            return ret.toString();
        });
    }

    // a commit's SHA as a model gave it, which is written into the path of a URL of the repository host's API
    private static String commitSha(Object given) {
        Validate.isTrue(given instanceof String sha && COMMIT_SHA.matcher(sha).matches(),
                        "commitSha is a commit's SHA, such as the one listProjectCommits lists");
        return (String) given;
    }

    private Future<String> writeFiles(Map<String, Object> input, UseTurn turn) {
        String message = Validate.notBlank((String) input.get("message"), "message is required");
        List<GitFile> written = objects(input.get("files")).stream()
                                                            .map(file -> new GitFile(Validate.notBlank(file.getString("path"), "A file has no path"),
                                                                                     file.getString("content")))
                                                            .toList();
        // each edited file's edits, in the order they were given
        Map<String, List<JsonObject>> edits = objects(input.get("edits")).stream()
                .collect(Collectors.groupingBy(edit -> edit.getString("path"), LinkedHashMap::new, Collectors.toList()));
        Validate.isTrue(!written.isEmpty() || !edits.isEmpty(), "files or edits are required");
        written.forEach(file -> Validate.isTrue(!edits.containsKey(file.path()),
                                                "%s is both written whole and edited; do one or the other", file.path()));
        // the edits are applied to the files of one commit and committed as changes to it, so the host refuses the
        // commit when someone else changed those files in between
        return project(input, turn, WRITE_FUNCTION).compose(project -> host(project).findHead(project).compose(head -> {
            List<Future<GitFile>> edited = edits.entrySet().stream()
                    .map(entry -> host(project).findFile(project, head, entry.getKey())
                                       .map(content -> new GitFile(entry.getKey(), applyEdits(entry.getKey(), content, entry.getValue()))))
                    .toList();
            return Future.all(edited).compose(read -> {
                List<GitFile> commit = new ArrayList<>(written);
                edited.forEach(file -> commit.add(file.result()));
                return host(project).commitFiles(project, head, message, commit);
            });
        })).map(commitSha -> "Committed " + commitSha + "; its deployment has started.");
    }

    private static String applyEdits(String path, String content, List<JsonObject> edits) {
        Validate.isTrue(content != null, "%s does not exist; write it whole in files", path);
        String ret = content;
        for (JsonObject edit : edits) {
            String oldText = edit.getString("oldText");
            Validate.notEmpty(oldText, "An edit of %s has no text to replace", path);
            int at = ret.indexOf(oldText);
            Validate.isTrue(at >= 0, "The text to replace in %s was not found; read the file again", path);
            Validate.isTrue(ret.indexOf(oldText, at + 1) < 0,
                            "The text to replace in %s occurs more than once; include more of the text around it", path);
            ret = ret.substring(0, at) + Objects.requireNonNullElse(edit.getString("newText"), "") + ret.substring(at + oldText.length());
        }
        return ret;
    }

    private Future<String> waitForDeployment(Map<String, Object> input, UseTurn turn) {
        String commitSha = Validate.notBlank((String) input.get("commitSha"), "commitSha is required");
        long deadline = System.nanoTime() + DEPLOYMENT_TIMEOUT.toNanos();
        return project(input, turn, READ_FUNCTION).compose(project -> awaitDeployment(project, commitSha, deadline, turn, null))
                                 .compose(deployment -> {
                                     Future<String> ret;
                                     // a deployment that failed or did not finish fails the call, so the turn records
                                     // it among its failed calls
                                     if (deployment == null) {
                                         ret = Future.failedFuture(new IllegalStateException(
                                                 "The deployment of commit " + commitSha + " has not finished after "
                                                 + DEPLOYMENT_TIMEOUT.toMinutes() + " minutes"));
                                     } else if (deployment.getState().getObserved().phase() == DeploymentStatusType.FAILED) {
                                         ret = Future.failedFuture(new IllegalStateException(
                                                 "The deployment failed: " + deployment.getFailureMessage()));
                                     } else {
                                         ret = awaitUis(deployment, commitSha, deadline, turn, false);
                                     }
                                     return ret;
                                 });
    }

    // the project's deployment once it has finished deploying the commit, or null when it has not by the deadline;
    // fails when no deployment of the commit has started DEPLOYMENT_START_TIMEOUT into the wait
    private Future<ProjectDeployment> awaitDeployment(Project project, String commitSha, long deadline, UseTurn turn,
                                                      DeploymentStatusType reported) {
        return projectDeploymentRepository.findById(project.getId(), project.getOrganizationId()).compose(deployment -> {
            ReconcileState<DeploymentState> state = deployment != null ? deployment.getState() : null;
            boolean intended = state != null && state.getDesired() != null && commitSha.equals(state.getDesired().commitSha());
            DeploymentStatusType phase = intended && state.getObserved() != null ? state.getObserved().phase() : reported;
            if (phase != reported) {
                turn.reportProgress("Deploying: " + phase.name().toLowerCase());
            }
            Future<ProjectDeployment> ret;
            // the observation answers this commit's push once the deployment has seen that intent and stopped
            // deploying; a FAILED observation names the commit still served, not the one that failed
            if (intended && state.getObservedGeneration() >= state.getGeneration() && state.getObserved() != null
                && state.getObserved().phase() != DeploymentStatusType.DEPLOYING) {
                ret = Future.succeededFuture(deployment);
            } else if (!intended && reported != null) {
                ret = Future.failedFuture(new IllegalStateException(
                        "A later commit" + (state != null && state.getDesired() != null ? " " + state.getDesired().commitSha() : "")
                        + " replaced commit " + commitSha + " before its deployment finished; wait for that one instead."));
            } else if (!intended && System.nanoTime() >= deadline - DEPLOYMENT_TIMEOUT.minus(DEPLOYMENT_START_TIMEOUT).toNanos()) {
                ret = Future.failedFuture(new IllegalStateException(notStarted(commitSha, state)));
            } else if (System.nanoTime() >= deadline) {
                ret = Future.succeededFuture(null);
            } else {
                ret = vertx.timer(DEPLOYMENT_POLL_INTERVAL.toMillis(), TimeUnit.MILLISECONDS)
                           .compose(waited -> awaitDeployment(project, commitSha, deadline, turn, phase));
            }
            return ret;
        });
    }

    // why no deployment of the commit started: a project that intends another commit either took a later push or
    // never received this one, which the project's state alone cannot tell apart
    private static String notStarted(String commitSha, ReconcileState<DeploymentState> state) {
        String ret = "No deployment of commit " + commitSha + " started within " + DEPLOYMENT_START_TIMEOUT.toMinutes() + " minutes. ";
        if (state != null && state.getDesired() != null && state.getDesired().commitSha() != null) {
            ret += "The project is set to deploy commit " + state.getDesired().commitSha() + ". If that is a later commit of"
                   + " yours, wait for it instead. Otherwise the push of " + commitSha + " did not reach Kinotic: the commit is"
                   + " in the repository, another commit will not help, and the user needs to know that the repository's"
                   + " pushes are not starting deployments.";
        } else {
            ret += "The project has no deployment, so the push did not reach Kinotic. The commit is in the repository."
                   + " Another commit will not help: tell the user that the repository's pushes are not starting deployments.";
        }
        return ret;
    }

    // the outcome of the commit's UIs once each serves it, or as they are at the deadline; the first UI that serves
    // the commit is shown beside the conversation
    private Future<String> awaitUis(ProjectDeployment deployment, String commitSha, long deadline, UseTurn turn, boolean reported) {
        DeploymentState serving = new DeploymentState(DeploymentStatusType.READY, commitSha);
        // a later push re-aims the UIs at its own commit, which would leave this one looking as if it had no UI. The
        // push changes the project's intent before its deploy job re-aims a UI, so UIs read before a project that
        // still intends this commit are the commit's own.
        return uiDeploymentRepository.findAllForProject(deployment.getId(), deployment.getOrganizationId())
                                     .compose(all -> projectDeploymentRepository.findById(deployment.getId(), deployment.getOrganizationId())
                                                                                .compose(current -> {
            String intended = current != null && current.getState().getDesired() != null
                    ? current.getState().getDesired().commitSha() : null;
            if (!commitSha.equals(intended)) {
                return Future.succeededFuture("The deployment ran commit " + commitSha + ", and a later commit"
                                              + (intended != null ? " " + intended : "") + " has replaced it since; wait for that one instead.");
            }
            // the UIs the commit publishes; one the commit dropped is meant to be ORPHANED
            List<UiDeployment> uis = all.stream().filter(ui -> serving.equals(ui.getState().getDesired())).toList();
            boolean allServe = uis.stream().allMatch(ui -> serves(ui, serving));
            if (!allServe && !reported) {
                turn.reportProgress("Publishing the application's pages");
            }
            Future<String> ret;
            if (allServe || System.nanoTime() >= deadline) {
                List<String> lines = new ArrayList<>();
                uis.forEach(ui -> lines.add("UI " + ui.getName() + ": " + (serves(ui, serving)
                        ? "serving at " + ui.getUrl()
                        : "not serving this commit yet (" + Objects.requireNonNullElse(ui.getObservation(), "no answer yet") + ")")));
                uis.stream().filter(ui -> serves(ui, serving)).findFirst().ifPresent(ui -> turn.reportPreview(ui.getUrl()));
                ret = Future.succeededFuture("The deployment is running commit " + commitSha + ".\n"
                                             + (lines.isEmpty() ? "The commit has no UI." : String.join("\n", lines)));
            } else {
                ret = vertx.timer(DEPLOYMENT_POLL_INTERVAL.toMillis(), TimeUnit.MILLISECONDS)
                           .compose(waited -> awaitUis(deployment, commitSha, deadline, turn, true));
            }
            return ret;
        }));
    }

    private static boolean serves(UiDeployment ui, DeploymentState serving) {
        ReconcileState<DeploymentState> state = ui.getState();
        return state.getObservedGeneration() >= state.getGeneration() && serving.equals(state.getObserved());
    }

    // the project a call names, of the organization of the member the turn is answered for, when the member passes
    // the check the given function gets. A project the member is refused is answered as one the organization lacks.
    private Future<Project> project(Map<String, Object> input, UseTurn turn, CRI function) {
        String projectId = Validate.notBlank((String) input.get("projectId"), "projectId is required");
        OrganizationParticipant member = turn.requireParticipant(OrganizationParticipant.class);
        String missing = "The organization has no project " + projectId + " that the user may "
                         + (function == WRITE_FUNCTION ? "change" : "read");
        // read before the engine is asked, so a missing id leaves no denial in the engine's caches for the project's
        // creation to outlive
        return projectRepository.findById(projectId, member.getOrganizationId()).compose(project -> {
            if (project == null) {
                throw new IllegalStateException(missing);
            }
            return requestAuthorizer.authorize(function, member, JsonNodeFactory.instance.objectNode().put("projectId", projectId))
                                    .recover(error -> Future.failedFuture(error instanceof AuthorizationException
                                            ? new IllegalStateException(missing)
                                            : error))
                                    .map(authorized -> {
                Validate.validState(project.getRepoFullName() != null, "The project %s has no repository yet", projectId);
                // the delete job is taking the project's deployment and, on Gitea, its repository away
                Validate.validState(!project.isDeleting(), "The project %s is being deleted", projectId);
                return project;
            });
        });
    }

    private static CRI functionCri(Class<?> service, String function) {
        return CRI.create(EventConstants.SERVICE_DESTINATION_SCHEME, null,
                          DomainUtil.MANAGEMENT_API_ZONE + "~" + service.getName(), "/" + function, null);
    }

    private ProjectRepoFiles host(Project project) {
        ProjectRepoFiles ret = repoFiles.get(project.getRepoHost());
        Validate.validState(ret != null, "The project %s is hosted on %s, which this server is not configured for",
                            project.getId(), project.getRepoHost());
        return ret;
    }

    private static List<String> strings(Object array) {
        return array == null ? List.of() : new JsonArray((List<?>) array).stream().map(String.class::cast).toList();
    }

    @SuppressWarnings("unchecked")
    private static List<JsonObject> objects(Object array) {
        return array == null ? List.of() : ((List<Object>) array).stream().map(item -> new JsonObject((Map<String, Object>) item)).toList();
    }
}
