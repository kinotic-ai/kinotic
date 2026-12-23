import type { Resource, RoleDefinition } from '@kinotic-ai/management-api'

// The model places a project and an entity definition equally far below an application
const SAME_DEPTH_ORDER = ['project', 'entity_definition']

function typeRank(type: string): number {
  const at = SAME_DEPTH_ORDER.indexOf(type)
  return at < 0 ? SAME_DEPTH_ORDER.length : at
}

/**
 * The home types of the built-in roles, outermost first: a type is above another when a role homed at the other may
 * be granted on it, so the fewer types a home's roles may be granted on, the higher it sits. Two types equally far
 * down are in the order members meet them, a project before the entity definitions it holds.
 */
export function homeTypes(roles: RoleDefinition[]): string[] {
  const reach = new Map<string, number>()
  for (const role of roles.filter(role => role.builtIn)) {
    reach.set(role.resourceType, role.grantableOn.length)
  }
  return [...reach.keys()].sort((a, b) => reach.get(a)! - reach.get(b)! || typeRank(a) - typeRank(b) || a.localeCompare(b))
}

/** The home types whose roles a role homed at the given type may bundle the permissions of: the type and those inside it. */
export function typesWithin(home: string, roles: RoleDefinition[]): string[] {
  return homeTypes(roles).filter(type => roles.some(role => role.builtIn && role.resourceType === type && role.grantableOn.includes(home)))
}

/** Whether two resources are the same node. */
export function sameResource(a: Resource, b: Resource): boolean {
  return a.type === b.type && a.id === b.id
}

/**
 * The portal path of where a resource's access is set: the organization's Access page, the Organization access
 * tab of an application's or a project's settings, or an entity definition's Access tab. A project's page sits
 * under its application and an entity definition's under both, so the ids of the ancestors the caller is looking
 * at are needed to build them; null when they are not known.
 */
export function accessPath(resource: Resource, context: { applicationId?: string, projectId?: string }): string | null {
  let ret: string | null
  const application = context.applicationId ? `/application/${encodeURIComponent(context.applicationId)}` : null
  switch (resource.type) {
    case 'organization':
      ret = '/access'
      break
    case 'application':
      ret = `/application/${encodeURIComponent(resource.id)}/settings?tab=organization-access`
      break
    case 'project':
      ret = application ? `${application}/project/${encodeURIComponent(resource.id)}/settings` : null
      break
    case 'entity_definition':
      ret = application && context.projectId
          ? `${application}/project/${encodeURIComponent(context.projectId)}/entities/${encodeURIComponent(resource.id)}?tab=access`
          : null
      break
    default:
      ret = null
  }
  return ret
}
