package org.kinotic.management.internal.api.services;

import io.vertx.core.Future;
import org.junit.jupiter.api.Test;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.license.EnterpriseFeature;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.services.EntitlementService;
import org.kinotic.domain.api.utils.HostLabelUtil;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.management.api.config.KinoticManagementApiProperties;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Covers id handling in {@link DefaultApplicationService#beforeSave}: minting the id from the
 * slugified name, rejecting ids that are not lowercase letters, digits, and interior dashes,
 * rejecting the reserved {@code system} label, and rejecting ids that cannot form the
 * application's host label, and the license check on turning the User Specific Experience on. An
 * application without a primary UI and with the User Specific Experience off reads no collaborator
 * but the caller's organization and the stored application, of which there is none, so no other is given.
 */
class DefaultApplicationServiceTest {

    private static final String CALLER_ORG = "acme";

    private final DefaultApplicationService service = new DefaultApplicationService(emptyRepository(), null, null, null, null, null, null, null, null, null, new KinoticManagementApiProperties(), callerContext(CALLER_ORG), null, null, null);

    private static ApplicationRepository emptyRepository() {
        ApplicationRepository repository = mock(ApplicationRepository.class);
        when(repository.findById(anyString(), anyString())).thenReturn(Future.succeededFuture());
        return repository;
    }

    private static SecurityContext callerContext(String organizationId) {
        OrganizationParticipant participant = mock(OrganizationParticipant.class);
        when(participant.getOrganizationId()).thenReturn(organizationId);
        SecurityContext securityContext = mock(SecurityContext.class);
        when(securityContext.requireParticipant(OrganizationParticipant.class)).thenReturn(participant);
        return securityContext;
    }

    @Test
    void mintsIdFromSlugifiedName() {
        Application application = new Application("Orders App", "desc");

        service.beforeSave(application).await();

        assertEquals("orders-app", application.getId());
        assertNotNull(application.getUpdated());
    }

    @Test
    void keepsAnExistingId() {
        Application application = new Application("Orders App", "desc");
        application.setId("orders-app-v2");

        service.beforeSave(application).await();

        assertEquals("orders-app-v2", application.getId());
    }

    @Test
    void rejectsExistingIdsThatAreInvalid() {
        for (String id : List.of("orders.app", "Orders-App", "orders app", "orders.*")) {
            Application application = new Application("Orders App", "desc");
            application.setId(id);
            assertThrows(IllegalArgumentException.class,
                         () -> service.beforeSave(application),
                         "expected '" + id + "' to be rejected");
        }
    }

    @Test
    void rejectsIdsThatCollideWithTheSystemZone() {
        assertThrows(IllegalArgumentException.class,
                     () -> service.beforeSave(new Application("System Api", "desc")));
        // an update keeps the caller's id rather than re-minting it, so that path is guarded too
        Application existing = new Application("Anything", "desc");
        existing.setId("system-api");
        assertThrows(IllegalArgumentException.class, () -> service.beforeSave(existing));
    }

    @Test
    void allowsNamesMatchingTheOtherZones() {
        // an id only ever lands after the app zone prefix, so these cannot collide with a zone
        for (String name : List.of("App API", "OS API", "App")) {
            assertDoesNotThrow(() -> service.beforeSave(new Application(name, "desc")),
                               "expected '" + name + "' to be allowed");
        }
    }

    @Test
    void rejectsIdsHoldingTheHostLabelSeparator() {
        Application application = new Application("Orders App", "desc");
        application.setId("orders--app");

        assertThrows(IllegalArgumentException.class, () -> service.beforeSave(application));
    }

    @Test
    void rejectsIdsWhoseSiteLabelsLeaveNoRoomForAUiName() {
        // a site label "<app>--<ui>" with a one-character UI name leaves the application the budget less the separator and one
        int longest = HostLabelUtil.MAX_SITE_LABEL_LENGTH - HostLabelUtil.HOST_LABEL_SEPARATOR.length() - 1;
        Application fits = new Application("Orders App", "desc");
        fits.setId("a".repeat(longest));
        assertDoesNotThrow(() -> service.beforeSave(fits));

        Application tooLong = new Application("Orders App", "desc");
        tooLong.setId("a".repeat(longest + 1));
        assertThrows(IllegalArgumentException.class, () -> service.beforeSave(tooLong));
    }

    @Test
    void rejectsIdsWhoseApiHostLabelExceedsTheDnsLimit() {
        // the API host label "<org>--<app>" leaves the application the DNS limit less the organization and the separator
        String organizationId = "northwind-traders-international-holdings";
        DefaultApplicationService longOrgService = new DefaultApplicationService(emptyRepository(), null, null, null, null, null, null, null, null, null, new KinoticManagementApiProperties(), callerContext(organizationId), null, null, null);
        int longest = HostLabelUtil.MAX_HOST_LABEL_LENGTH - organizationId.length() - HostLabelUtil.HOST_LABEL_SEPARATOR.length();
        Application fits = new Application("Orders App", "desc");
        fits.setId("a".repeat(longest));
        assertDoesNotThrow(() -> longOrgService.beforeSave(fits));

        Application tooLong = new Application("Orders App", "desc");
        tooLong.setId("a".repeat(longest + 1));
        assertThrows(IllegalArgumentException.class, () -> longOrgService.beforeSave(tooLong));
    }

    @Test
    void rejectsAMissingName() {
        Application application = new Application(null, "desc");
        application.setId("orders-app");

        assertThrows(NullPointerException.class, () -> service.beforeSave(application));
    }

    @Test
    void turnsUseOnUnderALicenseThatAllowsIt() {
        assertDoesNotThrow(() -> licensedService(true, null).beforeSave(useApplication()).await());
    }

    @Test
    void refusesToTurnUseOnWithoutTheLicense() {
        DefaultApplicationService unlicensed = licensedService(false, new Application("Orders App", "desc"));

        assertThrows(IllegalStateException.class, () -> unlicensed.beforeSave(useApplication()).await());
    }

    @Test
    void refusesToCreateAnApplicationWithUseOnWithoutTheLicense() {
        DefaultApplicationService unlicensed = licensedService(false, null);

        assertThrows(IllegalStateException.class, () -> unlicensed.beforeSave(useApplication()).await());
    }

    @Test
    void savesAnApplicationWhoseUseIsAlreadyOnWithoutTheLicense() {
        DefaultApplicationService unlicensed = licensedService(false, useApplication());

        assertDoesNotThrow(() -> unlicensed.beforeSave(useApplication()).await());
    }

    private static Application useApplication() {
        Application ret = new Application("Orders App", "desc");
        ret.setId("orders-app");
        ret.setUseEnabled(true);
        return ret;
    }

    // a service whose license turns the User Specific Experience on or not, over a repository holding stored as orders-app
    private static DefaultApplicationService licensedService(boolean licensed, Application stored) {
        EntitlementService entitlementService = mock(EntitlementService.class);
        when(entitlementService.allows(EnterpriseFeature.USER_SPECIFIC_EXPERIENCE)).thenReturn(licensed);
        ApplicationRepository repository = mock(ApplicationRepository.class);
        when(repository.findById("orders-app", CALLER_ORG)).thenReturn(Future.succeededFuture(stored));
        return new DefaultApplicationService(repository, null, null, null, null, null, null, null, null, entitlementService,
                                             new KinoticManagementApiProperties(), callerContext(CALLER_ORG), null, null, null);
    }
}
