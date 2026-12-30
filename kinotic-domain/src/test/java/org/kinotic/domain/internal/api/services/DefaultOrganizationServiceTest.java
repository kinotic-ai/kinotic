package org.kinotic.domain.internal.api.services;

import org.junit.jupiter.api.Test;
import org.kinotic.domain.api.model.Organization;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers {@link DefaultOrganizationService#beforeSave}: random ids and slugs, and the names and ids it refuses for the
 * reserved platform prefix and the reserved labels. The repositories and the email service are unused by
 * beforeSave, so none are given.
 */
class DefaultOrganizationServiceTest {

    private final DefaultOrganizationService service = new DefaultOrganizationService(null, null, null);

    @Test
    void mintsRandomIds() {
        Organization first = new Organization().setName("Acme Rockets");
        Organization second = new Organization().setName("Acme Rockets");

        service.beforeSave(first).await();
        service.beforeSave(second).await();

        assertTrue(first.getId().matches("[a-z][a-z0-9]{11}"), first.getId());
        assertNotEquals(first.getId(), second.getId());
        assertEquals("acme-rockets", first.getSlug());
        assertNotNull(first.getCreated());
    }

    @Test
    void slugsPunctuatedNames() {
        Organization organization = new Organization().setName("Acme Inc.");

        service.beforeSave(organization).await();

        assertEquals("acme-inc", organization.getSlug());
    }

    @Test
    void rejectsNamesThatMintReservedIds() {
        for (String name : List.of("Kinotic", "Kinotic System", "kinotic-system", "KINOTIC ops")) {
            assertThrows(IllegalArgumentException.class,
                         () -> service.beforeSave(new Organization().setName(name)),
                         "expected '" + name + "' to be rejected");
        }
    }

    @Test
    void allowsNamesNearTheReservedPrefix() {
        assertDoesNotThrow(() -> service.beforeSave(new Organization().setName("Kinetic Corp")));
    }

    @Test
    void rejectsIdsThatCollideWithTheSystemZone() {
        assertThrows(IllegalArgumentException.class,
                     () -> service.beforeSave(new Organization().setName("System Api")));
        // an update keeps the caller's id rather than re-minting it, so that path is guarded too
        assertThrows(IllegalArgumentException.class,
                     () -> service.beforeSave(new Organization().setId("system-api").setName("Anything")));
    }

    @Test
    void rejectsNamesThatShadowTheSitesDomainsSubdomains() {
        for (String name : List.of("Stage", "Apps API")) {
            assertThrows(IllegalArgumentException.class,
                         () -> service.beforeSave(new Organization().setName(name)),
                         "expected '" + name + "' to be rejected");
        }
    }

    @Test
    void allowsNamesMatchingTheOtherZones() {
        // an id only ever lands after the app zone prefix, so these cannot collide with a zone
        for (String name : List.of("App API", "OS API", "App")) {
            assertDoesNotThrow(() -> service.beforeSave(new Organization().setName(name)),
                               "expected '" + name + "' to be allowed");
        }
    }

    @Test
    void rejectsExplicitReservedIds() {
        Organization organization = new Organization().setId("kinotic-test").setName("Anything");

        assertThrows(IllegalArgumentException.class, () -> service.beforeSave(organization));
    }
}
