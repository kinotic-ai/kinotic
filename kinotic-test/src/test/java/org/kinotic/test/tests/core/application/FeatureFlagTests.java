package org.kinotic.test.tests.core.application;

import io.vertx.core.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kinotic.app.api.services.ApplicationFeatureFlagService;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.domain.api.model.FeatureFlag;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.model.Tenant;
import org.kinotic.domain.api.model.TenantManagement;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.kinotic.domain.api.model.security.participant.DefaultApplicationParticipant;
import org.kinotic.domain.api.model.security.participant.DefaultOrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.DefaultSystemParticipant;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.management.api.services.ApplicationService;
import org.kinotic.management.api.services.OrganizationFeatureFlagService;
import org.kinotic.management.api.services.TenantService;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies feature flags: the most specific flag of a name decides for a scope, the tenant's over the application's
 * over the organization's over the system's, as the organization reads it, as an application's user does, and as a
 * microservice of the organization's applications does for an application and a tenant it names, which must be the
 * organization's; a feature no flag names is off; a save replaces its scope's flag of the name and keeps its id and creation time; a
 * name holds only ASCII letters, digits, {@code .}, {@code _} and {@code -}; a name starting with {@code kinotic.} is
 * the system's alone; an organization neither reads nor deletes another's
 * flags; a flag names an application and a tenant of the organization's; and deleting a tenant deletes its flags.
 */
@SpringBootTest
public class FeatureFlagTests extends KinoticTestBase {

    @Autowired
    private OrganizationFeatureFlagService organizationFeatureFlags;

    @Autowired
    private ApplicationFeatureFlagService applicationFeatureFlags;

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private TenantService tenantService;

    @Autowired
    private OrganizationService organizations;

    // every test keeps its flags in an organization of its own, and names the system's flags it saves uniquely
    private Organization organization;
    private OrganizationParticipant administrator;

    @BeforeEach
    public void createOrganization() throws Exception {
        organization = await(organizations.create(new Organization().setName("Feature flags " + suffix())
                                                                    .setDescription("Organization of one feature flag test")));
        administrator = administratorOf(organization);
    }

    @Test
    public void theMostSpecificFlagDecides() throws Exception {
        String appId = await(asAdministrator(() -> applicationService.createApplicationIfNotExist("Flags " + suffix(), "Has flags", TenantManagement.TENANT_ADMINISTRATORS))).getId();
        Tenant globex = await(asAdministrator(() -> tenantService.createTenantIfNotExist(appId, "Globex", "Gets the feature turned off")));
        Tenant initech = await(asAdministrator(() -> tenantService.createTenantIfNotExist(appId, "Initech", "Sets no flag of its own")));
        String name = "test.layered-" + suffix();

        await(asSystem(() -> organizationFeatureFlags.save(flag(name, null, null, true))));
        assertTrue(await(asAdministrator(() -> organizationFeatureFlags.isEnabled(name, null, null))));

        await(asAdministrator(() -> organizationFeatureFlags.save(flag(name, null, null, false))));
        assertFalse(await(asAdministrator(() -> organizationFeatureFlags.isEnabled(name, null, null))));
        assertFalse(await(asAdministrator(() -> organizationFeatureFlags.isEnabled(name, appId, null))));

        await(asAdministrator(() -> organizationFeatureFlags.save(flag(name, appId, null, true))));
        await(asAdministrator(() -> organizationFeatureFlags.save(flag(name, appId, globex.getId(), false))));
        assertFalse(await(asAdministrator(() -> organizationFeatureFlags.isEnabled(name, null, null))));
        assertTrue(await(asAdministrator(() -> organizationFeatureFlags.isEnabled(name, appId, null))));
        assertTrue(await(asAdministrator(() -> organizationFeatureFlags.isEnabled(name, appId, initech.getId()))));
        assertFalse(await(asAdministrator(() -> organizationFeatureFlags.isEnabled(name, appId, globex.getId()))));

        assertEquals(Boolean.FALSE, await(asAdministrator(() -> organizationFeatureFlags.findAllEnabled(appId, globex.getId()))).get(name));
        assertEquals(Boolean.TRUE, await(asAdministrator(() -> organizationFeatureFlags.findAllEnabled(appId, initech.getId()))).get(name));

        // an application's users read the flags of their own tenant
        ApplicationParticipant globexUser = user(appId, globex.getId());
        ApplicationParticipant initechUser = user(appId, initech.getId());
        assertFalse(await(runAs(globexUser, () -> applicationFeatureFlags.isEnabled(name))));
        assertTrue(await(runAs(initechUser, () -> applicationFeatureFlags.isEnabled(name))));
        assertEquals(Boolean.FALSE, await(runAs(globexUser, () -> applicationFeatureFlags.findAllEnabled())).get(name));
        assertEquals(Boolean.TRUE, await(runAs(initechUser, () -> applicationFeatureFlags.findAllEnabled())).get(name));

        // a microservice of the organization's applications names the application and the tenant it decides for
        assertFalse(await(asAdministrator(() -> applicationFeatureFlags.isEnabledFor(name, appId, globex.getId()))));
        assertTrue(await(asAdministrator(() -> applicationFeatureFlags.isEnabledFor(name, appId, initech.getId()))));
        assertTrue(await(asAdministrator(() -> applicationFeatureFlags.isEnabledFor(name, appId, null))));
        assertEquals(Boolean.FALSE, await(asAdministrator(() -> applicationFeatureFlags.findAllEnabledFor(appId, globex.getId()))).get(name));
        ExecutionException notTheOrganizations = assertThrows(ExecutionException.class,
                                                              () -> await(asAdministrator(() -> applicationFeatureFlags.isEnabledFor(name, "no-such-app-" + suffix(), null))));
        assertInstanceOf(IllegalArgumentException.class, notTheOrganizations.getCause());

        // without the organization's flags, the system's decides again
        await(asAdministrator(() -> organizationFeatureFlags.deleteById(FeatureFlag.idOf(organization.getId(), null, null, name))));
        assertTrue(await(asAdministrator(() -> organizationFeatureFlags.isEnabled(name, null, null))));

        await(asSystem(() -> organizationFeatureFlags.deleteById(FeatureFlag.idOf(DomainUtil.SYSTEM_ID, null, null, name))));
        assertFalse(await(asAdministrator(() -> organizationFeatureFlags.isEnabled(name, null, null))));
    }

    @Test
    public void aFeatureNoFlagNamesIsOff() throws Exception {
        String name = "test.unset-" + suffix();
        assertFalse(await(asAdministrator(() -> organizationFeatureFlags.isEnabled(name, null, null))));
        assertFalse(await(asAdministrator(() -> organizationFeatureFlags.findAllEnabled(null, null))).containsKey(name));
    }

    @Test
    public void aSaveReplacesTheScopesFlagOfTheName() throws Exception {
        String name = "test.replaced-" + suffix();
        FeatureFlag first = await(asAdministrator(() -> organizationFeatureFlags.save(flag(name, null, null, true).setId("ignored"))));
        assertEquals(organization.getId() + ":::" + name, first.getId());

        FeatureFlag second = await(asAdministrator(() -> organizationFeatureFlags.save(flag(name, null, null, false))));
        assertEquals(first.getId(), second.getId());
        assertEquals(first.getCreated(), second.getCreated());
        assertEquals(1L, await(asAdministrator(() -> organizationFeatureFlags.findAll(Pageable.ofSize(10)))).getTotalElements());
        assertFalse(await(asAdministrator(() -> organizationFeatureFlags.isEnabled(name, null, null))));
    }

    @Test
    public void kinoticsOwnNamesAreTheSystems() throws Exception {
        String name = FeatureFlag.RESERVED_NAME_PREFIX + "test-" + suffix();
        ExecutionException refused = assertThrows(ExecutionException.class,
                                                  () -> await(asAdministrator(() -> organizationFeatureFlags.save(flag(name, null, null, true)))));
        assertInstanceOf(IllegalArgumentException.class, refused.getCause());

        await(asSystem(() -> organizationFeatureFlags.save(flag(name, null, null, true))));
        try {
            assertTrue(await(asAdministrator(() -> organizationFeatureFlags.isEnabled(name, null, null))));
        } finally {
            await(asSystem(() -> organizationFeatureFlags.deleteById(FeatureFlag.idOf(DomainUtil.SYSTEM_ID, null, null, name))));
        }
    }

    @Test
    public void aNameHoldsOnlyAsciiLettersDigitsAndPunctuation() {
        for (String name : List.of("checkout:newFlow", "checkout newFlow", "中".repeat(10), "a".repeat(FeatureFlag.MAX_NAME_LENGTH + 1))) {
            ExecutionException refused = assertThrows(ExecutionException.class,
                                                      () -> await(asAdministrator(() -> organizationFeatureFlags.save(flag(name, null, null, true)))));
            assertInstanceOf(IllegalArgumentException.class, refused.getCause());
        }
    }

    @Test
    public void anOrganizationReachesNoOtherOrganizationsFlags() throws Exception {
        Organization other = await(organizations.create(new Organization().setName("Other flags " + suffix())
                                                                          .setDescription("Keeps a flag of its own")));
        OrganizationParticipant otherAdministrator = administratorOf(other);
        String name = "test.private-" + suffix();
        FeatureFlag otherFlag = await(runAs(otherAdministrator, () -> organizationFeatureFlags.save(flag(name, null, null, true))));

        assertFalse(await(asAdministrator(() -> organizationFeatureFlags.isEnabled(name, null, null))));
        assertEquals(0L, await(asAdministrator(() -> organizationFeatureFlags.findAll(Pageable.ofSize(10)))).getTotalElements());

        await(asAdministrator(() -> organizationFeatureFlags.deleteById(otherFlag.getId())));
        assertTrue(await(runAs(otherAdministrator, () -> organizationFeatureFlags.isEnabled(name, null, null))));
    }

    @Test
    public void aFlagNamesAnApplicationAndATenantOfTheOrganizations() throws Exception {
        String name = "test.scoped-" + suffix();
        ExecutionException noApplication = assertThrows(ExecutionException.class,
                                                        () -> await(asAdministrator(() -> organizationFeatureFlags.save(flag(name, "no-such-app-" + suffix(), null, true)))));
        assertInstanceOf(IllegalArgumentException.class, noApplication.getCause());

        String appId = await(asAdministrator(() -> applicationService.createApplicationIfNotExist("Scoped " + suffix(), "Has no tenant", TenantManagement.TENANT_ADMINISTRATORS))).getId();
        ExecutionException noTenant = assertThrows(ExecutionException.class,
                                                   () -> await(asAdministrator(() -> organizationFeatureFlags.save(flag(name, appId, "no-such-tenant", true)))));
        assertInstanceOf(IllegalArgumentException.class, noTenant.getCause());
    }

    @Test
    public void deletingATenantDeletesItsFlags() throws Exception {
        String appId = await(asAdministrator(() -> applicationService.createApplicationIfNotExist("Tenant flags " + suffix(), "Loses a tenant", TenantManagement.TENANT_ADMINISTRATORS))).getId();
        Tenant tenant = await(asAdministrator(() -> tenantService.createTenantIfNotExist(appId, "Globex", "Deleted with its flag")));
        String name = "test.tenant-" + suffix();
        FeatureFlag tenantFlag = await(asAdministrator(() -> organizationFeatureFlags.save(flag(name, appId, tenant.getId(), true))));
        FeatureFlag applicationFlag = await(asAdministrator(() -> organizationFeatureFlags.save(flag(name, appId, null, false))));

        await(asAdministrator(() -> tenantService.deleteById(appId, tenant.getId())));

        List<String> left = await(asAdministrator(() -> organizationFeatureFlags.findAll(Pageable.ofSize(10)))).getContent()
                                                                                                        .stream().map(FeatureFlag::getId).toList();
        assertEquals(List.of(applicationFlag.getId()), left);
        assertFalse(left.contains(tenantFlag.getId()));
        assertNull(await(asAdministrator(() -> tenantService.findById(appId, tenant.getId()))));
    }

    private <T> Future<T> asAdministrator(Supplier<Future<T>> call) {
        return runAs(administrator, call);
    }

    private <T> Future<T> asSystem(Supplier<Future<T>> call) {
        return runAs(new DefaultSystemParticipant("flags-system-" + suffix(), Map.of(), List.of()), call);
    }

    private static OrganizationParticipant administratorOf(Organization organization) {
        return new DefaultOrganizationParticipant("flags-admin-" + suffix(), organization.getId(),
                                                  Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY, ParticipantConstants.PARTICIPANT_TYPE_USER,
                                                         "displayName", "Flags Admin"),
                                                  List.of("ADMIN"));
    }

    private ApplicationParticipant user(String applicationId, String tenantId) {
        return new DefaultApplicationParticipant("flags-user-" + suffix(), organization.getId(), applicationId, tenantId,
                                                 Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY,
                                                        ParticipantConstants.PARTICIPANT_TYPE_USER),
                                                 List.of("USER"));
    }

    private static FeatureFlag flag(String name, String applicationId, String tenantId, boolean enabled) {
        return new FeatureFlag().setName(name)
                                .setApplicationId(applicationId)
                                .setTenantId(tenantId)
                                .setEnabled(enabled)
                                .setDescription("Set by a feature flag test");
    }
}
