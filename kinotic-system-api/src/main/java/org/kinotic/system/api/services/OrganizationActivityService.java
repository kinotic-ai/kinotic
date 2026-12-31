package org.kinotic.system.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.system.api.model.ActivityFunnelStepType;
import org.kinotic.system.api.model.OrganizationActivity;
import org.kinotic.system.api.model.OrganizationActivitySnapshot;
import org.kinotic.system.api.model.OrganizationActivitySummary;
import org.kinotic.system.api.model.OrganizationActivityTrendPoint;

import java.util.Date;
import java.util.List;

/**
 * How far each organization has come with Kinotic and how active it is, from the hourly
 * {@code organization-activity-rollup} system job, which records it while the system's
 * {@code kinotic.cloud} feature flag is on. Published in the system zone, which only SYSTEM
 * participants may address.
 */
@Publish
public interface OrganizationActivityService {

    /**
     * Returns the latest activity of the organizations that signed up at or after the given time and reached the
     * given step.
     *
     * @param signedUpSince the earliest sign-up to include, or null to include every organization
     * @param reached       the step an organization must have reached, or null to include every organization
     * @param pageable      the page settings to use
     * @return a page of {@link OrganizationActivity}s
     */
    Future<Page<OrganizationActivity>> findAll(Date signedUpSince, ActivityFunnelStepType reached, Pageable pageable);

    /**
     * Searches the latest activity of the organizations that signed up at or after the given time and reached the
     * given step.
     *
     * @param searchText    the text to match the activity against, such as an organization's name or country
     * @param signedUpSince the earliest sign-up to include, or null to include every organization
     * @param reached       the step an organization must have reached, or null to include every organization
     * @param pageable      the page settings to use
     * @return a page of matching {@link OrganizationActivity}s
     */
    Future<Page<OrganizationActivity>> search(String searchText, Date signedUpSince, ActivityFunnelStepType reached, Pageable pageable);

    /**
     * Returns, for the organizations that signed up at or after the given time, how many reached each
     * step from signing up to using Kinotic and where their founders signed up from, and whether the
     * activity is being recorded, and how many signed up on each day. The steps count each organization's activity
     * as of the latest rollup.
     *
     * @param signedUpSince the earliest sign-up to include, or null to include every organization
     * @param timeZone      the IANA time zone whose days the sign-ups are counted in, such as {@code America/Denver}
     * @return the summary of the latest activity of those organizations
     */
    Future<OrganizationActivitySummary> findSummary(Date signedUpSince, String timeZone);

    /**
     * Returns the organization's activity on each day the rollup recorded it at or after the given time, the
     * earliest day first.
     *
     * @param organizationId the organization whose activity to return
     * @param since          the earliest day to include
     * @return the organization's {@link OrganizationActivitySnapshot}s
     */
    Future<List<OrganizationActivitySnapshot>> findHistory(String organizationId, Date since);

    /**
     * Returns, for each UTC day at or after the given time, how many organizations there were and how many of them
     * built that day: Kin took a turn building one of their applications, or an LLM assistant their users connected
     * called a tool. The earliest day comes first, days before the first with a build are left out, and the last is
     * today so far. Counts the organizations the latest rollup recorded.
     *
     * @param since the earliest day to include
     * @return one {@link OrganizationActivityTrendPoint} per day
     */
    Future<List<OrganizationActivityTrendPoint>> findActiveTrend(Date since);

}
