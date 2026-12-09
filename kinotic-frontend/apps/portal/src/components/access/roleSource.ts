import { Kinotic } from '@kinotic-ai/core'
import type { Grant, Resource, RoleDefinition, Subject } from '@kinotic-ai/management-api'
import { KinoticStates } from '@/states'

/**
 * The roles a roles list and the editors of who holds them work on: the organization's, or one application's.
 */
export interface RoleSource {
  /** The built-in roles and the custom ones. */
  findRoles(): Promise<RoleDefinition[]>
  /** The catalog a custom role is defined from: the model names of the permissions, by the type they are about. */
  findPermissions(): Promise<Record<string, string[]>>
  saveRole(role: RoleDefinition): Promise<RoleDefinition>
  deleteRole(roleId: string): Promise<void>
  /** Where a role ticked for a person or a group is granted: the whole application, or the organization. */
  home: Resource
  /** The grants made on the {@link home}, to anyone. */
  findHomeGrants(): Promise<Grant[]>
  /** The grants made to a subject itself, on the {@link home} and on whatever else each was made. */
  findGrantsOf(subject: Subject): Promise<Grant[]>
  /** Grants a role to a subject on the {@link home}. */
  grant(subject: Subject, roleId: string): Promise<Grant>
  /** Revokes a grant where it was made. */
  revoke(grant: Grant): Promise<void>
}

/** The roles of the application of the given id, or the organization's own when none is given. */
export function roleSourceOf(applicationId?: string): RoleSource {
  let ret: RoleSource
  if (applicationId) {
    const home: Resource = { type: 'application', id: applicationId }
    ret = {
      findRoles: () => Kinotic.applicationAccess.findRoles(applicationId),
      findPermissions: () => Kinotic.applicationAccess.findPermissions(applicationId),
      saveRole: role => Kinotic.applicationAccess.saveRole(applicationId, role),
      deleteRole: roleId => Kinotic.applicationAccess.deleteRole(applicationId, roleId),
      home,
      findHomeGrants: async () => madeOn(await Kinotic.applicationAccess.findGrants(applicationId, home), home),
      findGrantsOf: subject => Kinotic.applicationAccess.findSubjectGrants(applicationId, subject),
      grant: (subject, roleId) => Kinotic.applicationAccess.grant(applicationId, subject, roleId, home),
      revoke: grant => Kinotic.applicationAccess.revoke(applicationId, grant.resource, grant.id)
    }
  } else {
    // read when used, since the session names the organization once it is connected
    const home = (): Resource => ({ type: 'organization', id: KinoticStates.getUserState().getOrganizationId() })
    ret = {
      findRoles: () => Kinotic.permissions.findRoles(),
      findPermissions: () => Kinotic.permissions.findPermissions(),
      saveRole: role => Kinotic.permissions.saveRole(role),
      deleteRole: roleId => Kinotic.permissions.deleteRole(roleId),
      get home() {
        return home()
      },
      findHomeGrants: async () => madeOn(await Kinotic.permissions.findGrants(home()), home()),
      findGrantsOf: subject => Kinotic.permissions.findSubjectGrants(subject),
      grant: (subject, roleId) => Kinotic.permissions.grant(subject, roleId, home()),
      revoke: grant => Kinotic.permissions.revoke(grant.resource, grant.id)
    }
  }
  return ret
}

function madeOn(grants: Grant[], resource: Resource): Grant[] {
  return grants.filter(grant => grant.resource.type === resource.type && grant.resource.id === resource.id)
}
