package org.kinotic.idl.internal.directory;

import org.apache.commons.lang3.StringUtils;
import org.kinotic.idl.api.annotations.McpTool;
import org.kinotic.idl.api.annotations.McpToolInfo;

import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The behavior hints served as a tool's MCP annotations.
 */
record McpToolHints(boolean readOnly, boolean destructive, boolean idempotent, boolean openWorld) {

    // a name says nothing about whether a function calls out to another system, and a Kinotic service runs
    // against the platform's own data, so every name-derived value below leaves openWorld false

    /**
     * Hints for a tool whose behavior nothing is known about.
     */
    static final McpToolHints NONE = new McpToolHints(false, false, false, false);

    static final McpToolHints READ_ONLY = new McpToolHints(true, false, false, false);

    static final McpToolHints DESTRUCTIVE_AND_IDEMPOTENT = new McpToolHints(false, true, true, false);

    static final McpToolHints IDEMPOTENT = new McpToolHints(false, false, true, false);

    private static final Set<String> READ_ONLY_VERBS = Set.of("count", "exists", "fetch", "find", "get",
                                                              "has", "is", "list", "load", "query", "read",
                                                              "search");

    // a verb that replaces or removes state: not an additive update, and repeating it lands on the same state
    private static final Set<String> DESTRUCTIVE_VERBS = Set.of("clear", "delete", "destroy", "drop", "purge",
                                                                "put", "remove", "save", "set", "truncate",
                                                                "update", "upsert");

    // a verb that changes state additively: no hint of its own, but it disqualifies a reading verb elsewhere
    // in the same name
    private static final Set<String> ADDITIVE_VERBS = Set.of("add", "apply", "create", "execute", "generate",
                                                             "import", "insert", "invoke", "publish",
                                                             "register", "retry", "run", "send", "start",
                                                             "stop", "submit", "trigger", "upload");

    /**
     * The hints served for a function: those of the nearest declaration that sets any hint, the method's
     * {@link McpTool} before its {@link McpToolInfo}, all four as that declaration writes them; when neither
     * sets one, those the function's name implies.
     *
     * @param methodMcpTool the function's own {@link McpTool}, or null
     * @param mcpToolInfo   the function's {@link McpToolInfo}, or null
     * @param functionName  the function name to read when no declaration sets a hint
     * @return the hints to serve
     */
    static McpToolHints forFunction(McpTool methodMcpTool, McpToolInfo mcpToolInfo, String functionName) {
        McpToolHints method = methodMcpTool != null ? of(methodMcpTool) : NONE;
        McpToolHints info = mcpToolInfo != null ? of(mcpToolInfo) : NONE;
        // an annotation reads every hint it leaves out as false, so one that sets none to true states none
        McpToolHints ret;
        if (!method.equals(NONE)) {
            ret = method;
        } else if (!info.equals(NONE)) {
            ret = info;
        } else {
            ret = forFunctionName(functionName);
        }
        return ret;
    }

    private static McpToolHints of(McpTool annotation) {
        return new McpToolHints(annotation.readOnlyHint(),
                                annotation.destructiveHint(),
                                annotation.idempotentHint(),
                                annotation.openWorldHint());
    }

    private static McpToolHints of(McpToolInfo annotation) {
        return new McpToolHints(annotation.readOnlyHint(),
                                annotation.destructiveHint(),
                                annotation.idempotentHint(),
                                annotation.openWorldHint());
    }

    /**
     * Derives the hints a function name implies: a name naming a verb that replaces or removes state is
     * destructive and idempotent, a create that yields to an existing entity is idempotent, and a name whose
     * only verbs read is read-only. Any other name yields {@link #NONE}.
     *
     * @param functionName the function name to read
     * @return the hints the name implies
     */
    static McpToolHints forFunctionName(String functionName) {
        // every word counts, not just the leading one, so peopleCount reads as a count; and a mutating word
        // anywhere outranks a reading one, so getOrCreatePerson is never served as read-only — serving a
        // mutation as safe to call unattended is the one mistake worth ordering the rules around
        Set<String> words = words(functionName);
        McpToolHints ret;
        if (!Collections.disjoint(words, DESTRUCTIVE_VERBS)) {
            ret = DESTRUCTIVE_AND_IDEMPOTENT;
        } else if (functionName.endsWith("IfNotExist") || functionName.endsWith("IfNotExists")) {
            ret = IDEMPOTENT;
        } else if (!Collections.disjoint(words, ADDITIVE_VERBS)) {
            ret = NONE;
        } else if (!Collections.disjoint(words, READ_ONLY_VERBS)) {
            ret = READ_ONLY;
        } else {
            ret = NONE;
        }
        return ret;
    }

    private static Set<String> words(String functionName) {
        return Arrays.stream(StringUtils.splitByCharacterTypeCamelCase(functionName))
                     .map(word -> word.toLowerCase(Locale.ROOT))
                     .collect(Collectors.toSet());
    }

}
