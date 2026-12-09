/** A permission of the model, split into the type it is about and its short name. */
export interface PermissionName {
  /** The model name, such as project_can_edit. */
  name: string
  type: string
  /** The short name, such as can_edit. */
  permission: string
}

const TYPE_LABELS: Record<string, string> = {
  system: 'System',
  organization: 'Organization',
  application: 'Application',
  project: 'Project',
  entity_definition: 'Entity definition',
  vm_node: 'Worker node'
}

/** The readable name of a resource type: entity_definition is Entity definition. */
export function typeLabel(type: string): string {
  // a service's type may be the name of something every object inherits, such as `constructor`
  return Object.hasOwn(TYPE_LABELS, type) ? TYPE_LABELS[type]! : humanize(type)
}

/** Splits a model permission name, type_can_x, at its can_: entity_definition_can_read is about entity_definition. */
export function splitPermission(name: string): PermissionName {
  const at = name.indexOf('_can_')
  return at < 0
      ? { name, type: '', permission: name }
      : { name, type: name.substring(0, at), permission: name.substring(at + 1) }
}

/**
 * The permissions a set of roles bundles, each once, in the order of their model names.
 *
 * @param roles the roles
 * @param type  the resource type whose permissions are wanted, or none for those of every type
 */
export function permissionsOf(roles: { permissions: string[] }[], type?: string): string[] {
  const names = new Set<string>()
  for (const role of roles) {
    for (const permission of role.permissions) {
      if (type === undefined || splitPermission(permission).type === type) {
        names.add(permission)
      }
    }
  }
  return [...names].sort()
}

/** The readable name of a permission's short name: can_read is Read, can_manage_members is Manage members. */
export function permissionLabel(permission: string): string {
  return humanize(permission.startsWith('can_') ? permission.substring(4) : permission)
}

/** The permission that stands for every permission of every service of an application, which its built-in administrator holds. */
export const EVERY_SERVICE_PERMISSION = 'service_permission'

/**
 * A model permission as a role's permissions list it: entity_definition_can_read is Entity definition: read, and
 * a permission that names no type is its own name in words.
 */
export function describePermission(name: string): string {
  const split = splitPermission(name)
  let ret: string
  if (name === EVERY_SERVICE_PERMISSION) {
    ret = 'Every service'
  } else if (split.type === '') {
    ret = permissionLabel(split.permission)
  } else {
    ret = `${typeLabel(split.type)}: ${permissionLabel(split.permission).toLowerCase()}`
  }
  return ret
}

/**
 * A role's permissions in one line, as a role picker describes it: the first three, and how many more, then how
 * many entities a role of an application names.
 */
export function summarizeRole(role: { permissions: string[], definitionPermissions?: Record<string, string[]> }): string {
  const labels = role.permissions.map(describePermission)
  const named = Object.keys(role.definitionPermissions ?? {}).length
  if (named > 0) {
    labels.push(named === 1 ? '1 entity it names' : `${named} entities it names`)
  }
  return labels.length <= 3 ? labels.join(', ') : `${labels.slice(0, 3).join(', ')} and ${labels.length - 3} more`
}

/** Whether a failed request was refused by the gateway's authorization check. */
export function isAuthorizationError(err: unknown): boolean {
  const message = err instanceof Error ? err.message : String(err)
  return message.includes('Not authorized') || message.includes('AuthorizationException')
}

function humanize(name: string): string {
  const words = name.split('_').filter(word => word.length > 0).join(' ')
  return words.charAt(0).toUpperCase() + words.substring(1)
}
