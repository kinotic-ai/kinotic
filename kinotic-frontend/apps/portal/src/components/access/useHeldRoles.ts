import { computed, reactive, ref } from 'vue'
import type { Grant, RoleDefinition, Subject } from '@kinotic-ai/management-api'
import { settleAll } from '@kinotic-ai/frontend-common'
import { sameResource } from '@/util/access'
import { roleSourceOf } from './roleSource'

/** The roles a person or a group holds, as an editor ticks and unticks them. */
export interface HeldRoles {
  /** The roles that can be ticked: the ones granted on the whole application, or on the organization. */
  roles: RoleDefinition[]
  /** The ids of the roles ticked. */
  ticked: string[]
  /** The grants the subject holds on one part alone, such as one tenant or one project. */
  elsewhere: Grant[]
  /** Whether the editor differs from what the subject holds. */
  changed: boolean
  /** The name of a role, or its id for one the lists do not hold. */
  roleName(roleId: string): string
  /** Whether a grant made on one part alone is to be revoked. */
  isRemoved(grant: Grant): boolean
  /** Marks a grant made on one part alone to be revoked, or to be kept after all. */
  setRemoved(grant: Grant, removed: boolean): void
  /** Reads the roles and what the subject holds; a subject not created yet holds nothing. */
  load(subject: Subject | null): Promise<void>
  /**
   * Takes the changes as the editor shows them now: the roles ticked since the load, to grant, and the ones
   * unticked or removed, to revoke.
   *
   * @returns a function that makes those changes for a subject, and ends when every one of them has
   */
  plan(): (subject: Subject) => Promise<void>
}

/**
 * The roles of the organization, or of one application, with the ones a subject holds ticked: a role ticked is
 * granted to the subject on the whole application, or on the organization, and one unticked is revoked there.
 *
 * @param applicationId reads the application whose roles these are, or undefined for the organization's
 */
export function useHeldRoles(applicationId: () => string | undefined): HeldRoles {
  const defined = ref<RoleDefinition[]>([])
  const held = ref<Grant[]>([])
  const ticked = ref<string[]>([])
  const removed = ref(new Set<string>())
  // only the latest load's answer is kept, so an editor opened for another subject shows that subject's roles
  let loads = 0

  const source = computed(() => roleSourceOf(applicationId()))
  const onHome = computed(() => held.value.filter(grant => sameResource(grant.resource, source.value.home)))
  const elsewhere = computed(() => held.value.filter(grant => !sameResource(grant.resource, source.value.home)))
  const changed = computed(() => removed.value.size > 0
      || ticked.value.length !== onHome.value.length
      || onHome.value.some(grant => !ticked.value.includes(grant.roleId)))

  // a role has one grant to a subject on each resource, so the two name it
  function keyOf(grant: Grant): string {
    return `${grant.id}@${grant.resource.type}:${grant.resource.id}`
  }

  async function load(subject: Subject | null): Promise<void> {
    const thisLoad = ++loads
    const roles = source.value
    held.value = []
    ticked.value = []
    removed.value = new Set()
    const [foundRoles, foundGrants] = await Promise.all([roles.findRoles(), subject ? roles.findGrantsOf(subject) : Promise.resolve([])])
    if (thisLoad === loads) {
      defined.value = foundRoles
      held.value = foundGrants
      ticked.value = foundGrants.filter(grant => sameResource(grant.resource, roles.home)).map(grant => grant.roleId)
    }
  }

  function plan(): (subject: Subject) => Promise<void> {
    const roles = source.value
    const granted = ticked.value.filter(roleId => !onHome.value.some(grant => grant.roleId === roleId))
    const revoked = [
      ...onHome.value.filter(grant => !ticked.value.includes(grant.roleId)),
      ...elsewhere.value.filter(grant => removed.value.has(keyOf(grant)))
    ]
    return subject => settleAll([...granted.map(roleId => roles.grant(subject, roleId)), ...revoked.map(grant => roles.revoke(grant))])
  }

  return reactive({
    roles: computed(() => defined.value.filter(role => role.grantableOn.includes(source.value.home.type))),
    ticked,
    elsewhere,
    changed,
    roleName: (roleId: string) => defined.value.find(role => role.id === roleId)?.name ?? roleId,
    isRemoved: (grant: Grant) => removed.value.has(keyOf(grant)),
    setRemoved: (grant: Grant, isRemoved: boolean) => {
      const next = new Set(removed.value)
      if (isRemoved) {
        next.add(keyOf(grant))
      } else {
        next.delete(keyOf(grant))
      }
      removed.value = next
    },
    load,
    plan
  })
}
