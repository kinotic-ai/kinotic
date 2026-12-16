package org.kinotic.authz.internal.api.services;

import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * A listing of the roles a user holds in a store, under way or ended.
 *
 * @param roles        the ids of the roles, once listed, as a stage with no context of its own
 * @param startedNanos when the listing began, as {@link System#nanoTime()} gave it
 */
record HeldRolesListing(CompletableFuture<Set<String>> roles, long startedNanos) {
}
