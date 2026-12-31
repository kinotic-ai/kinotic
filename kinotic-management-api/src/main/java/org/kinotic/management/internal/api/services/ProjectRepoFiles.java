package org.kinotic.management.internal.api.services;

import org.kinotic.management.internal.api.model.GitTree;
import org.kinotic.management.internal.api.model.GitFileChange;
import org.kinotic.management.api.model.git.GitCommit;
import io.vertx.core.Future;
import java.util.List;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.RepoHostType;

/**
 * Reads and commits the files of the repositories of one {@link RepoHostType}, on each repository's default branch.
 * Callers pass a project already loaded for the organization it belongs to, whose repository is provisioned on this
 * host.
 */
public interface ProjectRepoFiles {

    /**
     * The host whose repositories this reads.
     */
    RepoHostType repoHost();

    /**
     * @param commitSha the commit to list the files of
     * @return the files the project's repository holds at the commit
     */
    Future<GitTree> findFiles(Project project, String commitSha);

    /**
     * @return the SHA of the commit the project's default branch is at
     */
    Future<String> findHead(Project project);

    /**
     * @param commitSha the commit to read the file at
     * @param path      the file's path from the repository's root
     * @return the file's content as text, or null when the commit has no file at the path
     * @throws IllegalArgumentException when the path resolves outside the repository's root
     */
    Future<String> findFile(Project project, String commitSha, String path);

    /**
     * @param limit the most commits to return
     * @return the latest commits of the project's default branch, the newest first
     */
    Future<List<GitCommit>> findCommits(Project project, int limit);

    /**
     * @param commitSha a commit of the project's repository
     * @return what the commit changed in its parent, as a unified diff
     */
    Future<String> findCommitDiff(Project project, String commitSha);

    /**
     * Commits the files to the project's default branch in one commit, which deploys the project. The files are
     * taken to change the repository as it was at {@code parentSha}: the commit fails when the branch has since
     * changed a file it writes, and a host may refuse it whenever the branch has moved at all. A file that exists
     * keeps its mode, and deleting a file the repository does not hold changes nothing.
     *
     * @param parentSha the commit the files were read at, from {@link #findHead}
     * @return the new commit's SHA
     * @throws IllegalArgumentException when a file's path resolves outside the repository's root
     * @throws IllegalStateException    when a file to write is a symbolic link
     */
    Future<String> commitFiles(Project project, String parentSha, String message, List<GitFileChange> files);

}
