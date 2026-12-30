package org.kinotic.management.internal.api.services.github;

import io.vertx.core.Future;
import org.apache.ignite.Ignite;
import org.apache.ignite.Ignition;
import org.apache.ignite.configuration.IgniteConfiguration;
import org.apache.ignite.spi.discovery.tcp.TcpDiscoverySpi;
import org.apache.ignite.spi.discovery.tcp.ipfinder.vm.TcpDiscoveryVmIpFinder;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.exceptions.AuthorizationException;
import org.kinotic.domain.api.services.SecretReferenceResolver;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.config.KinoticDomainProperties;
import org.kinotic.common.api.oidc.OidcProviderType;
import org.kinotic.domain.api.model.security.OrgSignupOidcConfiguration;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.services.security.OidcConfigurationService;
import org.kinotic.management.api.config.GithubProperties;
import org.kinotic.management.api.model.github.GitHubAppInstallation;
import org.kinotic.management.api.model.github.GitHubInstallCompletion;
import org.kinotic.management.internal.api.repositories.GitHubAppInstallationRepository;
import org.kinotic.management.internal.api.services.github.client.GitHubApiClient;
import org.kinotic.management.internal.api.services.github.client.InstallationDetails;
import org.mockito.ArgumentCaptor;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DefaultGitHubAppInstallationServiceTest {

    private static final String CALLER_ORG = "org-1";
    private static final String APP_ID = "777";
    private static final long INSTALLATION_ID = 55L;
    // Discovery is pinned to loopback on its own port range, so this node never joins an Ignite
    // that another test JVM on the same machine is running
    private static final int DISCOVERY_PORT = 47700;
    private static final int DISCOVERY_PORT_RANGE = 10;

    @TempDir
    static Path igniteWorkDir;
    private static Ignite ignite;

    private GitHubAppInstallationRepository repository;
    private GitHubInstallStateService stateService;
    private GitHubApiClient apiClient;
    private DefaultGitHubAppInstallationService service;

    @BeforeAll
    static void startIgnite() {
        TcpDiscoverySpi discovery = new TcpDiscoverySpi();
        discovery.setLocalPort(DISCOVERY_PORT);
        discovery.setLocalPortRange(DISCOVERY_PORT_RANGE);
        discovery.setIpFinder(new TcpDiscoveryVmIpFinder().setAddresses(
                List.of("127.0.0.1:" + DISCOVERY_PORT + ".." + (DISCOVERY_PORT + DISCOVERY_PORT_RANGE))));
        ignite = Ignition.start(new IgniteConfiguration()
                                        .setIgniteInstanceName("github-install-state-test")
                                        .setLocalHost("127.0.0.1")
                                        .setDiscoverySpi(discovery)
                                        .setMetricsLogFrequency(0)
                                        .setWorkDirectory(igniteWorkDir.toString()));
    }

    @AfterAll
    static void stopIgnite() {
        ignite.close();
    }

    @BeforeEach
    void setUp() {
        repository = mock(GitHubAppInstallationRepository.class);
        when(repository.getType()).thenReturn(GitHubAppInstallation.class);
        when(repository.saveSync(any(GitHubAppInstallation.class), anyString()))
                .thenAnswer(invocation -> Future.succeededFuture(invocation.getArgument(0)));
        // Org not yet linked unless a test overrides this — completeInstall consults
        // findForCurrentOrg (a findAll under the hood) before verifying ownership
        when(repository.findAll(eq(CALLER_ORG), any(Pageable.class)))
                .thenReturn(Future.succeededFuture(new Page<>(List.of(), 0L)));

        OrganizationParticipant participant = mock(OrganizationParticipant.class);
        when(participant.getOrganizationId()).thenReturn(CALLER_ORG);
        SecurityContext securityContext = mock(SecurityContext.class);
        when(securityContext.requireParticipant(OrganizationParticipant.class)).thenReturn(participant);

        GithubProperties githubProperties = new GithubProperties().setAppId(APP_ID);

        KinoticDomainProperties domainProperties = new KinoticDomainProperties();
        domainProperties.getCors().setAllowedOriginPattern("https:\\/\\/(portal|builder)\\.example\\.com");

        // Real state store so staging + single-use consumption are exercised
        stateService = new GitHubInstallStateService(ignite);

        OrgSignupOidcConfiguration credential = new OrgSignupOidcConfiguration();
        credential.setClientId("client-id");
        credential.setSecretNameRef("github-platform");
        OidcConfigurationService oidcConfigurationService = mock(OidcConfigurationService.class);
        when(oidcConfigurationService.findEnabledOrgSignupByProvider(OidcProviderType.GITHUB))
                .thenReturn(Future.succeededFuture(credential));

        SecretReferenceResolver secretReferenceResolver = mock(SecretReferenceResolver.class);
        when(secretReferenceResolver.resolve("github-platform"))
                .thenReturn(Future.succeededFuture("client-secret"));

        apiClient = mock(GitHubApiClient.class);
        when(apiClient.exchangeUserAccessCode("client-id", "client-secret", "good-code"))
                .thenReturn(Future.succeededFuture("user-token"));
        when(apiClient.getAuthenticatedLogin("user-token")).thenReturn(Future.succeededFuture("personal"));
        when(apiClient.isOrganizationOwner("user-token", "acme")).thenReturn(Future.succeededFuture(true));
        when(apiClient.getAppOwnerLogin()).thenReturn(Future.succeededFuture("app-owner"));

        service = new DefaultGitHubAppInstallationService(repository,
                                                          securityContext,
                                                          githubProperties,
                                                          stateService,
                                                          apiClient,
                                                          oidcConfigurationService,
                                                          secretReferenceResolver,
                                                          domainProperties);
    }

    @Test
    void startsAnInstallReturningToAPathOrAnAllowedOrigin() {
        service.startInstall("/projects?openNewProject=1").await();
        service.startInstall("https://builder.example.com/").await();
        service.startInstall(null).await();
    }

    @Test
    void refusesAReturnToOutsideTheAllowedOrigins() {
        for (String returnTo : List.of("https://evil.example.com/",
                                       "https://builder.example.com.evil.com/",
                                       "https://user@builder.example.com/",
                                       "//evil.example.com/",
                                       "/\\evil.example.com/",
                                       "javascript:alert(1)",
                                       "projects")) {
            assertThrows(IllegalArgumentException.class, () -> service.startInstall(returnTo).await(), returnTo);
        }
    }

    @Test
    void bindsAnInstallationTheAuthorizingUserControls() {
        when(apiClient.listUserInstallations("user-token"))
                .thenReturn(Future.succeededFuture(List.of(
                        new InstallationDetails(11L, 777L, "personal", "User"),
                        new InstallationDetails(INSTALLATION_ID, 777L, "acme", "Organization"))));
        String state = stage(CALLER_ORG, "/projects?openNewProject=1");

        GitHubInstallCompletion completion = service.completeInstall(INSTALLATION_ID, state, "good-code").await();

        assertEquals("/projects?openNewProject=1", completion.getReturnTo());
        ArgumentCaptor<GitHubAppInstallation> captor = ArgumentCaptor.forClass(GitHubAppInstallation.class);
        verify(repository).saveSync(captor.capture(), eq(CALLER_ORG));
        GitHubAppInstallation saved = captor.getValue();
        assertEquals(CALLER_ORG, saved.getOrganizationId());
        assertEquals(INSTALLATION_ID, saved.getGithubInstallationId().longValue());
        assertEquals("acme", saved.getAccountLogin());
        assertEquals("Organization", saved.getAccountType());
    }

    @Test
    void rejectsAnInstallationTheAuthorizingUserCannotAccess() {
        // Another customer's live installation id: resolvable by the App, but absent
        // from the authorizing user's /user/installations list
        when(apiClient.listUserInstallations("user-token"))
                .thenReturn(Future.succeededFuture(List.of(
                        new InstallationDetails(11L, 777L, "personal", "User"))));
        String state = stage(CALLER_ORG, null);

        assertFailsWith(AuthorizationException.class,
                        service.completeInstall(INSTALLATION_ID, state, "good-code"));
        verify(repository, never()).saveSync(any(), anyString());
    }

    @Test
    void rejectsAnInstallationOfAnOrganizationTheAuthorizingUserDoesNotOwn() {
        // A read-only collaborator of one of acme's repositories sees the installation but may
        // not delegate the App's permissions on acme
        when(apiClient.listUserInstallations("user-token"))
                .thenReturn(Future.succeededFuture(List.of(
                        new InstallationDetails(INSTALLATION_ID, 777L, "acme", "Organization"))));
        when(apiClient.isOrganizationOwner("user-token", "acme")).thenReturn(Future.succeededFuture(false));
        String state = stage(CALLER_ORG, null);

        assertFailsWith(AuthorizationException.class,
                        service.completeInstall(INSTALLATION_ID, state, "good-code"));
        verify(repository, never()).saveSync(any(), anyString());
    }

    @Test
    void rejectsAnInstallationOfAnotherUsersAccount() {
        when(apiClient.listUserInstallations("user-token"))
                .thenReturn(Future.succeededFuture(List.of(
                        new InstallationDetails(INSTALLATION_ID, 777L, "someone-else", "User"))));
        String state = stage(CALLER_ORG, null);

        assertFailsWith(AuthorizationException.class,
                        service.completeInstall(INSTALLATION_ID, state, "good-code"));
        verify(repository, never()).saveSync(any(), anyString());
    }

    @Test
    void rejectsAnInstallationOnTheAccountThatOwnsTheApp() {
        when(apiClient.listUserInstallations("user-token"))
                .thenReturn(Future.succeededFuture(List.of(
                        new InstallationDetails(INSTALLATION_ID, 777L, "App-Owner", "Organization"))));
        when(apiClient.isOrganizationOwner("user-token", "App-Owner")).thenReturn(Future.succeededFuture(true));
        String state = stage(CALLER_ORG, null);

        assertFailsWith(AuthorizationException.class,
                        service.completeInstall(INSTALLATION_ID, state, "good-code"));
        verify(repository, never()).saveSync(any(), anyString());
    }

    @Test
    void rejectsAnInstallationOfAnotherApp() {
        when(apiClient.listUserInstallations("user-token"))
                .thenReturn(Future.succeededFuture(List.of(
                        new InstallationDetails(INSTALLATION_ID, 888L, "acme", "Organization"))));
        String state = stage(CALLER_ORG, null);

        assertFailsWith(AuthorizationException.class,
                        service.completeInstall(INSTALLATION_ID, state, "good-code"));
        verify(repository, never()).saveSync(any(), anyString());
    }

    @Test
    void rejectsBindingASecondInstallationWhileLinked() {
        GitHubAppInstallation existing = new GitHubAppInstallation();
        existing.setGithubInstallationId(66L);
        when(repository.findAll(eq(CALLER_ORG), any(Pageable.class)))
                .thenReturn(Future.succeededFuture(new Page<>(List.of(existing), 1L)));
        String state = stage(CALLER_ORG, null);

        assertFailsWith(IllegalStateException.class,
                        service.completeInstall(INSTALLATION_ID, state, "good-code"));
        verifyNoInteractions(apiClient);
        verify(repository, never()).saveSync(any(), anyString());
    }

    @Test
    void refreshesTheInstallationAlreadyBoundAfterReverifying() {
        GitHubAppInstallation existing = new GitHubAppInstallation();
        existing.setGithubInstallationId(INSTALLATION_ID);
        when(repository.findAll(eq(CALLER_ORG), any(Pageable.class)))
                .thenReturn(Future.succeededFuture(new Page<>(List.of(existing), 1L)));
        when(apiClient.listUserInstallations("user-token"))
                .thenReturn(Future.succeededFuture(List.of(
                        new InstallationDetails(INSTALLATION_ID, 777L, "acme", "Organization"))));
        String state = stage(CALLER_ORG, null);

        service.completeInstall(INSTALLATION_ID, state, "good-code").await();

        // The refresh path still demands the ownership proof before re-persisting
        verify(apiClient).listUserInstallations("user-token");
        verify(repository).saveSync(any(GitHubAppInstallation.class), eq(CALLER_ORG));
    }

    @Test
    void rejectsAMissingUserAuthorizationCode() {
        String state = stage(CALLER_ORG, null);

        assertFailsWith(IllegalStateException.class,
                        service.completeInstall(INSTALLATION_ID, state, null));
        verifyNoInteractions(apiClient);
        verify(repository, never()).saveSync(any(), anyString());
    }

    @Test
    void rejectsAnUnknownOrConsumedState() {
        assertFailsWith(IllegalStateException.class,
                        service.completeInstall(INSTALLATION_ID, "never-staged", "good-code"));
        verifyNoInteractions(apiClient);
        verify(repository, never()).saveSync(any(), anyString());
    }

    @Test
    void rejectsAStateStagedForAnotherOrganization() {
        String state = stage("org-2", null);

        assertFailsWith(AuthorizationException.class,
                        service.completeInstall(INSTALLATION_ID, state, "good-code"));
        verifyNoInteractions(apiClient);
        verify(repository, never()).saveSync(any(), anyString());
    }

    private String stage(String orgId, String returnTo) {
        return stateService.stage(new StagedInstall()
                                          .setOrganizationId(orgId)
                                          .setReturnTo(returnTo));
    }

    private static void assertFailsWith(Class<? extends Throwable> expected,
                                        Future<GitHubInstallCompletion> future) {
        assertThrows(expected, future::await);
    }
}
