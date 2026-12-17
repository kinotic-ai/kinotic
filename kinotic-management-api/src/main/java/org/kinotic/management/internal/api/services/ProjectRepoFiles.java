package org.kinotic.management.internal.api.services;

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
     * @return the files of the project's repository
     */
    Future<RepoTree> findFiles(Project project);

    /**
     * @param path the file's path from the repository's root
     * @return the file's content as text, or null when the repository has no file at the path
     * @throws IllegalArgumentException when the path resolves outside the repository's root
     */
    Future<String> findFile(Project project, String path);

    /**
     * Commits the files to the project's repository in one commit on top of its default branch, which deploys the
     * project. A file that exists keeps its mode, and deleting a file the repository does not hold changes nothing.
     *
     * @return the new commit's SHA
     * @throws IllegalArgumentException when a file's path resolves outside the repository's root
     */
    Future<String> commitFiles(Project project, String message, List<RepoFile> files);

}
