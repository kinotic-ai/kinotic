import type { IKinotic, KinoticPlugin } from '@kinotic-ai/core'
import { ApplicationService, type IApplicationService } from '@/api/services/IApplicationService'
import { TenantService, type ITenantService } from '@/api/services/ITenantService'
import { OrganizationFeatureFlagService, type IOrganizationFeatureFlagService } from '@/api/services/IOrganizationFeatureFlagService'
import { ProjectService, type IProjectService } from '@/api/services/IProjectService'
import { ProjectCodeService, type IProjectCodeService } from '@/api/services/IProjectCodeService'
import { ProjectArtifactService, type IProjectArtifactService } from '@/api/services/deployment/IProjectArtifactService'
import { MicroserviceDeploymentService, type IMicroserviceDeploymentService } from '@/api/services/deployment/IMicroserviceDeploymentService'
import { UiDeploymentService, type IUiDeploymentService } from '@/api/services/deployment/IUiDeploymentService'
import { EntityDefinitionService, type IEntityDefinitionService } from '@/api/services/IEntityDefinitionService'
import {type INamedQueriesDefinitionService, NamedQueriesDefinitionService} from '@/api/services/INamedQueriesDefinitionService'
import { MigrationService, type IMigrationService } from '@/api/services/IMigrationService'
import { LogService, type ILogService } from '@/api/services/telemetry/ILogService'
import { TelemetryService, type ITelemetryService } from '@/api/services/telemetry/ITelemetryService'
import { MemberService, type IMemberService } from '@/api/services/security/IMemberService'
import { InviteEmailTemplateService, type IInviteEmailTemplateService } from '@/api/services/IInviteEmailTemplateService'
import { DelegateService, type IDelegateService } from '@/api/services/security/IDelegateService'
import { ProfileService, type IProfileService } from '@/api/services/security/IProfileService'
import { OwnedOidcConfigurationService, type IOwnedOidcConfigurationService } from '@/api/services/security/IOwnedOidcConfigurationService'
import { MachineService, type IMachineService } from '@/api/services/security/IMachineService'
import { OwnedPasswordConfigurationService, type IOwnedPasswordConfigurationService } from '@/api/services/security/IOwnedPasswordConfigurationService'
import { GitHubAppInstallationService, type IGitHubAppInstallationService } from '@/api/services/IGitHubAppInstallationService'
import { JobMonitoringService, type IJobMonitoringService } from '@/api/services/IJobMonitoringService'
import { AlertService, type IAlertService } from '@/api/services/IAlertService'
import { type IOrganizationUseService, OrganizationUseService } from '@/api/services/IOrganizationUseService'

export interface IManagementApiExtension {
    applications: IApplicationService
    tenants: ITenantService
    organizationFeatureFlags: IOrganizationFeatureFlagService
    projects: IProjectService
    projectCode: IProjectCodeService
    projectArtifacts: IProjectArtifactService
    microserviceDeployments: IMicroserviceDeploymentService
    uiDeployments: IUiDeploymentService
    entityDefinitions: IEntityDefinitionService
    namedQueriesDefinitions: INamedQueriesDefinitionService
    migrations: IMigrationService
    jobMonitoring: IJobMonitoringService
    logs: ILogService
    telemetry: ITelemetryService
    members: IMemberService
    inviteEmailTemplates: IInviteEmailTemplateService
    delegates: IDelegateService
    profile: IProfileService
    ownedOidcConfigurations: IOwnedOidcConfigurationService
    ownedPasswordConfigurations: IOwnedPasswordConfigurationService
    machines: IMachineService
    githubAppInstallations: IGitHubAppInstallationService
    alerts: IAlertService
    organizationUse: IOrganizationUseService
}

export const ManagementApiPlugin: KinoticPlugin<IManagementApiExtension> = {
    install(kinotic: IKinotic): IManagementApiExtension {
        return {
            applications: new ApplicationService(kinotic),
            tenants: new TenantService(kinotic),
            organizationFeatureFlags: new OrganizationFeatureFlagService(kinotic),
            projects: new ProjectService(kinotic),
            projectCode: new ProjectCodeService(kinotic),
            projectArtifacts: new ProjectArtifactService(kinotic),
            microserviceDeployments: new MicroserviceDeploymentService(kinotic),
            uiDeployments: new UiDeploymentService(kinotic),
            entityDefinitions: new EntityDefinitionService(kinotic),
            namedQueriesDefinitions: new NamedQueriesDefinitionService(kinotic),
            migrations: new MigrationService(kinotic),
            jobMonitoring: new JobMonitoringService(kinotic),
            logs: new LogService(kinotic),
            telemetry: new TelemetryService(kinotic),
            members: new MemberService(kinotic),
            inviteEmailTemplates: new InviteEmailTemplateService(kinotic),
            delegates: new DelegateService(kinotic),
            profile: new ProfileService(kinotic),
            ownedOidcConfigurations: new OwnedOidcConfigurationService(kinotic),
            ownedPasswordConfigurations: new OwnedPasswordConfigurationService(kinotic),
            machines: new MachineService(kinotic),
            githubAppInstallations: new GitHubAppInstallationService(kinotic),
            alerts: new AlertService(kinotic),
            organizationUse: new OrganizationUseService(kinotic),
        }
    }
}
