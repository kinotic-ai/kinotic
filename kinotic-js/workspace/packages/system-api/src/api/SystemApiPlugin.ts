import type { IKinotic, KinoticPlugin } from '@kinotic-ai/core'
import { VmNodeServiceProxy, type IVmNodeService } from '@/api/services/workload/IVmNodeService'
import { WorkloadServiceProxy, type IWorkloadService } from '@/api/services/workload/IWorkloadService'
import { WorkloadOrchestrationService, type IWorkloadOrchestrationService } from '@/api/services/workload/IWorkloadOrchestrationService'
import { LogManager } from '@/api/services/LogManager'
import type { ILogManager } from '@/api/services/ILogManager'
import { KinoticClusterInfoService, type IKinoticClusterInfoService } from '@/api/services/IKinoticClusterInfoService'
import { ClusterVulnerabilityService, type IClusterVulnerabilityService } from '@/api/services/IClusterVulnerabilityService'
import { VulnerabilityAdvisoryService, type IVulnerabilityAdvisoryService } from '@/api/services/IVulnerabilityAdvisoryService'
import { SystemOrganizationService, type ISystemOrganizationService } from '@/api/services/ISystemOrganizationService'
import { SystemMemberService, type ISystemMemberService } from '@/api/services/ISystemMemberService'
import { SystemAccessService, type ISystemAccessService } from '@/api/services/ISystemAccessService'
import { SystemAlertService, type ISystemAlertService } from '@/api/services/ISystemAlertService'
import { WatchEventService, type IWatchEventService } from '@/api/services/IWatchEventService'
import { LlmConfigurationService, type ILlmConfigurationService } from '@/api/services/ILlmConfigurationService'
import { SystemJobService, type ISystemJobService } from '@/api/services/ISystemJobService'
import { LicenseService, type ILicenseService } from '@/api/services/ILicenseService'
import { OrganizationActivityService, type IOrganizationActivityService } from '@/api/services/IOrganizationActivityService'
import { ServiceDirectoryBrowserService, type IServiceDirectoryBrowserService } from '@/api/services/IServiceDirectoryBrowserService'
import { SystemUseReviewService, type ISystemUseReviewService } from '@/api/services/ISystemUseReviewService'

export interface ISystemApiExtension {
    vmNodes: IVmNodeService
    workloads: IWorkloadService
    workloadOrchestration: IWorkloadOrchestrationService
    logManager: ILogManager
    clusterInfo: IKinoticClusterInfoService
    clusterVulnerabilities: IClusterVulnerabilityService
    vulnerabilityAdvisories: IVulnerabilityAdvisoryService
    systemOrganizations: ISystemOrganizationService
    systemMembers: ISystemMemberService
    systemAccess: ISystemAccessService
    systemAlerts: ISystemAlertService
    watchEvents: IWatchEventService
    llmConfigurations: ILlmConfigurationService
    systemJobs: ISystemJobService
    licenses: ILicenseService
    organizationActivities: IOrganizationActivityService
    serviceDirectory: IServiceDirectoryBrowserService
    useReviews: ISystemUseReviewService
}

export const SystemApiPlugin: KinoticPlugin<ISystemApiExtension> = {
    install(kinotic: IKinotic): ISystemApiExtension {
        return {
            vmNodes: new VmNodeServiceProxy(kinotic),
            workloads: new WorkloadServiceProxy(kinotic),
            workloadOrchestration: new WorkloadOrchestrationService(kinotic),
            logManager: new LogManager(kinotic),
            clusterInfo: new KinoticClusterInfoService(kinotic),
            clusterVulnerabilities: new ClusterVulnerabilityService(kinotic),
            vulnerabilityAdvisories: new VulnerabilityAdvisoryService(kinotic),
            systemOrganizations: new SystemOrganizationService(kinotic),
            systemMembers: new SystemMemberService(kinotic),
            systemAccess: new SystemAccessService(kinotic),
            systemAlerts: new SystemAlertService(kinotic),
            watchEvents: new WatchEventService(kinotic),
            llmConfigurations: new LlmConfigurationService(kinotic),
            systemJobs: new SystemJobService(kinotic),
            licenses: new LicenseService(kinotic),
            organizationActivities: new OrganizationActivityService(kinotic),
            serviceDirectory: new ServiceDirectoryBrowserService(kinotic),
            useReviews: new SystemUseReviewService(kinotic),
        }
    }
}
