package org.kinotic.management.api.model.git;

import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.Date;
import java.util.List;

/**
 * A commit of a repository.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GitCommit {

    /** The commit's SHA, which also reads the repository as it was at this commit when given as a ref. */
    private String sha;

    /** The commit's message. */
    private String message;

    /** The name of the commit's author. */
    private String authorName;

    /** When the author made the commit. */
    private Date authored;

    /**
     * Each file the commit changed: the host's word for how it changed, then the file's path, such as
     * {@code modified packages/ui/src/App.vue}. Empty when the commit was read without its files.
     */
    private List<String> changes = List.of();

    /**
     * @param commit a commit as the REST APIs of GitHub and of Gitea both describe one
     */
    public static GitCommit of(JsonObject commit) {
        JsonObject details = commit.getJsonObject("commit");
        JsonObject author = details.getJsonObject("author");
        // Gitea answers "files": null for a commit read without its files
        JsonArray files = commit.getJsonArray("files");
        List<String> changes = files == null
                ? List.of()
                : files.stream()
                       .map(JsonObject.class::cast)
                       .map(file -> file.getString("status") + " " + file.getString("filename"))
                       .toList();
        return new GitCommit(commit.getString("sha"),
                             details.getString("message"),
                             author.getString("name"),
                             Date.from(OffsetDateTime.parse(author.getString("date")).toInstant()),
                             changes);
    }
}
