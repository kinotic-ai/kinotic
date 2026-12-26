package org.kinotic.management.internal.api.services;

import io.vertx.core.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.management.api.model.PackageVersion;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.RepoHostType;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.management.internal.api.model.GitTree;
import org.kinotic.management.internal.api.services.github.DefaultGitHubProjectRepoService;
import org.kinotic.management.internal.api.services.template.GraalJsSpawnRenderer;
import org.kinotic.management.internal.api.services.template.ProjectTemplateRenderer;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Covers which packages {@link DefaultProjectService#findPackageVersions} lists of a project's repository, and
 * where the newest version of each comes from.
 */
class DefaultProjectServiceTest {

    private static final String ORGANIZATION_ID = "acme";
    private static final String PROJECT_ID = "app-main";
    private static final String HEAD = "0123456789abcdef";

    private final DefaultGitHubProjectRepoService repoService = mock(DefaultGitHubProjectRepoService.class);
    private final NpmRegistryClient npmRegistryClient = mock(NpmRegistryClient.class);
    private final Project project = new Project();
    private DefaultProjectService service;

    @BeforeEach
    void setUp() {
        project.setId(PROJECT_ID);
        project.setRepoHost(RepoHostType.GITHUB);
        project.setRepoFullName("acme/app-main");
        ProjectRepository repository = mock(ProjectRepository.class);
        when(repository.findById(PROJECT_ID, ORGANIZATION_ID)).thenReturn(Future.succeededFuture(project));
        when(repository.findById("absent", ORGANIZATION_ID)).thenReturn(Future.succeededFuture());
        OrganizationParticipant participant = mock(OrganizationParticipant.class);
        when(participant.getOrganizationId()).thenReturn(ORGANIZATION_ID);
        SecurityContext securityContext = mock(SecurityContext.class);
        when(securityContext.requireParticipant(OrganizationParticipant.class)).thenReturn(participant);
        when(repoService.repoHost()).thenReturn(RepoHostType.GITHUB);
        service = new DefaultProjectService(repository, securityContext, null, null, List.of(new MockProjectRepoProvisioner()),
                                            List.of(repoService), null, repoService, Optional.empty(), null, null,
                                            new ProjectTemplateRenderer(new GraalJsSpawnRenderer()), npmRegistryClient);
        when(repoService.findHead(project)).thenReturn(Future.succeededFuture(HEAD));
    }

    @Test
    void listsEveryPackageAskedForWithItsNewestVersion() {
        repositoryHolds(Map.of(
                "package.json", """
                        {"devDependencies": {"@kinotic-ai/app-api": "catalog:", "typescript": "^5.9.3", "local": "file:../local"},
                         "catalog": {"@kinotic-ai/core": "5.0.0-beta.1"}}""",
                "packages/ui/web/package.json", """
                        {"dependencies": {"vue": "~3.5.0", "@acme/domain": "workspace:*", "@acme/shared": "1.0.0", "tagged": "latest",
                                          "gone": "1.0.0", "ranged": "1.0.0 - 2.0.0", "either": "^1.0.0 || ^2.0.0"}}""",
                "packages/shared/package.json", "{\"name\": \"@acme/shared\"}",
                "packages/ui/web/src/main.ts", "",
                "packages/ui/web/node_modules/vue/package.json", "{\"dependencies\": {\"committed\": \"1.0.0\"}}"));
        when(npmRegistryClient.findLatestVersion("typescript")).thenReturn(Future.succeededFuture("7.1.2"));
        when(npmRegistryClient.findLatestVersion("vue")).thenReturn(Future.succeededFuture("3.6.1"));
        when(npmRegistryClient.findLatestVersion("gone")).thenReturn(Future.succeededFuture());
        when(npmRegistryClient.findLatestVersion("ranged")).thenReturn(Future.succeededFuture("2.1.0"));
        when(npmRegistryClient.findLatestVersion("either")).thenReturn(Future.succeededFuture("2.0.4"));

        Map<String, PackageVersion> packages = requestedPackages();

        assertEquals(Set.of("typescript", "@kinotic-ai/core", "vue", "gone", "ranged", "either"), packages.keySet());
        assertEquals("package.json", packages.get("typescript").getPath());
        assertEquals("^5.9.3", packages.get("typescript").getRequested());
        assertEquals("7.1.2", packages.get("typescript").getNewest());
        assertEquals("packages/ui/web/package.json", packages.get("vue").getPath());
        assertEquals("3.6.1", packages.get("vue").getNewest());
        assertNull(packages.get("gone").getNewest());
        // a Kinotic package is the version the server ships with, which npm is not asked for
        assertTrue(packages.get("@kinotic-ai/core").getNewest().matches("\\d+\\.\\d+\\.\\d+(-[0-9A-Za-z.-]+)?"));
    }

    @Test
    void theKinoticPackagesNotAskedForAreListedWithTheVersionToAddThemAt() {
        repositoryHolds(Map.of("package.json", "{\"catalog\": {\"@kinotic-ai/core\": \"5.0.0-beta.1\"}}"));

        Map<String, PackageVersion> others = service.findPackageVersions(PROJECT_ID).await().stream()
                .filter(listed -> listed.getRequested() == null)
                .collect(Collectors.toMap(PackageVersion::getName, listed -> listed));

        assertFalse(others.containsKey("@kinotic-ai/core"));
        assertNull(others.get("@kinotic-ai/app-api").getPath());
        assertNotNull(others.get("@kinotic-ai/app-api").getNewest());
    }

    @Test
    void aProjectWithoutPackagesAsksForNone() {
        repositoryHolds(Map.of("README.md", "# App"));

        assertEquals(Map.of(), requestedPackages());
    }

    @Test
    void aProjectOnAHostThisServerIsNotConfiguredForIsRefused() {
        project.setRepoHost(RepoHostType.GITEA);

        Exception failure = assertThrows(Exception.class, () -> service.findPackageVersions(PROJECT_ID).await());

        assertTrue(failure.getMessage().contains("hosted on GITEA"), failure.getMessage());
    }

    @Test
    void aRepositoryItsHostDoesNotListWholeIsRefused() {
        when(repoService.findFiles(project, HEAD)).thenReturn(Future.succeededFuture(new GitTree(List.of("package.json"), true)));

        Exception failure = assertThrows(Exception.class, () -> service.findPackageVersions(PROJECT_ID).await());

        assertTrue(failure.getMessage().contains("more files than its host lists"), failure.getMessage());
    }

    @Test
    void aPackageJsonThatCannotBeReadIsNamed() {
        repositoryHolds(Map.of("package.json", "{"));

        Exception failure = assertThrows(Exception.class, () -> service.findPackageVersions(PROJECT_ID).await());

        assertTrue(failure.getMessage().contains("package.json is not valid JSON"), failure.getMessage());
        assertThrows(Exception.class, () -> service.findPackageVersions("absent").await());
    }

    private Map<String, PackageVersion> requestedPackages() {
        return service.findPackageVersions(PROJECT_ID).await().stream()
                .filter(listed -> listed.getRequested() != null)
                .collect(Collectors.toMap(PackageVersion::getName, listed -> listed));
    }

    private void repositoryHolds(Map<String, String> files) {
        when(repoService.findFiles(project, HEAD)).thenReturn(Future.succeededFuture(new GitTree(List.copyOf(files.keySet()), false)));
        files.forEach((path, content) -> when(repoService.findFile(project, HEAD, path)).thenReturn(Future.succeededFuture(content)));
    }
}
