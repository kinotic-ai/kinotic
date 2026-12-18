// The zone constants live in @kinotic-ai/management-api's Zones; the system zone is
// re-exported here so this package's consumers can name the zone its services occupy
export { SYSTEM_API_ZONE } from '@kinotic-ai/management-api'

// Models
export * from '@/api/model/workload/VmNode'
export * from '@/api/model/workload/VmNodeState'
export * from '@/api/model/workload/VmNodeStatusType'
export * from '@/api/model/workload/VmProviderType'
export * from '@/api/model/workload/VmNodeRegistration'
export * from '@/api/model/workload/WorkloadStatusReport'
export * from '@/api/model/llm/LlmConfiguration'
export * from '@/api/model/llm/LlmProviderType'

// Services
export * from '@/api/services/workload/IVmNodeService'
export * from '@/api/services/workload/IWorkloadService'
export * from '@/api/services/workload/IWorkloadOrchestrationService'
export * from '@/api/services/workload/VmNodeOrchestrationServiceProxy'

// Plugin
export * from '@/api/SystemApiPlugin'

import type { ISystemApiExtension } from '@/api/SystemApiPlugin'

declare module '@kinotic-ai/core' {
    interface KinoticSingleton extends ISystemApiExtension {}
}
export * from '@/api/services/ILogManager'
export * from '@/api/services/LogManager'
export * from '@/api/model/cluster/KinoticClusterInfo'
export * from '@/api/model/cluster/KinoticNodeInfo'
export * from '@/api/model/cluster/ServerVulnerabilities'
export * from '@/api/services/IKinoticClusterInfoService'
export * from '@/api/services/IClusterVulnerabilityService'
export * from '@/api/model/OsvImportStatus'
export * from '@/api/services/IVulnerabilityAdvisoryService'
export * from '@/api/services/ISystemOrganizationService'
export * from '@/api/services/ISystemMemberService'
export * from '@/api/services/ISystemAlertService'
export * from '@/api/services/IWatchEventService'
export * from '@/api/services/ILlmConfigurationService'
export * from '@/api/model/SystemJobDescriptor'
export * from '@/api/services/ISystemJobService'
export * from '@/api/model/license/EnterpriseFeature'
export * from '@/api/model/license/LicenseStatus'
export * from '@/api/model/license/License'
export * from '@/api/services/ILicenseService'
export * from '@/api/model/ActivityFunnel'
export * from '@/api/model/ActivityFunnelStepType'
export * from '@/api/model/CampaignFunnel'
export * from '@/api/model/DeviceType'
export * from '@/api/model/MetaAdClick'
export * from '@/api/model/OrganizationActivity'
export * from '@/api/model/OrganizationActivitySnapshot'
export * from '@/api/model/OrganizationActivitySummary'
export * from '@/api/model/OrganizationActivityTrendPoint'
export * from '@/api/model/UtmTags'
export * from '@/api/services/IOrganizationActivityService'
export * from '@/api/model/directory/McpToolAnnotations'
export * from '@/api/model/directory/McpToolDefinition'
export * from '@/api/model/directory/RegisteredService'
export * from '@/api/services/IServiceDirectoryBrowserService'
export * from '@/api/model/use/UseConversationReview'
export * from '@/api/model/use/UseModelCall'
export * from '@/api/model/use/UseReviewedConversation'
export * from '@/api/model/use/UseTurnFlagType'
export * from '@/api/model/use/UseTurnRecord'
export * from '@/api/services/ISystemUseReviewService'
