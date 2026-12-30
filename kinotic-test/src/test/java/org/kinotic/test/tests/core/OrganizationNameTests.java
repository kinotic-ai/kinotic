package org.kinotic.test.tests.core;

import org.junit.jupiter.api.Test;
import org.kinotic.core.api.exceptions.AlreadyExistsException;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies an organization's id and name: a new organization's id is random and never the slug of its name; no two
 * organizations' names have the same slug, including an organization whose id is the slug of its name; a name as a
 * person types it finds its organization; and deleting an organization frees its name for a new organization, which
 * gets a new id.
 */
@SpringBootTest
public class OrganizationNameTests extends KinoticTestBase {

    @Autowired
    private OrganizationService organizations;

    @Test
    public void anOrganizationIsFoundByItsNameAndKeepsItUnique() throws Exception {
        String name = "Name Tests " + suffix();
        Organization organization = await(organizations.create(new Organization().setName(name)));

        assertTrue(organization.getId().matches("[a-z][a-z0-9]{11}"), organization.getId());
        assertEquals("name-tests-" + name.substring("Name Tests ".length()), organization.getSlug());
        assertEquals(organization.getId(), await(organizations.findByName(name.toLowerCase())).getId());
        assertEquals(organization.getId(), await(organizations.findByName(name.toUpperCase().replace(' ', '-'))).getId());

        ExecutionException taken = assertThrows(ExecutionException.class,
                                                () -> await(organizations.create(new Organization().setName(name.toLowerCase()))));
        assertInstanceOf(AlreadyExistsException.class, taken.getCause());

        await(organizations.deleteByIdSync(organization.getId()));
        assertNull(await(organizations.findByName(name)));

        Organization again = await(organizations.create(new Organization().setName(name)));
        assertNotEquals(organization.getId(), again.getId());
        assertEquals(again.getId(), await(organizations.findByName(name)).getId());
        await(organizations.deleteByIdSync(again.getId()));
    }

    @Test
    public void anOrganizationFromBeforeRandomIdsHoldsItsName() throws Exception {
        // the fixture organization predates random ids: the migration gave it its slug and its claim
        assertEquals(TEST_ORG_ID, await(organizations.findByName("Test Org")).getId());

        ExecutionException taken = assertThrows(ExecutionException.class,
                                                () -> await(organizations.create(new Organization().setName("Test Org"))));
        assertInstanceOf(AlreadyExistsException.class, taken.getCause());
    }

    @Test
    public void aNameNoOrganizationHasFindsNone() throws Exception {
        assertNull(await(organizations.findByName("No such organization " + suffix())));
    }
}
