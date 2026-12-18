package org.kinotic.domain.api.ee.services.use;

import io.opentelemetry.api.metrics.LongCounter;
import io.opentelemetry.api.trace.Tracer;

/**
 * What a chat turn reports itself through.
 *
 * @param tracer traces the turn and its tool calls
 * @param tokens counts the tokens the turn's calls to the model used
 */
public record UseTelemetry(Tracer tracer, LongCounter tokens) {
}
