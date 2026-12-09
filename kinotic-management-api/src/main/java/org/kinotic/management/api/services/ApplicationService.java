package org.kinotic.management.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.TenantManagement;
import org.kinotic.domain.api.model.security.ApplicationLoginProvider;
import org.kinotic.domain.api.services.OrganizationScopedCrudService;
import org.kinotic.idl.api.annotations.AuthzResource;
import org.kinotic.idl.api.annotations.AuthzUnchecked;
import org.kinotic.idl.api.annotations.McpTool;
import org.kinotic.idl.api.utils.AuthzConstants;

import java.util.List;

/**
 * Manages {@link Application}s. An application's id is derived from its slugified name at
 * creation: lowercase letters, digits, and interior dashes.
 * <p>
 * Deleting an application runs a job owned by the application, listed among its organization's job runs.
 * The job first marks the application as {@link Application#isDeleting() being deleted}, from when a request
 * to make something new for it is refused, its login admits no one and saving it fails. A request already
 * under way when the application is marked can still complete, and what it creates after the job has deleted
 * that kind of record outlives the delete. The job then deletes everything kept for the application: its
 * projects, each as {@link ProjectService} deletes a project; the users, machines and delegates scoped to
 * it; the views, conversations and preferences the User Specific Experience kept for its users; its
 * invitations and sign-ups; its sign-in providers and tenants; the named queries and entity
 * definitions, with their data, that a project deleted before it left with it; its service directory
 * entries; the records and logs of the workloads that ran for it and have ended; and its earlier job runs
 * that have ended, which leaves the run of the delete as its record. The delete completes when
 * the job does and fails with the job's failure. A job that fails after it marked the application leaves it
 * marked, with whatever the job had not yet deleted; deleting it again continues. A delete made while the
 * job runs for the application is refused.
 */
@Publish
@McpTool
@AuthzResource(value = AuthzConstants.APPLICATION_TYPE, parent = AuthzConstants.ORGANIZATION_TYPE)
public interface ApplicationService extends OrganizationScopedCrudService<Application, String> {

    /**
     * Returns the application with the given id when the caller may see it: an application the caller may read,
     * or one containing a project or an entity definition the caller may read.
     *
     * @param id the application's id
     * @return a {@link Future} emitting the application, or null when none has the id or the caller may not see it
     */
    @Override
    @AuthzUnchecked
    Future<Application> findById(String id);

    /**
     * Returns the number of applications the caller may see: those the caller may read, and those containing a
     * project or an entity definition the caller may read.
     *
     * @return a {@link Future} emitting the count
     */
    @Override
    @AuthzUnchecked
    Future<Long> count();

    /**
     * Returns a page of the applications the caller may see: those the caller may read, and those containing a
     * project or an entity definition the caller may read.
     *
     * @param pageable the page to return
     * @return a {@link Future} emitting the page
     */
    @Override
    @AuthzUnchecked
    Future<Page<Application>> findAll(Pageable pageable);

    /**
     * Searches the applications the caller may see: those the caller may read, and those containing a project
     * or an entity definition the caller may read.
     *
     * @param searchText the text to search for
     * @param pageable   the page to return
     * @return a {@link Future} emitting the matching page
     */
    @Override
    @AuthzUnchecked
    Future<Page<Application>> search(String searchText, Pageable pageable);

    /**
     * Creates a new application if it does not already exist, deriving its id from the slugified name.
     * The organization id is derived from the authenticated participant.
     * @param name the name of the application to create
     * @param description the description of the application to create
     * @param tenantManagement who creates and administers the application's tenants, or null for
     *                         {@link TenantManagement#TENANT_ADMINISTRATORS}. {@code SYSTEM} applies
     *                         to users created while it is in force, so it is chosen before the
     *                         application has users; it is the one under which new people may sign up
     *                         at the application's own login
     * @return {@link Future} emitting the created application, or the existing
     *         application whose id matches the slugified name
     */
    Future<Application> createApplicationIfNotExist(String name, String description, TenantManagement tenantManagement);

    /**
     * Returns the sign-in providers the given application's login offers, in the order to present them, for building
     * the application's sign-in and sign-up pages, which every page that offers them does through the application's API
     * host: {@code GET /api/auth/app/login/methods} answers the same for the page that asks. A provider of type
     * {@code PASSWORD} is an email and a password: the sign-in page shows a form that posts {@code {email, password}}
     * to {@code POST /api/auth/app/login}, and while its {@code signUp} is true the sign-up page posts {@code {email}}
     * to {@code POST /api/auth/app/signup}, the person follows the emailed link (shown on the page instead where the
     * server sends no email, which answers with it as {@code verificationUrl}) to the UI's
     * {@code /signup/verify?token=} page, and that page posts {@code {token, password[, displayName]}} to
     * {@code POST /api/auth/app/signup/complete}, which signs the person in. A provider of type {@code OIDC} is offered
     * as a "Continue with &lt;name&gt;" button on both pages: the page posts to
     * {@code POST /api/auth/app/login/oidc/start/<configurationId>} and sends the browser to the {@code redirect} URL
     * the answer carries; the browser returns to the page signed in, or to its {@code /login} page with an
     * {@code error} parameter, and one whose {@code signUp} is true creates the user of a person it verifies on that
     * person's first sign-in. A page never asks the server about an email before the user chooses a method.
     *
     * @param applicationId the id of the application
     * @return the providers; fails when the id names no application in the caller's organization
     */
    Future<List<ApplicationLoginProvider>> getLoginMethods(String applicationId);

}
