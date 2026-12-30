package org.kinotic.idl.internal.support;

import org.kinotic.idl.api.annotations.McpTool;
import org.kinotic.idl.api.annotations.McpToolInfo;

import java.util.concurrent.CompletableFuture;

/**
 * A bare {@code @McpTool} states no hints, so every function here serves what its name implies, except
 * where a declaration of its own sets a hint.
 */
@McpTool
public interface TestNamedHintService {

    CompletableFuture<Long> peopleCount();

    CompletableFuture<TestObject> getOrCreatePerson(String name);

    CompletableFuture<Void> purgeRetiredPeople();

    CompletableFuture<TestObject> createPersonIfNotExist(TestObject person);

    CompletableFuture<Void> notifyPeople();

    @McpTool(idempotentHint = true)
    CompletableFuture<Void> savePersonDraft(TestObject person);

    @McpToolInfo(idempotentHint = true)
    CompletableFuture<Void> savePersonNote(TestObject person);

    @McpTool(title = "Find Person")
    CompletableFuture<TestObject> findPersonByName(String name);

    @McpTool(title = "Archive Person")
    @McpToolInfo(idempotentHint = true)
    CompletableFuture<Void> archivePerson(String name);

}
