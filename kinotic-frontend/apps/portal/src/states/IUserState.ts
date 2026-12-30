import type { ConnectedInfo, Participant } from '@kinotic-ai/core'
import { createDebug, type ISessionState, SessionState } from '@kinotic-ai/frontend-common'
import { isApplicationParticipant, isOrganizationParticipant } from '@kinotic-ai/management-api'
import { reactive } from 'vue'
import { findOrganization, rememberOrganization } from '@/pages/login/organizationLogin'

const debug = createDebug('user-state')

export interface IUserState extends ISessionState {

    /**
     * Returns the organization id of the authenticated participant. This client admits only
     * organization-scoped participants; it throws for application- and system-scoped participants.
     */
    getOrganizationId(): string

    /** The name of the authenticated participant's organization, or its id until the name has loaded. */
    getOrganizationName(): string
}

export class UserState extends SessionState implements IUserState {

    // the name of the organization the last login signed in to, with that organization's id
    private organizationName: { id: string, name: string } | null = null

    /**
     * Opens the realtime connection as {@link SessionState.login} does, and remembers the participant's
     * organization as the one this browser last signed in to, whichever sign-in method established the session.
     */
    public override async login(): Promise<ConnectedInfo> {
        const ret = await super.login()
        // read from the connection this login opened: a login() queued behind it replaces the stored one
        const organizationId = organizationIdOf(ret.participant)
        if (organizationId !== null) {
            rememberOrganization(organizationId)
            this.organizationName = null
            findOrganization(organizationId)
                .then(organization => {
                    // a later login of another organization owns the name by then
                    if (organization !== null && organizationId === organizationIdOf(this.connectedInfo?.participant)) {
                        this.organizationName = { id: organizationId, name: organization.name }
                    }
                })
                .catch(err => debug('Failed to load the name of organization %s: %O', organizationId, err))
        }
        return ret
    }

    public getOrganizationName(): string {
        // a reconnect can sign this tab in to another organization without a login
        const organizationId = this.getOrganizationId()
        return this.organizationName?.id === organizationId ? this.organizationName.name : organizationId
    }

    public getOrganizationId(): string {
        const ret = this.connectedInfo ? organizationIdOf(this.connectedInfo.participant) : null
        if (ret === null) {
            throw new Error('No organization id available — this client requires an organization-scoped session')
        }
        return ret
    }
}

function organizationIdOf(participant: Participant | null | undefined): string | null {
    // This client admits organization administrators only. An application-scoped participant
    // also carries an organizationId, so it is excluded explicitly rather than by absence.
    let ret: string | null = null
    if (participant && isOrganizationParticipant(participant) && !isApplicationParticipant(participant)) {
        ret = participant.organizationId
    }
    return ret
}

export const USER_STATE: IUserState = reactive(new UserState())
