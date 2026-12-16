package org.kinotic.system.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.system.api.model.OrganizationActivity;
import org.kinotic.system.api.model.OrganizationActivitySummary;

/**
 * How far each organization has come with Kinotic and how active it is, from the daily
 * {@code organization-activity-rollup} system job, which records it while the system's
 * {@code kinotic.cloud} feature flag is on. Published in the system zone, which only SYSTEM
 * participants may address.
 */
@Publish
public interface OrganizationActivityService {

    /**
     * Returns the latest activity of every organization.
     *
     * @param pageable the page settings to use
     * @return a page of {@link OrganizationActivity}s
     */
    Future<Page<OrganizationActivity>> findAll(Pageable pageable);

    /**
     * Searches the latest activity of every organization.
     *
     * @param searchText the text to match the activity against, such as an organization's name or country
     * @param pageable   the page settings to use
     * @return a page of matching {@link OrganizationActivity}s
     */
    Future<Page<OrganizationActivity>> search(String searchText, Pageable pageable);

    /**
     * Returns how many organizations reached each step from signing up to using Kinotic, where
     * their founders signed up from, and whether the activity is being recorded.
     *
     * @return the summary of the latest activity of every organization
     */
    Future<OrganizationActivitySummary> findSummary();

}
