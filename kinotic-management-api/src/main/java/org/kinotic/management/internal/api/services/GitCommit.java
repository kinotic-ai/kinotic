package org.kinotic.management.internal.api.services;

import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;

import java.util.List;

/**
 * A commit of a project's repository.
 *
 * @param sha       the commit's SHA
 * @param message   the commit's whole message
 * @param author    the name of who wrote the commit
 * @param committed when the commit was made, in ISO 8601
 * @param changes   each file the commit changed: the host's word for how it changed, then the file's path, such as
 *                  {@code modified packages/ui/src/App.vue}
 */
public record GitCommit(String sha, String message, String author, String committed, List<String> changes) {

    /**
     * @param commit a commit as the REST APIs of GitHub and of Gitea both describe one
     */
    public static GitCommit of(JsonObject commit) {
        JsonObject described = commit.getJsonObject("commit");
        List<String> changes = commit.getJsonArray("files", new JsonArray()).stream()
                                     .map(JsonObject.class::cast)
                                     .map(file -> file.getString("status") + " " + file.getString("filename"))
                                     .toList();
        return new GitCommit(commit.getString("sha"),
                             described.getString("message"),
                             described.getJsonObject("author").getString("name"),
                             described.getJsonObject("committer").getString("date"),
                             changes);
    }
}
