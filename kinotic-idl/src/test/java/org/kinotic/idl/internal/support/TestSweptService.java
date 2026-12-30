package org.kinotic.idl.internal.support;

import org.jspecify.annotations.Nullable;
import org.kinotic.idl.api.annotations.McpTool;
import org.kinotic.idl.api.annotations.McpToolInfo;

import java.util.concurrent.CompletableFuture;

/**
 * Created by Navíd Mitchell 🤪 on 7/27/26.
 */
@McpTool(title = "Swept Objects", readOnlyHint = true)
public interface TestSweptService {

    /**
     * Finds the test object with the given {@code name}.
     *
     * @param name the name of a {@link TestObject},
     *             matched exactly
     * @return the object
     */
    CompletableFuture<TestObject> findByName(String name);

    CompletableFuture<Long> countByName(@Nullable String name);

    @McpTool(description = "Counts every test object", title = "Count Objects")
    CompletableFuture<Long> countAll();

    CompletableFuture<Void> deleteAll();

    @McpTool(title = "Draft Objects")
    @McpToolInfo(description = "Not served: the function's own @McpTool describes it")
    CompletableFuture<Void> draftObjects();

}
