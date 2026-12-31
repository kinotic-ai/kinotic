package org.kinotic.grind;

import org.junit.jupiter.api.Test;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.JobOwner;
import org.kinotic.grind.api.model.JobRunHandle;
import org.kinotic.grind.api.model.TaskRecord;
import org.kinotic.grind.api.model.Tasks;
import org.kinotic.grind.api.model.events.TasksDiscoveredEvent;

import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Icons are facts of the definition: a task's icon is on its record from discovery, and on the
 * discovery event watchers receive.
 */
public class TaskIconTest extends AbstractGrindTest {

    @Test
    public void iconsAreRecordedFromDiscovery() throws Exception {
        JobDefinition job = JobDefinition.create("iconic")
                .name("iconic").version("1")
                .task(Tasks.fromValue("checkout", "sha").icon("folder-git-2"))
                .task(Tasks.fromJobDefinition(JobDefinition.create("publish")
                                                           .task(Tasks.noop("upload"))).icon("rocket"))
                .task(Tasks.noop("plain"));

        JobRunHandle handle = jobService.run(job, JobOwner.system());
        RunResult result = await(handle);

        assertNull(result.error());
        TasksDiscoveredEvent discovered = (TasksDiscoveredEvent) result.events().getFirst();
        Map<String, String> discoveredIcons = discovered.tasks().stream()
                                                        .filter(record -> record.getIcon() != null)
                                                        .collect(Collectors.toMap(TaskRecord::getTaskPath, TaskRecord::getIcon));
        assertEquals(Map.of("0/1", "folder-git-2", "0/2", "rocket"), discoveredIcons);
        assertEquals("folder-git-2", repository.taskAt(handle.getJobRunId(), "0/1").getIcon());
        assertEquals("rocket", repository.taskAt(handle.getJobRunId(), "0/2").getIcon());
        assertNull(repository.taskAt(handle.getJobRunId(), "0/2/1").getIcon());
        assertNull(repository.taskAt(handle.getJobRunId(), "0/3").getIcon());
    }

    @Test
    public void aDynamicTaskIsRecordedWithItsIcon() throws Exception {
        JobDefinition job = JobDefinition.create("dynamic icon")
                .name("dynamic-icon").version("1")
                .task(Tasks.fromCallable("decide", () -> Tasks.noop("decided").icon("server")));

        JobRunHandle handle = jobService.run(job, JobOwner.system());
        RunResult result = await(handle);

        assertNull(result.error());
        assertEquals("server", repository.taskAt(handle.getJobRunId(), "0/1/1").getIcon());
    }

    @Test
    public void aTaskClassDeclaresIconsOnItsMethods() throws Exception {
        JobDefinition job = JobDefinition.fromTasks(IconTasks.class).name("icon-tasks").version("1");

        JobRunHandle handle = jobService.run(job, JobOwner.system());
        RunResult result = await(handle);

        assertNull(result.error());
        assertEquals("folder-git-2", repository.taskAt(handle.getJobRunId(), "0/1").getIcon());
        assertNull(repository.taskAt(handle.getJobRunId(), "0/2").getIcon());
    }

    @Test
    public void transformingATaskKeepsItsIcon() {
        assertEquals("package",
                     Tasks.transformResult(Tasks.fromValue("count", 1).icon("package"), count -> count + 1).getIcon());
    }

}
