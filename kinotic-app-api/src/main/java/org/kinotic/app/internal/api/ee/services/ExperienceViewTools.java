package org.kinotic.app.internal.api.ee.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.app.api.model.experience.ExperienceViewInfo;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.experience.ExperienceView;
import org.kinotic.domain.api.model.experience.ExperienceViewStatusType;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * The tools the assistant writes views for the user of a chat turn with: it lists and reads that user's views,
 * and saves the source of a new view or of a view's next version, which is built before the tool answers. A view
 * that built is shown to the user in the chat.
 */
@Component
@RequiredArgsConstructor
public class ExperienceViewTools {

    /** More views than one user keeps, so they are listed in one page. */
    private static final int PAGE_SIZE = 200;

    /** Longer than {@link ExperienceViewService#saveVersion} waits for a build. */
    private static final Duration CALL_TIMEOUT = Duration.ofMinutes(4);

    private static final String VIEW_ID = """
            "viewId": {"type": "string", "description": "The id of the view, as findViews lists it"}""";

    private final ExperienceViewService viewService;
    private final JsonMapper jsonMapper;

    /**
     * @return the view tools, which hold no user: each call takes its user from its chat turn
     */
    public List<ToolCallback> tools() {
        return List.of(
                ExperienceFunctionTool.create("findViews", "Find views",
                     "Lists the views you wrote for the user earlier: the id, name, description and build status of each.",
                     "{\"type\": \"object\", \"properties\": {}}", CALL_TIMEOUT,
                     (input, turn) -> viewService.findViews(turn.getParticipant(), Pageable.ofSize(PAGE_SIZE))
                                                 .map(page -> jsonMapper.writeValueAsString(page.getContent()))),
                ExperienceFunctionTool.create("readView", "Read view",
                     "Returns the source of one of the user's views with its build status. Call this before changing a view.",
                     "{\"type\": \"object\", \"properties\": {" + VIEW_ID + "}, \"required\": [\"viewId\"]}", CALL_TIMEOUT,
                     (input, turn) -> viewService.requireOwned(turn.getParticipant(), (String) input.get("viewId"))
                                                 .map(view -> {
                                                     ObjectNode read = jsonMapper.valueToTree(ExperienceViewService.describe(view));
                                                     return read.put("source", view.getSource()).toString();
                                                 })),
                ExperienceFunctionTool.create("restoreView", "Restore view",
                     "Puts one of the user's views back to an earlier version, builds it and shows it to the user. The "
                             + "restored view becomes the view's next version. Use this when the user wants a change "
                             + "to a view undone: give the latest version minus one, and the latest version before it that built "
                             + "is the one restored.",
                     "{\"type\": \"object\", \"properties\": {" + VIEW_ID + ", "
                             + "\"version\": {\"type\": \"integer\", \"description\": \"The number of the version to go back to\"}}, "
                             + "\"required\": [\"viewId\", \"version\"]}",
                     CALL_TIMEOUT,
                     (input, turn) -> viewService.restoreVersion(turn.getParticipant(), (String) input.get("viewId"),
                                                                 ((Number) input.get("version")).longValue())
                                                 .map(view -> reportBuilt(view, turn))),
                ExperienceFunctionTool.create("saveView", "Build view",
                     "Saves the source of a view and builds it, then shows the built view to the user. Leave viewId out "
                             + "to create a view; give it to save the next version of that view. Answers with the build "
                             + "errors when the source does not build: correct the source and save again.",
                     "{\"type\": \"object\", \"properties\": {" + VIEW_ID + ", "
                             + "\"name\": {\"type\": \"string\", \"description\": \"A short name the user will recognize the view by\"}, "
                             + "\"description\": {\"type\": \"string\", \"description\": \"One sentence on what the view shows\"}, "
                             + "\"source\": {\"type\": \"string\", \"description\": \"The whole source of the view: one TypeScript ES module that exports mount\"}}, "
                             + "\"required\": [\"name\", \"description\", \"source\"]}",
                     CALL_TIMEOUT, this::saveView));
    }

    private Future<String> saveView(Map<String, Object> input, ExperienceTurn turn) {
        return viewService.saveVersion(turn.getParticipant(), (String) input.get("viewId"), (String) input.get("name"),
                                       (String) input.get("description"), (String) input.get("source"))
                          .map(view -> reportBuilt(view, turn));
    }

    // shows a view whose build ended to the user when it built, and answers the model with the outcome
    private static String reportBuilt(ExperienceView view, ExperienceTurn turn) {
        ExperienceViewInfo info = ExperienceViewService.describe(view);
        String ret;
        if (info.status() == ExperienceViewStatusType.BUILT) {
            turn.reportView(info);
            ret = "Version " + info.version() + " of the view " + info.id() + " is built and shown to the user.";
        } else {
            ret = "The view " + info.id() + " did not build: " + info.failure();
        }
        return ret;
    }
}
