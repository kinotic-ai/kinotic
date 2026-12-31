package org.kinotic.test.tests.core;

import co.elastic.clients.elasticsearch.ElasticsearchAsyncClient;
import co.elastic.clients.elasticsearch._types.Refresh;
import org.junit.jupiter.api.Test;
import org.kinotic.core.api.exceptions.AlreadyExistsException;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Date;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies an organization's id and name: a new organization's id is random and never the slug of its name; no two
 * organizations' names have the same slug, including an organization whose id is the slug of its name; a name as a
 * person types it finds its organization; deleting an organization frees its name for a new organization, which
 * gets a new id; and a name a create left claimed for an organization it never wrote is freed once the claim is old.
 */
@SpringBootTest
public class OrganizationNameTests extends KinoticTestBase {

    @Autowired
    private OrganizationService organizations;
    @Autowired
    private ElasticsearchAsyncClient elasticsearch;

    @Test
    public void anOrganizationIsFoundByItsNameAndKeepsItUnique() throws Exception {
        String name = "Name Tests " + suffix();
        Organization organization = await(organizations.create(new Organization().setName(name)));

        assertTrue(organization.getId().matches("[a-z][a-z0-9]{11}"), organization.getId());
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
    public void aCreateRefusedForATakenNameIsRefusedAgainWhenSavedAgain() throws Exception {
        String name = "Name Tests " + suffix();
        Organization organization = await(organizations.create(new Organization().setName(name)));
        Organization duplicate = new Organization().setName(name);

        assertThrows(ExecutionException.class, () -> await(organizations.create(duplicate)));
        assertNull(duplicate.getId());
        ExecutionException retried = assertThrows(ExecutionException.class, () -> await(organizations.save(duplicate)));
        assertInstanceOf(AlreadyExistsException.class, retried.getCause());

        await(organizations.deleteByIdSync(organization.getId()));
    }

    @Test
    public void anOrganizationFromBeforeRandomIdsHoldsItsName() throws Exception {
        // the fixture organization predates random ids: the migration gave it the claim on its name
        assertEquals(TEST_ORG_ID, await(organizations.findByName("Test Org")).getId());

        ExecutionException taken = assertThrows(ExecutionException.class,
                                                () -> await(organizations.create(new Organization().setName("Test Org"))));
        assertInstanceOf(AlreadyExistsException.class, taken.getCause());
    }

    @Test
    public void aNameNoOrganizationHasFindsNone() throws Exception {
        assertNull(await(organizations.findByName("No such organization " + suffix())));
    }

    @Test
    public void aNameLeftClaimedByACreateThatStoppedIsTakenOver() throws Exception {
        String name = "Name Tests " + suffix();
        String slug = DomainUtil.slugifyId(name);
        // the claim a server writes before it stops, never writing the organization; a recent one may be a create in progress
        Date recent = new Date();
        writeClaim(slug, "neverwritten", recent);

        ExecutionException taken = assertThrows(ExecutionException.class,
                                                () -> await(organizations.create(new Organization().setName(name))));
        assertInstanceOf(AlreadyExistsException.class, taken.getCause());

        Date old = new Date(recent.getTime() - 10 * 60 * 1000);
        writeClaim(slug, "neverwritten", old);
        Organization organization = await(organizations.create(new Organization().setName(name)));
        assertEquals(organization.getId(), await(organizations.findByName(name)).getId());
        await(organizations.deleteByIdSync(organization.getId()));
    }

    @Test
    public void deletingAnOrganizationThatIsGoneFreesTheNameItStillHolds() throws Exception {
        String name = "Name Tests " + suffix();
        // what a delete leaves when the organization went and the release of its name failed
        writeClaim(DomainUtil.slugifyId(name), "deletedalready", new Date());

        await(organizations.deleteByIdSync("deletedalready"));

        Organization organization = await(organizations.create(new Organization().setName(name)));
        assertEquals(organization.getId(), await(organizations.findByName(name)).getId());
        await(organizations.deleteByIdSync(organization.getId()));
    }

    private void writeClaim(String slug, String organizationId, Date created) throws Exception {
        elasticsearch.index(i -> i.index("kinotic_organization_slug")
                                  .id(slug)
                                  .document(Map.of("organizationId", organizationId, "created", created))
                                  .refresh(Refresh.WaitFor))
                     .get(30, TimeUnit.SECONDS);
    }
}
