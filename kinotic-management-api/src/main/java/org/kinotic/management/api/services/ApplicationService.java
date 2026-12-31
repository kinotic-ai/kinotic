package org.kinotic.management.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.TenantManagement;
import org.kinotic.common.api.oidc.OidcProviderType;
import org.kinotic.domain.api.model.security.ApplicationLoginProvider;
import org.kinotic.domain.api.model.security.ApplicationOidcConfiguration;
import org.kinotic.domain.api.model.security.PasswordConfiguration;
import org.kinotic.domain.api.services.OrganizationScopedCrudService;
import org.kinotic.grind.api.model.JobRun;
import org.kinotic.idl.api.annotations.McpTool;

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
 * job runs for the application is refused. {@link #startDelete} starts the same job and answers with its run
 * while it executes.
 */
@Publish
@McpTool
public interface ApplicationService extends OrganizationScopedCrudService<Application, String> {

    /**
     * Creates a new application if it does not already exist, deriving its id from the slugified name.
     * The organization id is derived from the authenticated participant.
     * @param name the name of the application to create
     * @param description the description of the application to create
     * @param tenantManagement who creates and administers the application's tenants. {@code SYSTEM}
     *                         gives every user a tenant of their own, and is the one under which new
     *                         people may sign up at the application's own login;
     *                         {@code TENANT_ADMINISTRATORS} leaves tenants to the organization and to
     *                         customers signing up. {@code SYSTEM} applies to users created while it is
     *                         in force, so it is chosen before the application has users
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

    /**
     * Makes the given application's login take an email and a password, replacing the email and password sign-in it
     * offered before, so {@link #getLoginMethods(String)} lists it as a provider of type {@code PASSWORD}.
     *
     * @param applicationId the id of the application
     * @param signUp        whether a new person may sign up with an email and a password, verified by a link sent to
     *                      the email; true only for an application whose tenants the system manages
     *                      ({@link TenantManagement#SYSTEM}), which gives each new user a tenant of its own
     * @return the application's email and password sign-in as saved; fails when the id names no application in the
     *         caller's organization, or {@code signUp} is true and the application's tenants are not the system's to manage
     */
    Future<PasswordConfiguration> savePasswordLogin(String applicationId, boolean signUp);

    /**
     * Makes the given application's login offer a sign-in with {@code provider} through Kinotic's own registration
     * with the provider, which needs no client of the organization's own, so {@link #getLoginMethods(String)} lists
     * it as a provider of type {@code OIDC}. The new provider is enabled, and named as Kinotic's registration is
     * (Google, Microsoft). An application that already has a provider of that kind keeps it as it is, whichever
     * registration it signs in through and whether enabled or not.
     *
     * @param applicationId the id of the application
     * @param provider      one of the kinds {@code OwnedOidcConfigurationService.findManagedProviders()} lists
     * @param signUp        whether a person the provider verifies who has no user yet becomes one on their first
     *                      sign-in; it signs people up only while the system manages the application's tenants
     *                      ({@link TenantManagement#SYSTEM})
     * @return the provider created, or the application's existing provider of that kind; fails when the id names no
     *         application in the caller's organization, or Kinotic holds no registration with {@code provider}
     */
    Future<ApplicationOidcConfiguration> createManagedLoginProviderIfNotExist(String applicationId, OidcProviderType provider, boolean signUp);

    /**
     * Starts the job that deletes the application, as {@link #deleteById} does, and answers once the run and its
     * tasks are recorded, while the job executes. The run is followed through {@link JobMonitoringService}, and its
     * outcome is the delete's.
     *
     * @param id the id of the application to delete
     * @return the run deleting the application, or null when the caller's organization has no application with the
     *         id; fails while a run is deleting the application
     */
    Future<JobRun> startDelete(String id);

}
