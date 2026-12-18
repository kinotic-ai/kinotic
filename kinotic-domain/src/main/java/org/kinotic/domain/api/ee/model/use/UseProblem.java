package org.kinotic.domain.api.ee.model.use;

import org.kinotic.domain.api.model.use.UseTurnFlagType;

/**
 * One thing that goes wrong in the turns in which applications are built with Kin, as it is told apart from the
 * others: a flag a turn carries, or a tool call that fails in one way.
 *
 * @param flag      what a turn with the problem is flagged with; {@link UseTurnFlagType#TOOL_FAILED} for a failing
 *                  tool call
 * @param tool      the name of the tool whose call fails, or null for a flag
 * @param toolTitle what the tool call is called for a person to read, when the tool has such a title
 * @param signature what the failing call answers, with the names, paths, ids and numbers that differ from one
 *                  failure to the next left out; null for a flag
 */
public record UseProblem(UseTurnFlagType flag, String tool, String toolTitle, String signature) {
}
