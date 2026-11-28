/**
 * The zones of the Kinotic OS services: `app-api` contains the data plane for applications,
 * `management-api` contains the services organizations manage their applications through, and
 * `system-api` contains the system's own services. An application's own services live in its
 * `app.<organizationId>.<applicationId>` zone, which `appZone` of `@kinotic-ai/app-api` builds.
 * The gateway enforces which zones a participant may address on every send and subscribe.
 */

// The data plane zone lives in @kinotic-ai/persistence, whose services occupy it, and is
// re-exported here so consumers can reach the zone of every Kinotic OS service from one import
export { APP_API_ZONE } from '@kinotic-ai/persistence'

/**
 * The zone for the services organizations use to manage their members, applications and
 * entity definitions
 */
export const MANAGEMENT_API_ZONE = 'management-api'

/**
 * The zone for the system's own services, only reachable by system participants
 */
export const SYSTEM_API_ZONE = 'system-api'
