package org.kinotic.management.api.model.telemetry;

import java.util.Date;

/**
 * One line of a workload's log.
 *
 * @param timestamp when the line was written, to the millisecond
 * @param stream    the stream the line was written to, or null when the workload's node does not record it
 * @param text      the line without terminal styling, cut to its first 2,000 characters
 */
public record WorkloadLogLine(Date timestamp, LogStream stream, String text) {
}
