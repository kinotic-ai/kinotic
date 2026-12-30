package org.kinotic.app.internal.api.ee.services;

import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.kinotic.domain.api.ee.services.use.UseFunctionTool;
import org.kinotic.domain.api.ee.services.use.UseTurn;
import org.kinotic.domain.api.ee.services.use.UseTool;
import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.domain.api.model.use.UseViewInfo;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.use.UseView;
import org.kinotic.domain.api.model.use.UseViewStatusType;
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
public class UseViewTools {

    /** More views than one user keeps, so they are listed in one page. */
    private static final int PAGE_SIZE = 200;

    /** Longer than {@link UseViewService#saveVersion} waits for a build. */
    private static final Duration CALL_TIMEOUT = Duration.ofMinutes(4);

    private static final String VIEW_ID = """
            "viewId": {"type": "string", "description": "The id of the view, as findViews lists it"}""";

    private final UseViewService viewService;
    private final JsonMapper jsonMapper;

    /**
     * @return the view tools, which hold no user: each call takes its user from its chat turn
     */
    public List<UseTool> tools() {
        return List.of(
                new UseFunctionTool("findViews", "Find views",
                     "Lists the views you wrote for the user earlier: the id, name, description and build status of each.",
                     "{\"type\": \"object\", \"properties\": {}}", CALL_TIMEOUT,
                     (input, turn) -> viewService.findViews(turn.requireParticipant(ApplicationParticipant.class), Pageable.ofSize(PAGE_SIZE))
                                                 .map(page -> jsonMapper.writeValueAsString(page.getContent()))),
                new UseFunctionTool("readView", "Read view",
                     "Returns the source of one of the user's views with its build status. Call this before changing a view.",
                     "{\"type\": \"object\", \"properties\": {" + VIEW_ID + "}, \"required\": [\"viewId\"]}", CALL_TIMEOUT,
                     (input, turn) -> viewService.requireOwned(turn.requireParticipant(ApplicationParticipant.class), (String) input.get("viewId"))
                                                 .map(view -> {
                                                     ObjectNode read = jsonMapper.valueToTree(UseViewService.describe(view));
                                                     return read.put("source", view.getSource()).toString();
                                                 })),
                new UseFunctionTool("restoreView", "Restore view",
                     "Puts one of the user's views back to an earlier version, builds it and shows it to the user. The "
                             + "restored view becomes the view's next version. Use this when the user wants a change "
                             + "to a view undone: give the latest version minus one, and the latest version before it that built "
                             + "is the one restored.",
                     "{\"type\": \"object\", \"properties\": {" + VIEW_ID + ", "
                             + "\"version\": {\"type\": \"integer\", \"description\": \"The number of the version to go back to\"}}, "
                             + "\"required\": [\"viewId\", \"version\"]}",
                     CALL_TIMEOUT,
                     (input, turn) -> viewService.restoreVersion(turn.requireParticipant(ApplicationParticipant.class), (String) input.get("viewId"),
                                                                 ((Number) input.get("version")).longValue())
                                                 .map(view -> reportBuilt(view, turn))),
                new UseFunctionTool("saveView", "Build view",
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

    private Future<String> saveView(Map<String, Object> input, UseTurn turn) {
        return viewService.saveVersion(turn.requireParticipant(ApplicationParticipant.class), (String) input.get("viewId"), (String) input.get("name"),
                                       (String) input.get("description"), (String) input.get("source"))
                          .map(view -> reportBuilt(view, turn));
    }

    // shows a view whose build ended to the user when it built, and answers the model with the outcome
    private static String reportBuilt(UseView view, UseTurn turn) {
        UseViewInfo info = UseViewService.describe(view);
        String ret;
        if (info.status() == UseViewStatusType.BUILT) {
            turn.reportView(info);
            ret = "Version " + info.version() + " of the view " + info.id() + " is built and shown to the user.";
        } else {
            ret = "The view " + info.id() + " did not build: " + info.failure();
        }
        return ret;
    }
}
