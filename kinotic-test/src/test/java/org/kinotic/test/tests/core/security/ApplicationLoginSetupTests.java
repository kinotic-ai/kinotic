package org.kinotic.test.tests.core.security;

import io.vertx.core.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kinotic.common.api.oidc.OidcProviderType;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.model.TenantManagement;
import org.kinotic.domain.api.model.security.ApplicationLoginProvider;
import org.kinotic.domain.api.model.security.ApplicationOidcConfiguration;
import org.kinotic.domain.api.model.security.ClientRegistrationType;
import org.kinotic.domain.api.model.security.LoginProviderType;
import org.kinotic.domain.api.model.security.PasswordConfiguration;
import org.kinotic.domain.api.model.security.participant.DefaultOrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.domain.api.services.security.OidcConfigurationService;
import org.kinotic.management.api.services.ApplicationService;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies how an organization sets up an application's login through {@link ApplicationService}: an email and a
 * password, with sign-up only where the system manages the application's tenants, and a provider signing in through
 * Kinotic's registration, offered once however often it is asked for and refused for a kind Kinotic holds no
 * registration with.
 */
@SpringBootTest
public class ApplicationLoginSetupTests extends KinoticTestBase {

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private OidcConfigurationService oidcConfigurations;

    @Autowired
    private OrganizationService organizations;

    private OrganizationParticipant administrator;

    @BeforeEach
    public void createOrganization() throws Exception {
        Organization organization = await(organizations.create(new Organization().setName("Login setup " + suffix())
                                                                                .setDescription("Organization of one login setup test")));
        administrator = new DefaultOrganizationParticipant("login-setup-admin-" + suffix(), organization.getId(),
                                                           Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY, ParticipantConstants.PARTICIPANT_TYPE_USER,
                                                                  "displayName", "Login Setup Admin"),
                                                           List.of("ADMIN"));
    }

    @Test
    public void aPasswordLoginSignsPeopleUpOnlyWhereTheSystemManagesTenants() throws Exception {
        String appId = "login-setup-app-" + suffix();
        await(asAdministrator(() -> applicationService.createApplicationIfNotExist(appId, "Password application", TenantManagement.SYSTEM)));

        PasswordConfiguration saved = await(asAdministrator(() -> applicationService.savePasswordLogin(appId, true)));
        assertTrue(saved.isEnabled());
        assertTrue(saved.isCreateUserOnSignIn());
        assertEquals(administrator.getOrganizationId(), saved.getOrganizationId());

        List<ApplicationLoginProvider> methods = await(asAdministrator(() -> applicationService.getLoginMethods(appId)));
        assertEquals(1, methods.size());
        assertEquals(LoginProviderType.PASSWORD, methods.getFirst().type());
        assertTrue(methods.getFirst().signUp());

        // saving again replaces the login's one email and password sign-in
        assertFalse(await(asAdministrator(() -> applicationService.savePasswordLogin(appId, false))).isCreateUserOnSignIn());
        assertFalse(await(asAdministrator(() -> applicationService.getLoginMethods(appId))).getFirst().signUp());

        String administeredAppId = "login-setup-app-" + suffix();
        await(asAdministrator(() -> applicationService.createApplicationIfNotExist(administeredAppId, "Administered application",
                                                                                   TenantManagement.TENANT_ADMINISTRATORS)));
        assertInstanceOf(IllegalArgumentException.class, failure(() -> applicationService.savePasswordLogin(administeredAppId, true)));
        assertFalse(await(asAdministrator(() -> applicationService.savePasswordLogin(administeredAppId, false))).isCreateUserOnSignIn());
    }

    @Test
    public void aManagedProviderIsOfferedAtTheApplicationsLoginOnce() throws Exception {
        String appId = "login-setup-app-" + suffix();
        await(asAdministrator(() -> applicationService.createApplicationIfNotExist(appId, "Managed application", TenantManagement.SYSTEM)));

        ApplicationOidcConfiguration created = await(asAdministrator(() -> applicationService.createManagedLoginProviderIfNotExist(appId, OidcProviderType.GOOGLE, true)));
        assertEquals(ClientRegistrationType.MANAGED, created.getClientRegistrationType());
        assertEquals(administrator.getOrganizationId(), created.getOrganizationId());
        assertEquals(appId, created.getApplicationId());
        assertEquals("Google", created.getName());
        assertTrue(created.isEnabled());
        assertTrue(created.isCreateUserOnSignIn());

        // the check for an existing provider is a search, which sees the write only once the index has refreshed
        await(oidcConfigurations.syncIndex());
        ApplicationOidcConfiguration again = await(asAdministrator(() -> applicationService.createManagedLoginProviderIfNotExist(appId, OidcProviderType.GOOGLE, false)));
        assertEquals(created.getId(), again.getId());
        assertTrue(again.isCreateUserOnSignIn());

        List<ApplicationLoginProvider> methods = await(asAdministrator(() -> applicationService.getLoginMethods(appId)));
        assertEquals(1, methods.size());
        assertEquals(created.getId(), methods.getFirst().configurationId());
        assertEquals(LoginProviderType.OIDC, methods.getFirst().type());
        assertTrue(methods.getFirst().signUp());

        // Kinotic holds no registration with Okta, so an application signs in with it only through a client of its own
        assertInstanceOf(IllegalArgumentException.class,
                         failure(() -> applicationService.createManagedLoginProviderIfNotExist(appId, OidcProviderType.OKTA, false)));
    }

    private <T> Future<T> asAdministrator(Supplier<Future<T>> call) {
        return runAs(administrator, call);
    }

    private Throwable failure(Supplier<Future<?>> call) {
        return assertThrows(ExecutionException.class, () -> await(asAdministrator(call::get))).getCause();
    }
}
