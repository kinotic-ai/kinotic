import { type IterablePage, Kinotic, Pageable } from '@kinotic-ai/core'
import type { Group, UserParticipantIdentity } from '@kinotic-ai/management-api'

const GROUPS_PAGE_SIZE = 500
const MEMBERS_PAGE_SIZE = 100

/** Some of a group's members, and where the ones after them start. */
export interface GroupMembersPage {
  members: UserParticipantIdentity[]
  /** What reads the members after these, or null when these are the last. */
  next: string | null
}

/** The groups a groups list and its drawers work on: the organization's, or one application's. */
export interface GroupSource {
  /** Every group, since the lists and the pickers show all of them. */
  findGroups(): Promise<Group[]>
  saveGroup(group: Group): Promise<Group>
  deleteGroup(groupId: string): Promise<void>
  /** The members of a group from the start, or the ones after an earlier answer's {@link GroupMembersPage.next}. */
  findMembers(groupId: string, after: string | null): Promise<GroupMembersPage>
  addMember(groupId: string, userId: string): Promise<void>
  removeMember(groupId: string, userId: string): Promise<void>
  /** The ids of the groups a person is in. */
  findGroupsOf(userId: string): Promise<string[]>
}

/** The groups of the application of the given id, or the organization's own when none is given. */
export function groupSourceOf(applicationId?: string): GroupSource {
  let ret: GroupSource
  if (applicationId) {
    ret = {
      findGroups: async () => everyPage(await Kinotic.applicationAccess.findGroups(applicationId, Pageable.create(0, GROUPS_PAGE_SIZE))),
      saveGroup: group => Kinotic.applicationAccess.saveGroup(applicationId, group),
      deleteGroup: groupId => Kinotic.applicationAccess.deleteGroup(applicationId, groupId),
      // an application's default group holds every user it has, so its members are read a page at a time
      findMembers: async (groupId, after) => {
        const page = await Kinotic.applicationAccess.findGroupMembers(applicationId, groupId, Pageable.createWithCursor(after, MEMBERS_PAGE_SIZE))
        return { members: page.content ?? [], next: page.cursor ?? null }
      },
      addMember: (groupId, userId) => Kinotic.applicationAccess.addGroupMember(applicationId, groupId, userId),
      removeMember: (groupId, userId) => Kinotic.applicationAccess.removeGroupMember(applicationId, groupId, userId),
      findGroupsOf: userId => Kinotic.applicationAccess.findUserGroups(applicationId, userId)
    }
  } else {
    ret = {
      findGroups: async () => everyPage(await Kinotic.permissions.findGroups(Pageable.create(0, GROUPS_PAGE_SIZE))),
      saveGroup: group => Kinotic.permissions.saveGroup(group),
      deleteGroup: groupId => Kinotic.permissions.deleteGroup(groupId),
      findMembers: async groupId => ({ members: await Kinotic.permissions.findGroupMembers(groupId), next: null }),
      addMember: (groupId, userId) => Kinotic.permissions.addGroupMember(groupId, userId),
      removeMember: (groupId, userId) => Kinotic.permissions.removeGroupMember(groupId, userId),
      findGroupsOf: userId => Kinotic.permissions.findUserGroups(userId)
    }
  }
  return ret
}

/** Which tenants an application's user reaches with a role held on the whole application. */
export const TENANT_REACH = 'They reach the user\'s own tenant and the data that belongs to the whole application. A role on one of your services also reaches any tenant in a function that takes one.'

/** What holding a role through a group gives its members, said under the group's Roles card. */
export function groupRolesHint(group: Group | null, applicationId?: string): string {
  let ret: string
  if (!applicationId) {
    ret = 'Every member holds these roles on the organization and everything inside it.'
  } else if (group?.defaultGroup) {
    ret = 'Every user joins this group when created, so these roles are what a new user starts with. ' + TENANT_REACH
  } else {
    ret = 'Every member holds these roles across the application. ' + TENANT_REACH
  }
  return ret
}

async function everyPage(pages: IterablePage<Group>): Promise<Group[]> {
  const groups: Group[] = []
  for await (const page of pages) {
    groups.push(...(page.content ?? []))
  }
  return groups
}
