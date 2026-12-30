import { MANAGEMENT_API_ZONE } from '@/api/Zones'
import { FunctionalIterablePage, type IKinotic, type IServiceProxy, type IterablePage, type Page, type Pageable } from '@kinotic-ai/core'
import type { AccessExplanation } from '@/api/model/security/AccessExplanation'
import type { ApplicationParticipantIdentity } from '@kinotic-ai/app-api'
import type { Grant } from '@kinotic-ai/app-api'
import type { Group } from '@/api/model/security/Group'
import type { Resource } from '@kinotic-ai/app-api'
import type { RoleDefinition } from '@kinotic-ai/app-api'
import type { Subject } from '@kinotic-ai/app-api'

/**
 * The access control of one application's users, in the application's own store: the roles its users and
 * machines can be granted, the application's own roles among them, the groups its users are gathered in, and the
 * grants made on the application, on one of its tenants, on one of its entity definitions or on a definition
 * within a tenant, which reach the rows below where they are made. A definition within a tenant is named
 * `<definition id>@<tenant id>`. Every function names the application, which must belong to the caller's
 * organization, and a subject named must be one of the application's own users or machines, one of its groups,
 * standing for every member of the group, or one of its tenants, standing for every user of that tenant.
 *
 * A role of the application's own says what its holders may do with each entity and each service of the
 * application: Accountant reads and edits the rows of Invoice and reads those of InventoryItem. Reading, editing
 * and deleting the rows of a definition are each held on their own.
 */
export interface IApplicationAccessService {

    /**
     * The catalog a role of the application's own is defined from: the model names of the permissions of a tenant
     * and of everything in it, such as entity_definition_can_read, grouped by the resource type they are about.
     */
    findPermissions(applicationId: string): Promise<Record<string, string[]>>

    /**
     * The built-in roles the application's model defines, then the application's own: a viewer, an editor and an
     * admin of a definition's rows, the same for every definition, and an admin of a tenant and of the application,
     * each with the permissions it bundles.
     */
    findRoles(applicationId: string): Promise<RoleDefinition[]>

    /**
     * Defines a role of the application's own, or reshapes one: with no id a new role is created, with the id of
     * one its name, description and permissions are replaced, which changes every grant of it at once. The role is
     * homed at the tenant, so it is granted on a tenant or on the application. Its permissions are held on
     * everything such a grant reaches, and its definitionPermissions on the entity definitions they name alone.
     * A built-in role cannot be saved, and a permission a tenant's role cannot bundle or a definition the
     * application does not hold is refused.
     */
    saveRole(applicationId: string, role: RoleDefinition): Promise<RoleDefinition>

    /** Deletes a role of the application's own that no grant holds. */
    deleteRole(applicationId: string, roleId: string): Promise<void>

    /** Lists the application's groups, its default group among them. */
    findGroups(applicationId: string, pageable: Pageable): Promise<IterablePage<Group>>

    /**
     * Creates a group of the application's users, or renames one it has. Every application has a default group
     * from the start, which each of its users joins when created, so the roles granted to that group are what a
     * user who signs up starts with.
     */
    saveGroup(applicationId: string, group: Group): Promise<Group>

    /** Deletes a group no grant holds. The application's default group cannot be deleted. */
    deleteGroup(applicationId: string, groupId: string): Promise<void>

    /**
     * The members of a group, a page at a time: an application's default group holds every user it has.
     * @param pageable a cursor page of at most 100 members
     */
    findGroupMembers(applicationId: string, groupId: string, pageable: Pageable): Promise<IterablePage<ApplicationParticipantIdentity>>

    /** Puts a user of the application in a group. */
    addGroupMember(applicationId: string, groupId: string, userId: string): Promise<void>

    /** Takes a user out of a group, the default group included. */
    removeGroupMember(applicationId: string, groupId: string, userId: string): Promise<void>

    /** The ids of the groups a user of the application is a member of, the default group among them. */
    findUserGroups(applicationId: string, userId: string): Promise<string[]>

    /**
     * The grants made to a subject itself, on whichever resource each was made: the roles a user or a machine was
     * given directly, the roles a group's members hold, or the roles every user of a tenant holds, each naming the
     * application, the tenant, the definition or the definition within a tenant it was made on. What a user holds
     * through a group or a tenant is listed for that group or tenant.
     */
    findSubjectGrants(applicationId: string, subject: Subject): Promise<Grant[]>

    /**
     * The grants that reach a resource: those made on it, then those made above it, on the tenant and the
     * definition of a definition within a tenant and on the application for everything but itself, each naming
     * the resource it was made on.
     * @param resource the application itself, one of its tenants, one of its entity definitions or a definition within a tenant
     */
    findGrants(applicationId: string, resource: Resource): Promise<Grant[]>

    /**
     * Grants a role to a user or a machine of the application, or with one grant to every member of one of its
     * groups or every user of one of its tenants: a grant on a definition within a tenant reaches
     * those rows alone, one on a tenant every definition's rows in that tenant, one on a definition its rows in
     * every tenant, and one on the application the rows of every definition in every tenant. A definition named
     * must be one the application holds, and a tenant named one the application has where its administrators
     * manage its tenants. The rows of a definition with MultiTenancyType.NONE belong to the application and to no
     * tenant, so a grant on a tenant reaches none of them, and one on such a definition within a tenant is refused.
     * An application's user is checked within its own tenant, so a role granted to
     * the application's default group on the application is the role each user starts with in its own tenant.
     * @param subject a user naming the identity id of one of the application's users or machines, a group naming
     *                the id of one of its groups, whose every member then holds the grant, or a tenant naming the
     *                id of one of its tenants, whose every user then holds it
     * @param roleId a built-in role's id, such as entity_definition.editor or tenant.admin, or the id of one of the application's own
     */
    grant(applicationId: string, subject: Subject, roleId: string, resource: Resource): Promise<Grant>

    /** Revokes a grant where it was made. */
    revoke(applicationId: string, resource: Resource, grantId: string): Promise<void>

    /**
     * Whether a user or a machine of the application, every member of one of its groups or every user of one of
     * its tenants holds a permission on a resource, and the grants it holds the permission through. It is
     * answered for where a call needing the permission is checked: a definition with MultiTenancyType.NONE named within
     * a tenant as the definition itself, and a permission of a type an application's service declares outside the
     * tenant on the application.
     * @param permission the permission's model name, such as entity_definition_can_read
     */
    explain(applicationId: string, subject: Subject, permission: string, resource: Resource): Promise<AccessExplanation>

}

export class ApplicationAccessService implements IApplicationAccessService {

    private readonly serviceProxy: IServiceProxy

    constructor(kinotic: IKinotic) {
        this.serviceProxy = kinotic.serviceProxy(`${MANAGEMENT_API_ZONE}~org.kinotic.management.api.services.security.ApplicationAccessService`)
    }

    public findPermissions(applicationId: string): Promise<Record<string, string[]>> {
        return this.serviceProxy.invoke('findPermissions', [applicationId])
    }

    public findRoles(applicationId: string): Promise<RoleDefinition[]> {
        return this.serviceProxy.invoke('findRoles', [applicationId])
    }

    public saveRole(applicationId: string, role: RoleDefinition): Promise<RoleDefinition> {
        return this.serviceProxy.invoke('saveRole', [applicationId, role])
    }

    public deleteRole(applicationId: string, roleId: string): Promise<void> {
        return this.serviceProxy.invoke('deleteRole', [applicationId, roleId])
    }

    public async findGroups(applicationId: string, pageable: Pageable): Promise<IterablePage<Group>> {
        const page: Page<Group> = await this.serviceProxy.invoke('findGroups', [applicationId, pageable])
        return new FunctionalIterablePage(pageable, page, (next: Pageable) => this.serviceProxy.invoke('findGroups', [applicationId, next]))
    }

    public saveGroup(applicationId: string, group: Group): Promise<Group> {
        return this.serviceProxy.invoke('saveGroup', [applicationId, group])
    }

    public deleteGroup(applicationId: string, groupId: string): Promise<void> {
        return this.serviceProxy.invoke('deleteGroup', [applicationId, groupId])
    }

    public async findGroupMembers(applicationId: string, groupId: string, pageable: Pageable): Promise<IterablePage<ApplicationParticipantIdentity>> {
        const page: Page<ApplicationParticipantIdentity> = await this.serviceProxy.invoke('findGroupMembers', [applicationId, groupId, pageable])
        return new FunctionalIterablePage(pageable, page, (next: Pageable) => this.serviceProxy.invoke('findGroupMembers', [applicationId, groupId, next]))
    }

    public addGroupMember(applicationId: string, groupId: string, userId: string): Promise<void> {
        return this.serviceProxy.invoke('addGroupMember', [applicationId, groupId, userId])
    }

    public removeGroupMember(applicationId: string, groupId: string, userId: string): Promise<void> {
        return this.serviceProxy.invoke('removeGroupMember', [applicationId, groupId, userId])
    }

    public findUserGroups(applicationId: string, userId: string): Promise<string[]> {
        return this.serviceProxy.invoke('findUserGroups', [applicationId, userId])
    }

    public findSubjectGrants(applicationId: string, subject: Subject): Promise<Grant[]> {
        return this.serviceProxy.invoke('findSubjectGrants', [applicationId, subject])
    }

    public findGrants(applicationId: string, resource: Resource): Promise<Grant[]> {
        return this.serviceProxy.invoke('findGrants', [applicationId, resource])
    }

    public grant(applicationId: string, subject: Subject, roleId: string, resource: Resource): Promise<Grant> {
        return this.serviceProxy.invoke('grant', [applicationId, subject, roleId, resource])
    }

    public revoke(applicationId: string, resource: Resource, grantId: string): Promise<void> {
        return this.serviceProxy.invoke('revoke', [applicationId, resource, grantId])
    }

    public explain(applicationId: string, subject: Subject, permission: string, resource: Resource): Promise<AccessExplanation> {
        return this.serviceProxy.invoke('explain', [applicationId, subject, permission, resource])
    }

}
