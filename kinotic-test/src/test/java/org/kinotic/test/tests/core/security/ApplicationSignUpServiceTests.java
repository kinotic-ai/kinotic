package org.kinotic.test.tests.core.security;

import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.exception.NotModifiedException;
import io.vertx.core.Future;
import io.vertx.core.Promise;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kinotic.authz.api.model.AuthzNameUtil;
import org.kinotic.authz.api.services.ObjectLockService;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.domain.api.exceptions.ExistingUserException;
import org.kinotic.domain.api.exceptions.UnverifiedEmailException;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.model.Tenant;
import org.kinotic.domain.api.model.TenantManagement;
import org.kinotic.domain.api.model.security.SignUpDetails;
import org.kinotic.domain.api.model.security.LoginProviderType;
import org.kinotic.domain.api.model.security.ApplicationLoginProvider;
import org.kinotic.domain.api.model.security.ApplicationOidcConfiguration;
import org.kinotic.domain.api.model.security.ClientRegistrationType;
import org.kinotic.domain.api.model.security.LoginScope;
import org.kinotic.common.api.oidc.OidcProviderType;
import org.kinotic.domain.api.model.security.OwnedOidcConfiguration;
import org.kinotic.domain.api.model.security.PasswordConfiguration;
import org.kinotic.domain.api.model.security.PendingApplicationSignUp;
import org.kinotic.domain.api.model.security.TenantOidcConfiguration;
import org.kinotic.domain.api.model.security.identity.ApplicationParticipantIdentity;
import org.kinotic.domain.api.model.security.participant.DefaultOrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.domain.api.services.security.ApplicationSignUpService;
import org.kinotic.domain.api.services.security.LocalAuthenticationService;
import org.kinotic.domain.api.services.security.PasswordConfigurationService;
import org.kinotic.domain.api.services.security.OidcConfigurationService;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.internal.api.repositories.PendingApplicationSignUpRepository;
import org.kinotic.domain.api.utils.AuthzGraphUtil;
import org.kinotic.management.api.services.ApplicationService;
import org.kinotic.management.api.services.TenantService;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.testcontainers.DockerClientFactory;
import org.kinotic.management.api.services.security.ApplicationAccessService;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.kinotic.domain.api.exceptions.ExistingTenantException;
import org.kinotic.authz.api.model.SubjectType;
import org.kinotic.authz.api.model.Subject;
import org.kinotic.authz.api.model.Resource;
import org.kinotic.authz.api.model.Grant;

import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies how people become users of an application: a user a provider signed up through Kinotic's registration
 * is the same user once the configuration switches to the application's own registration; a Microsoft email signs up
 * through a registration admitting every directory only when the token proves it; a person signing up at the
 * login of an application whose administrators manage its tenants founds the tenant of the company they name and
 * administers it, or leaves nothing behind when it cannot be made its administrator; a tenant's login admits new people into the tenant through the tenant's own providers only; and a sign-up with an email and a
 * password creates the user once the emailed token comes back with a password, at the application it was for.
 */
@SpringBootTest
public class ApplicationSignUpServiceTests extends KinoticTestBase {

    // a work directory, whose administrator sets its users' email claims; personal accounts live in Microsoft's own
    private static final String WORK_DIRECTORY = "4a6c1d2e-8b3f-4c5d-9e7f-0a1b2c3d4e5f";
    private static final String PERSONAL_ACCOUNTS = "9188040d-6c67-4c5b-b112-36a304b66dad";
    private static final String OPENFGA_CONTAINER = "openfga";
    private static final String UI_ORIGIN = "https://ui.example.test";

    @Autowired
    private ApplicationSignUpService signUps;

    @Autowired
    private ObjectLockService locks;

    @Autowired
    private OidcConfigurationService oidcConfigurations;

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private TenantService tenantService;

    @Autowired
    private ApplicationAccessService access;

    @Autowired
    private OrganizationService organizations;

    @Autowired
    private LocalAuthenticationService localAuthentication;

    @Autowired
    private PasswordConfigurationService passwords;

    @Autowired
    private PendingApplicationSignUpRepository pendingSignUps;

    @Autowired
    private ParticipantIdentityService identities;

    private Organization organization;
    private OrganizationParticipant administrator;

    @BeforeEach
    public void createOrganization() throws Exception {
        organization = await(organizations.create(new Organization().setName("Application sign-up " + suffix())
                                                                    .setDescription("Organization of one application sign-up test")));
        administrator = new DefaultOrganizationParticipant("signup-admin-" + suffix(), organization.getId(),
                                                           Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY, ParticipantConstants.PARTICIPANT_TYPE_USER,
                                                                  "displayName", "Sign-up Admin"),
                                                           List.of("ADMIN"));
    }

    private <T> Future<T> asAdministrator(Supplier<Future<T>> call) {
        return runAs(administrator, call);
    }

    @Test
    public void aUserSignedUpThroughKinoticsRegistrationSignsInThroughTheApplicationsOwn() throws Exception {
        String appId = "signup-app-" + suffix();
        LoginScope application = new LoginScope(await(asAdministrator(() -> applicationService.createApplicationIfNotExist(appId, "Switching application", TenantManagement.SYSTEM))), null);
        ApplicationOidcConfiguration microsoft = new ApplicationOidcConfiguration().setApplicationId(appId)
                                                                                   .setClientRegistrationType(ClientRegistrationType.MANAGED);
        microsoft.setOrganizationId(organization.getId())
                 .setCreateUserOnSignIn(true);
        microsoft.setName("Microsoft")
                 .setProvider(OidcProviderType.AZURE_AD)
                 .setEnabled(true);
        ApplicationOidcConfiguration managed = await(asAdministrator(() -> oidcConfigurations.save(microsoft, null)));

        String objectId = UUID.randomUUID().toString();
        String email = "switch-" + suffix() + "@example.test";
        // Microsoft gives each client registration a sub of its own for the same person
        ApplicationParticipantIdentity signedUp = await(signUps.findOrCreateOidcUser(application, managed,
                                                                                     entraClaims("sub-under-kinotic", WORK_DIRECTORY, objectId, email, true), null));
        assertNotNull(signedUp);
        assertEquals(email, signedUp.getEmail());
        assertNotNull(signedUp.getTenantId(), "a user the system's tenancy admits gets a tenant of its own");

        managed.setClientRegistrationType(ClientRegistrationType.OWN)
               .setProviderAccount("common")
               .setClientId("switching-entra-client");
        ApplicationOidcConfiguration own = await(asAdministrator(() -> oidcConfigurations.save(managed, "switching-secret")));
        ApplicationParticipantIdentity signedIn = await(signUps.findOrCreateOidcUser(application, own,
                                                                                     entraClaims("sub-under-own", WORK_DIRECTORY, objectId, email, true), null));
        assertEquals(signedUp.getId(), signedIn.getId());

        // switched back to its own registration with no client of its own, it would list a provider that always fails
        own.setClientRegistrationType(ClientRegistrationType.OWN).setClientId(null);
        assertInstanceOf(IllegalArgumentException.class, failure(() -> oidcConfigurations.save(own, null)));
    }

    @Test
    public void aMicrosoftEmailSignsUpThroughEveryDirectoryOnlyWhenTheTokenProvesIt() throws Exception {
        String appId = "signup-app-" + suffix();
        LoginScope application = new LoginScope(await(asAdministrator(() -> applicationService.createApplicationIfNotExist(appId, "Entra application", TenantManagement.SYSTEM))), null);
        ApplicationOidcConfiguration microsoft = new ApplicationOidcConfiguration().setApplicationId(appId)
                                                                                   .setClientRegistrationType(ClientRegistrationType.MANAGED);
        microsoft.setOrganizationId(organization.getId())
                 .setCreateUserOnSignIn(true);
        // a client id left from the organization's own registration, with no directory, does not stop Kinotic's being used
        microsoft.setName("Microsoft")
                 .setProvider(OidcProviderType.AZURE_AD)
                 .setClientId("leftover-entra-client")
                 .setEnabled(true);
        ApplicationOidcConfiguration managed = await(asAdministrator(() -> oidcConfigurations.save(microsoft, null)));

        // any directory's administrator sets its users' email, so a bare Entra email would hold the address against its owner
        String claimed = "claimed-" + suffix() + "@example.test";
        assertInstanceOf(UnverifiedEmailException.class,
                         failure(() -> signUps.findOrCreateOidcUser(application, managed,
                                                                    entraClaims("sub-" + suffix(), WORK_DIRECTORY, UUID.randomUUID().toString(), claimed, false), null)));
        assertNull(await(identities.findApplicationUserByEmail(claimed, organization.getId(), appId)));

        // a personal account's email is Microsoft's to verify, and xms_edov proves a work directory's
        String personal = "personal-" + suffix() + "@example.test";
        assertEquals(personal, await(signUps.findOrCreateOidcUser(application, managed,
                                                                  entraClaims("sub-" + suffix(), PERSONAL_ACCOUNTS, UUID.randomUUID().toString(), personal, false), null)).getEmail());
        String domainOwned = "owned-" + suffix() + "@example.test";
        assertEquals(domainOwned, await(signUps.findOrCreateOidcUser(application, managed,
                                                                     entraClaims("sub-" + suffix(), WORK_DIRECTORY, UUID.randomUUID().toString(), domainOwned, true), null)).getEmail());

        // a registration of the organization's own naming one directory trusts that directory's administrator
        ApplicationOidcConfiguration ownDirectory = new ApplicationOidcConfiguration().setApplicationId(appId);
        ownDirectory.setOrganizationId(organization.getId())
                    .setProviderAccount(WORK_DIRECTORY)
                    .setCreateUserOnSignIn(true);
        ownDirectory.setName("Acme Entra")
                    .setProvider(OidcProviderType.AZURE_AD)
                    .setClientId("acme-entra-client")
                    .setEnabled(true);
        ApplicationOidcConfiguration acme = await(asAdministrator(() -> oidcConfigurations.save(ownDirectory, "acme-entra-secret")));
        String employee = "employee-" + suffix() + "@example.test";
        assertEquals(employee, await(signUps.findOrCreateOidcUser(application, acme,
                                                                  entraClaims("sub-" + suffix(), WORK_DIRECTORY, UUID.randomUUID().toString(), employee, false), null)).getEmail());
    }

    @Test
    public void newPeopleSignUpOnlyWhereTheyGetATenant() throws Exception {
        String appId = "signup-app-" + suffix();
        Application application = await(asAdministrator(() -> applicationService.createApplicationIfNotExist(appId, "Tenanted application", null)));
        Tenant globex = await(asAdministrator(() -> tenantService.createTenantIfNotExist(appId, "Globex", "A customer")));
        LoginScope atApplication = new LoginScope(application, null);
        LoginScope atGlobex = new LoginScope(application, globex.getId());
        ApplicationOidcConfiguration appGoogle = await(asAdministrator(() -> oidcConfigurations.save(google(new ApplicationOidcConfiguration().setApplicationId(appId)), null)));
        TenantOidcConfiguration tenantGoogle = await(asAdministrator(() -> oidcConfigurations.save(google(new TenantOidcConfiguration().setApplicationId(appId)
                                                                                                                                         .setTenantId(globex.getId())), null)));
        await(oidcConfigurations.syncIndex());

        // the application's tenants are its administrators', so a person signing up at its own login names the
        // company they found a tenant for, and a sign-in naming none signs no one up
        assertEquals(List.of(new ApplicationLoginProvider(appGoogle.getId(), LoginProviderType.OIDC, appGoogle.getName(), OidcProviderType.GOOGLE, true)),
                     await(signUps.findLoginProviders(atApplication)));
        assertNull(await(signUps.findOrCreateOidcUser(atApplication, appGoogle, googleClaims("app-" + suffix()), null)));
        ApplicationParticipantIdentity founder = await(signUps.findOrCreateOidcUser(atApplication, appGoogle, googleClaims("founder-" + suffix()), " Initech Inc. "));
        assertEquals("initech-inc", founder.getTenantId());
        assertEquals("Initech Inc.", await(asAdministrator(() -> tenantService.findById(appId, "initech-inc"))).getName());
        // the founder administers the tenant
        assertEquals(List.of(new Grant(AuthzNameUtil.grantId("tenant.admin", "user:" + founder.getId()), "tenant.admin",
                                       new Subject(SubjectType.USER, founder.getId()), new Resource(AuthzConstants.TENANT_TYPE, "initech-inc"))),
                     await(asAdministrator(() -> access.findGrants(appId, new Resource(AuthzConstants.TENANT_TYPE, "initech-inc")))));
        // a company that has signed up, or was created by the organization, is not founded again, and its second
        // founder is not created
        Map<String, Object> second = googleClaims("second-" + suffix());
        assertInstanceOf(ExistingTenantException.class, failure(() -> signUps.findOrCreateOidcUser(atApplication, appGoogle, second, "initech inc")));
        assertInstanceOf(ExistingTenantException.class, failure(() -> signUps.findOrCreateOidcUser(atApplication, appGoogle, second, "Globex")));
        assertNull(await(identities.findApplicationUserByEmail((String) second.get("email"), organization.getId(), appId)));
        // a tenant's provider signs people up into its tenant only, so at the application's login it signs no one up
        assertNull(await(signUps.findOrCreateOidcUser(atApplication, tenantGoogle, googleClaims("app-tenant-" + suffix()), "Hooli")));
        // its password signs new people up as its provider does, with the company named when the sign-up completes
        PasswordConfiguration appPassword = await(asAdministrator(() -> passwords.save(password(appId, null).setCreateUserOnSignIn(true))));
        assertEquals(new ApplicationLoginProvider(appPassword.getId(), LoginProviderType.PASSWORD, PasswordConfiguration.NAME, null, true),
                     await(signUps.findLoginProviders(atApplication)).getFirst());
        String email = "founder-" + suffix() + "@example.test";
        await(signUps.initiatePasswordSignUp(atApplication, email, UI_ORIGIN));
        String token = pendingFor(email).getFirst().getVerificationToken();
        assertInstanceOf(IllegalArgumentException.class,
                         assertThrows(RuntimeException.class, () -> signUps.completePasswordSignUp(atApplication, token, "a-good-password", new SignUpDetails("Pat", null))));
        assertInstanceOf(ExistingTenantException.class,
                         failure(() -> signUps.completePasswordSignUp(atApplication, token, "a-good-password", new SignUpDetails("Pat", "Initech Inc"))));
        ApplicationParticipantIdentity byPassword = await(signUps.completePasswordSignUp(atApplication, token, "a-good-password", new SignUpDetails("Pat", "Umbrella")));
        assertEquals("umbrella", byPassword.getTenantId());
        assertEquals(1, await(asAdministrator(() -> access.findGrants(appId, new Resource(AuthzConstants.TENANT_TYPE, "umbrella")))).size());

        // the tenant's own provider signs people up into the tenant, and the application's provider and password do not there
        List<ApplicationLoginProvider> tenantProviders = await(signUps.findLoginProviders(atGlobex));
        assertEquals(LoginProviderType.PASSWORD, tenantProviders.getFirst().type());
        assertEquals(List.of(false, true, false), tenantProviders.stream().map(ApplicationLoginProvider::signUp).toList());
        String tenantSubject = "tenant-" + suffix();
        ApplicationParticipantIdentity tenantUser = await(signUps.findOrCreateOidcUser(atGlobex, tenantGoogle, googleClaims(tenantSubject), null));
        assertEquals(globex.getId(), tenantUser.getTenantId());
        assertNull(await(signUps.findOrCreateOidcUser(atGlobex, appGoogle, googleClaims("tenant-app-" + suffix()), null)));
        // the tenant's user signs in again as the same user
        assertEquals(tenantUser.getId(), await(signUps.findOrCreateOidcUser(atGlobex, tenantGoogle, googleClaims(tenantSubject), null)).getId());
    }

    @Test
    public void aFounderWhoCannotBeMadeAdministratorLeavesNothingBehindAndSignsUpAgain() throws Exception {
        String appId = "signup-app-" + suffix();
        Application application = await(asAdministrator(() -> applicationService.createApplicationIfNotExist(appId, "Interrupted application", null)));
        LoginScope scope = new LoginScope(application, null);
        ApplicationOidcConfiguration google = await(asAdministrator(() -> oidcConfigurations.save(google(new ApplicationOidcConfiguration().setApplicationId(appId)), null)));
        String subject = "interrupted-" + suffix();
        Map<String, Object> claims = googleClaims(subject);
        Resource tenant = new Resource(AuthzConstants.TENANT_TYPE, "initech");

        // the grant takes this lock, so the sign-up waits at its last step, its user created, until the engine is down
        String binding = AuthzNameUtil.bindingObject(AuthzGraphUtil.authzObject(organization.getId(), tenant), "tenant.admin");
        Promise<Void> engineDown = Promise.promise();
        Promise<Void> locked = Promise.promise();
        Future<Void> holding = locks.exclusively(binding, () -> {
            locked.complete();
            return engineDown.future();
        });
        await(locked.future());
        DockerClient docker = DockerClientFactory.instance().client();
        try {
            Future<ApplicationParticipantIdentity> interrupted = signUps.findOrCreateOidcUser(scope, google, claims, "Initech");
            assertTrue(holdsWithin(() -> await(identities.findApplicationUserByOidcIdentity(google.getId(), subject, organization.getId(), appId)) != null),
                       "the sign-up creates its user before it grants the role");
            docker.stopContainerCmd(OPENFGA_CONTAINER).exec();
            assertFalse(interrupted.isComplete(), "the sign-up waits to grant the role");
            engineDown.complete();
            await(holding);
            assertThrows(ExecutionException.class, () -> await(interrupted));

            assertNull(await(identities.findApplicationUserByEmail((String) claims.get("email"), organization.getId(), appId)));
            assertNull(await(identities.findApplicationUserByOidcIdentity(google.getId(), subject, organization.getId(), appId)));
            assertNull(await(asAdministrator(() -> tenantService.findById(appId, "initech"))));
        } finally {
            engineDown.tryComplete();
            try {
                docker.startContainerCmd(OPENFGA_CONTAINER).exec();
            } catch (NotModifiedException e) {
                // the test failed before it stopped the engine
            }
            assertTrue(holdsWithin(() -> "healthy".equals(docker.inspectContainerCmd(OPENFGA_CONTAINER).exec().getState().getHealth().getStatus())),
                       "the engine is back for the tests that follow");
        }

        ApplicationParticipantIdentity founder = await(signUps.findOrCreateOidcUser(scope, google, claims, "Initech"));
        assertEquals("initech", founder.getTenantId());
        assertEquals(List.of(new Subject(SubjectType.USER, founder.getId())),
                     await(asAdministrator(() -> access.findGrants(appId, tenant))).stream().map(Grant::subject).toList());
    }

    private static boolean holdsWithin(Callable<Boolean> condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(25);
        boolean ret = condition.call();
        while (!ret && System.nanoTime() < deadline) {
            Thread.sleep(50);
            ret = condition.call();
        }
        return ret;
    }

    @Test
    public void aPasswordSignUpCreatesTheUserOnceTheEmailIsVerified() throws Exception {
        String appId = "signup-app-" + suffix();
        Application application = await(asAdministrator(() -> applicationService.createApplicationIfNotExist(appId, "Password application", TenantManagement.SYSTEM)));
        String email = "password-" + suffix() + "@example.test";
        assertInstanceOf(IllegalStateException.class, failure(() -> signUps.initiatePasswordSignUp(new LoginScope(application, null), email, UI_ORIGIN)));

        await(asAdministrator(() -> passwords.save(password(appId, null).setCreateUserOnSignIn(true))));
        LoginScope scope = new LoginScope(application, null);
        assertTrue(await(signUps.findLoginProviders(scope)).getFirst().signUp());
        // the email is matched and stored trimmed and lowercased, and with email disabled the link is returned
        String firstLink = await(signUps.initiatePasswordSignUp(scope, "  " + email.toUpperCase(Locale.ROOT) + " ", UI_ORIGIN));
        List<PendingApplicationSignUp> pending = pendingFor(email);
        assertEquals(1, pending.size());
        String first = pending.getFirst().getVerificationToken();
        assertEquals(verificationLink(first), firstLink);

        // while the link is valid, a repeated request returns it again and makes no other
        assertEquals(firstLink, await(signUps.initiatePasswordSignUp(scope, email, UI_ORIGIN)));
        assertEquals(List.of(first), tokens(pendingFor(email)));
        // once it has expired, a request makes a new link in its place
        await(pendingSignUps.saveSync(pending.getFirst().setExpiresAt(new Date(System.currentTimeMillis() - 60_000))));
        String renewedLink = await(signUps.initiatePasswordSignUp(scope, email, UI_ORIGIN));
        List<String> renewed = tokens(pendingFor(email));
        assertEquals(1, renewed.size());
        assertNotEquals(first, renewed.getFirst());
        String token = renewed.getFirst();
        assertEquals(verificationLink(token), renewedLink);

        // a tenant's login signs no one up, and a token carried to another application's host signs up no one there
        assertInstanceOf(IllegalStateException.class, failure(() -> signUps.completePasswordSignUp(new LoginScope(scope.application(), "a-tenant"), token, "a-good-password", new SignUpDetails(null, null))));
        String otherId = "another-app-" + suffix();
        Application other = await(asAdministrator(() -> applicationService.createApplicationIfNotExist(otherId, "Another password application", TenantManagement.SYSTEM)));
        await(asAdministrator(() -> passwords.save(password(otherId, null).setCreateUserOnSignIn(true))));
        LoginScope atOther = new LoginScope(other, null);
        assertInstanceOf(IllegalArgumentException.class, failure(() -> signUps.completePasswordSignUp(atOther, token, "a-good-password", new SignUpDetails(null, null))));
        // an absent password, or a name past 200 characters, is refused as an invalid request
        assertInstanceOf(IllegalArgumentException.class, assertThrows(RuntimeException.class, () -> signUps.completePasswordSignUp(scope, token, null, new SignUpDetails(null, null))));
        assertInstanceOf(IllegalArgumentException.class, assertThrows(RuntimeException.class,
                                                                      () -> signUps.completePasswordSignUp(scope, token, "a-good-password", new SignUpDetails("n".repeat(201), null))));

        // the name is chosen by the person who holds the email, when they complete the sign-up, and two completions
        // presenting the token at once create one user
        Future<ApplicationParticipantIdentity> completion = signUps.completePasswordSignUp(scope, token, "a-good-password", new SignUpDetails("Pat Signs Up", null));
        Future<ApplicationParticipantIdentity> concurrent = signUps.completePasswordSignUp(scope, token, "a-good-password", new SignUpDetails("Pat Signs Up", null));
        Future.join(completion, concurrent).toCompletionStage().toCompletableFuture().handle((v, e) -> null).get(30, TimeUnit.SECONDS);
        assertTrue(completion.succeeded() ^ concurrent.succeeded(), "exactly one completion creates the user");
        // the other is refused as a token in use or already consumed, whichever point the first had reached
        assertInstanceOf(IllegalArgumentException.class, (completion.failed() ? completion : concurrent).cause());
        ApplicationParticipantIdentity user = completion.succeeded() ? completion.result() : concurrent.result();
        assertEquals(email, user.getEmail());
        assertEquals("Pat Signs Up", user.getDisplayName());
        assertNotNull(user.getTenantId());
        assertEquals(user.getId(), await(localAuthentication.authenticateApplicationUser(email, "a-good-password", organization.getId(), appId)).getId());
        assertInstanceOf(IllegalArgumentException.class, failure(() -> signUps.completePasswordSignUp(scope, token, "a-good-password", new SignUpDetails(null, null))));

        // with email disabled, an email that has a user is refused, and no link is made for it
        assertInstanceOf(ExistingUserException.class, failure(() -> signUps.initiatePasswordSignUp(scope, email, UI_ORIGIN)));
        assertTrue(pendingFor(email).isEmpty());
    }

    @Test
    public void aUsersPasswordSignsInOnceItsOwnLoginTakesOne() throws Exception {
        String appId = "password-app-" + suffix();
        await(asAdministrator(() -> applicationService.createApplicationIfNotExist(appId, "Password sign-in application", null)));
        Tenant globex = await(asAdministrator(() -> tenantService.createTenantIfNotExist(appId, "Globex", "A customer")));
        Tenant initech = await(asAdministrator(() -> tenantService.createTenantIfNotExist(appId, "Initech", "Another customer")));
        String atGlobex = applicationUser(appId, globex.getId());
        String atInitech = applicationUser(appId, initech.getId());

        assertNull(await(localAuthentication.authenticateApplicationUser(atGlobex, "a-good-password", organization.getId(), appId)));

        // a tenant's own configuration takes the password of the tenant's users alone, whichever login they name
        await(asAdministrator(() -> passwords.save(password(appId, globex.getId()))));
        assertNotNull(await(localAuthentication.authenticateApplicationUser(atGlobex, "a-good-password", organization.getId(), appId)));
        assertNull(await(localAuthentication.authenticateApplicationUser(atInitech, "a-good-password", organization.getId(), appId)));

        // the application's takes every tenant's users' passwords
        await(asAdministrator(() -> passwords.save(password(appId, globex.getId()).setEnabled(false))));
        await(asAdministrator(() -> passwords.save(password(appId, null))));
        assertNotNull(await(localAuthentication.authenticateApplicationUser(atGlobex, "a-good-password", organization.getId(), appId)));
        assertNotNull(await(localAuthentication.authenticateApplicationUser(atInitech, "a-good-password", organization.getId(), appId)));

        // sign-up gives a new user a tenant of its own, so only the application's own configuration takes it
        assertInstanceOf(IllegalArgumentException.class, failure(() -> passwords.save(password(appId, globex.getId()).setCreateUserOnSignIn(true))));
        assertInstanceOf(IllegalArgumentException.class, failure(() -> passwords.save(password(null, null).setCreateUserOnSignIn(true))));

        // a tenant, and an application, created again under the same id start with no password sign-in
        await(asAdministrator(() -> tenantService.deleteById(appId, globex.getId())));
        assertNull(await(passwords.findById(PasswordConfiguration.idOf(organization.getId(), appId, globex.getId()), organization.getId())));
        await(asAdministrator(() -> applicationService.deleteById(appId)));
        assertNull(await(passwords.findById(PasswordConfiguration.idOf(organization.getId(), appId, null), organization.getId())));
    }

    // a user of the application's tenant tenantId, with the password a-good-password; returns its email
    private String applicationUser(String applicationId, String tenantId) throws Exception {
        String email = "tenant-user-" + suffix() + "@example.test";
        ApplicationParticipantIdentity user = new ApplicationParticipantIdentity();
        user.setOrganizationId(organization.getId())
            .setApplicationId(applicationId)
            .setTenantId(tenantId);
        user.setEmail(email).setDisplayName("Pat Tenant");
        await(identities.createUser(user, "a-good-password"));
        return email;
    }

    private PasswordConfiguration password(String applicationId, String tenantId) {
        return new PasswordConfiguration().setOrganizationId(organization.getId())
                                          .setApplicationId(applicationId)
                                          .setTenantId(tenantId)
                                          .setEnabled(true);
    }

    private static List<String> tokens(List<PendingApplicationSignUp> pending) {
        return pending.stream().map(PendingApplicationSignUp::getVerificationToken).toList();
    }

    private static String verificationLink(String token) {
        return UI_ORIGIN + "/signup/verify?token=" + token;
    }

    private List<PendingApplicationSignUp> pendingFor(String email) throws Exception {
        await(pendingSignUps.syncIndex());
        return await(pendingSignUps.findAll(Pageable.ofSize(1000))).getContent().stream()
                                                                    .filter(pending -> email.equals(pending.getEmail()))
                                                                    .toList();
    }

    private <C extends OwnedOidcConfiguration> C google(C configuration) {
        configuration.setOrganizationId(organization.getId())
                     .setCreateUserOnSignIn(true);
        configuration.setName("Google")
                     .setProvider(OidcProviderType.GOOGLE)
                     .setClientId("signup-google-client")
                     .setEnabled(true);
        return configuration;
    }

    private static Map<String, Object> entraClaims(String sub, String directory, String objectId, String email, boolean domainOwnerVerified) {
        return Map.of("sub", sub, "tid", directory, "oid", objectId, "email", email, "name", "Pat Switch", "xms_edov", domainOwnerVerified);
    }

    private Map<String, Object> googleClaims(String sub) {
        return Map.of("sub", sub, "email", sub + "@example.test", "email_verified", true, "name", "Pat Google");
    }

    private Throwable failure(Supplier<Future<?>> call) {
        return assertThrows(ExecutionException.class, () -> await(asAdministrator(call::get))).getCause();
    }
}
