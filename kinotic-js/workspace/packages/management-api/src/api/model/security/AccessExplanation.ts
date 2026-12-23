import type { Grant } from '@/api/model/security/Grant'

/**
 * Whether a subject holds a permission on a resource, and which grants give it. A grant gives the permission
 * when its role bundles the permission and it was made on the resource, or on a resource above it, to the
 * subject or to a group or a tenant the subject belongs to.
 */
export interface AccessExplanation {
    /** True when the subject holds the permission. */
    allowed: boolean
    /**
     * The grants that give the subject the permission, ordered from the resource to the resources above it.
     * Empty when the subject does not hold the permission. Also empty when the subject holds the permission
     * and none of the grants on the resource or above it accounts for it.
     */
    through: Grant[]
}
