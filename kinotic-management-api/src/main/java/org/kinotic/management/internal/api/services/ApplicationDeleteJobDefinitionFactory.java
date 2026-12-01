package org.kinotic.management.internal.api.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.core.api.crud.Identifiable;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.core.api.utils.KinoticUtil;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.persistence.EntityDefinition;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.repositories.TenantRepository;
import org.kinotic.domain.api.services.ApplicationScopedCrudService;
import org.kinotic.domain.api.services.security.ApplicationSignUpService;
import org.kinotic.domain.api.services.security.InviteService;
import org.kinotic.domain.api.services.security.OidcConfigurationService;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.api.services.security.PasswordConfigurationService;
import org.kinotic.domain.api.utils.CursorPaging;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.Task;
import org.kinotic.grind.api.model.Tasks;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.services.EntityDefinitionService;
import org.kinotic.management.api.services.InviteEmailTemplateService;
import org.kinotic.management.api.services.NamedQueriesDefinitionService;
import org.kinotic.management.api.services.ProjectService;
import org.kinotic.sql.executor.MigrationExecutor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Builds the job that deletes an application with everything kept for it. Each task deletes what is left of its
 * part, so a run started after one that failed continues where that one stopped.
 */
@Component
@RequiredArgsConstructor
public class ApplicationDeleteJobDefinitionFactory {

    // how many projects, named query definitions or entity definitions a task reads and deletes at a time
    private static final int DELETE_PAGE_SIZE = 50;

    private final ApplicationRepository applicationRepository;
    private final ProjectService projectService;
    private final ParticipantIdentityService identityService;
    private final InviteService inviteService;
    private final ApplicationSignUpService applicationSignUpService;
    private final InviteEmailTemplateService inviteEmailTemplateService;
    private final OidcConfigurationService oidcConfigurationService;
    private final PasswordConfigurationService passwordConfigurationService;
    private final TenantRepository tenantRepository;
    private final NamedQueriesDefinitionService namedQueriesDefinitionService;
    private final EntityDefinitionService entityDefinitionService;
    private final MigrationExecutor migrationExecutor;
    private final SecurityContext securityContext;

    /**
     * Creates the job that deletes {@code application}: its projects with their migration history, whose
     * deployments their workers remove; the users, machines and delegates scoped to it; its invitations, sign-ups
     * and invitation email; its sign-in providers and those of its tenants; its tenants; its named queries; its
     * entity definitions with their data and the migration history of the projects they belonged to; and last the
     * application itself. One run of the job executes at a time for an application.
     *
     * @param application the application to delete
     * @param participant the member of the application's organization who asked for the deletion, whom every
     *                    task acts as
     * @return the assembled definition
     */
    public JobDefinition createJobDefinition(Application application, OrganizationParticipant participant) {
        String organizationId = application.getOrganizationId();
        String applicationId = application.getId();
        return JobDefinition.create("Delete application " + application.getName())
                // one name for every application: the run's owner names the application, and the latest run of each
                // name outlives the retention of job runs
                .name("application-delete")
                .version("1")
                .exclusive()
                .task(task("Delete projects", "folder-git-2", participant,
                           () -> deleteAllForApplication(projectService, applicationId,
                                                         // the history first: once a project is deleted nothing but its
                                                         // entity definitions, which it may not have, names it
                                                         projects -> deleteMigrationHistory(organizationId, projects.stream().map(Project::getId))
                                                                 .compose(v -> Future.all(projects.stream()
                                                                                                  .map(project -> projectService.deleteByIdSync(project.getId()))
                                                                                                  .toList()))
                                                                 .mapEmpty())))
                .task(task("Delete users, machines and delegates", "users", participant,
                           () -> identityService.deleteAllForApplication(organizationId, applicationId)))
                .task(task("Delete invitations and sign-ups", "mail", participant,
                           () -> inviteService.deletePendingInvites(organizationId, applicationId)
                                              .compose(v -> applicationSignUpService.deletePendingSignUps(organizationId, applicationId))
                                              .compose(v -> inviteEmailTemplateService.findByApplication(applicationId))
                                              .compose(template -> template == null
                                                      ? Future.succeededFuture()
                                                      : inviteEmailTemplateService.deleteById(template.getId()))))
                .task(task("Delete sign-in providers", "key-round", participant,
                           () -> oidcConfigurationService.deleteAllForApplication(organizationId, applicationId)
                                                         .compose(v -> passwordConfigurationService.deleteAllForApplication(organizationId, applicationId))))
                .task(task("Delete tenants", "building-2", participant,
                           () -> tenantRepository.deleteAllForApplication(applicationId, organizationId)))
                .task(task("Delete named queries", "file-search", participant,
                           () -> deleteAllForApplication(namedQueriesDefinitionService, applicationId,
                                                         definitions -> Future.all(definitions.stream()
                                                                                              .map(definition -> namedQueriesDefinitionService.deleteByIdSync(definition.getId()))
                                                                                              .toList())
                                                                              .mapEmpty())))
                .task(task("Delete entity definitions and their data", "database", participant,
                           () -> deleteAllForApplication(entityDefinitionService, applicationId,
                                                         // the definitions of a project deleted before this run are all
                                                         // that names it. The history first: a run that fails between
                                                         // the two finds the definitions again and with them the project
                                                         definitions -> deleteMigrationHistory(organizationId, definitions.stream().map(EntityDefinition::getProjectId))
                                                                 .compose(v -> Future.all(definitions.stream()
                                                                                                     .map(this::deleteEntityDefinition)
                                                                                                     .toList()))
                                                                 .mapEmpty())))
                .task(task("Delete the application", "trash-2", participant,
                           () -> applicationRepository.deleteByIdSync(applicationId, organizationId)));
    }

    // A run executes on a context of its own, which binds no participant, and the services the tasks call authorize
    // the bound one
    private Task<CompletableFuture<Void>> task(String description,
                                               String icon,
                                               OrganizationParticipant participant,
                                               Supplier<Future<Void>> work) {
        return Tasks.fromCallable(description, () -> securityContext.callAs(participant, () -> work.get().toCompletionStage()))
                    .icon(icon);
    }

    private <T extends Identifiable<String>> Future<Void> deleteAllForApplication(ApplicationScopedCrudService<T, String> service,
                                                                                  String applicationId,
                                                                                  Function<List<T>, Future<Void>> deletePage) {
        return CursorPaging.forEachPage(pageable -> service.findAllForApplication(applicationId, pageable),
                                        DELETE_PAGE_SIZE, Sort.by("id"), deletePage);
    }

    // A project's migrations act on the data of its entities, so the record of them goes with that data
    private Future<Void> deleteMigrationHistory(String organizationId, Stream<String> projectIds) {
        return Future.all(projectIds.distinct()
                                    .map(projectId -> KinoticUtil.toFuture(migrationExecutor.deleteProjectMigrationHistory(organizationId, projectId)))
                                    .toList())
                     .mapEmpty();
    }

    private Future<Void> deleteEntityDefinition(EntityDefinition entityDefinition) {
        // unpublishing removes the index or data stream holding the definition's data, which the definition's delete requires
        Future<Void> unpublished = entityDefinition.isPublished()
                ? entityDefinitionService.unPublish(entityDefinition.getId())
                : Future.succeededFuture();
        return unpublished.compose(v -> entityDefinitionService.deleteByIdSync(entityDefinition.getId()));
    }
}
