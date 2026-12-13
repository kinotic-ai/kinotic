package org.kinotic.management.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.management.api.model.repository.RepositoryCommit;
import org.kinotic.management.api.model.repository.RepositoryEntry;
import org.kinotic.management.api.model.repository.RepositoryFile;
import org.kinotic.management.api.model.repository.RepositoryRef;

import java.util.List;

/**
 * Reads the code of the projects of the caller's organization whose repositories are on the system's Gitea server,
 * which publishes no web pages of its own: the branches and tags of a project's repository, its directories and
 * files at any of them, and its commits. Every function fails with an {@link IllegalArgumentException} for a
 * project the caller's organization does not have, and with an {@link IllegalStateException} for a project whose
 * repository is on another host, where that host's own pages show the code.
 */
@Publish
public interface ProjectCodeService {

    /** The size in bytes of the largest file {@link #findFile} gives the text of. */
    long MAX_FILE_SIZE = 1024 * 1024;

    /** The most commits {@link #findCommits} gives in one page. */
    int MAX_COMMIT_PAGE_SIZE = 50;

    /**
     * Lists the branches and tags of a project's repository, the branches first.
     *
     * @param projectId id of the project
     * @return a {@link Future} emitting the refs, none for a repository with no commit
     */
    Future<List<RepositoryRef>> findRefs(String projectId);

    /**
     * Lists the entries of one directory of a project's repository.
     *
     * @param projectId id of the project
     * @param ref       the branch, tag or commit SHA to read the repository at
     * @param path      the directory's path from the root of the repository; null or empty for the root
     * @return a {@link Future} emitting the entries, directories first and each group by name; none when the
     *         repository has no such path at the ref
     * @throws IllegalArgumentException when the path names a file
     */
    Future<List<RepositoryEntry>> findEntries(String projectId, String ref, String path);

    /**
     * Reads one file of a project's repository.
     *
     * @param projectId id of the project
     * @param ref       the branch, tag or commit SHA to read the repository at
     * @param path      the file's path from the root of the repository
     * @return a {@link Future} emitting the file, with its text when it is text of at most {@link #MAX_FILE_SIZE}
     *         bytes, or null when the repository has no such path at the ref
     * @throws IllegalArgumentException when the path names a directory
     */
    Future<RepositoryFile> findFile(String projectId, String ref, String path);

    /**
     * Lists the commits of a project's repository reachable from a ref, newest first.
     *
     * @param projectId id of the project
     * @param ref       the branch, tag or commit SHA to list the commits of
     * @param path      limits the list to the commits that changed this file or directory; null or empty for
     *                  every commit
     * @param pageable  the page to return, by page number, of at most {@link #MAX_COMMIT_PAGE_SIZE} commits
     * @return a {@link Future} emitting a page of commits, empty for a repository with no commit
     * @throws IllegalArgumentException when the page holds more than {@link #MAX_COMMIT_PAGE_SIZE} commits
     */
    Future<Page<RepositoryCommit>> findCommits(String projectId, String ref, String path, Pageable pageable);

}
