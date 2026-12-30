import type { ConnectedInfo } from '@kinotic-ai/core'
import { type ISessionState, SessionState } from '@kinotic-ai/frontend-common'
import { isSystemParticipant } from '@kinotic-ai/management-api'
import { reactive } from 'vue'

export interface ISystemUserState extends ISessionState {
}

export class SystemUserState extends SessionState implements ISystemUserState {

    public override async login(): Promise<ConnectedInfo> {
        const ret = await super.login()
        // This client admits system users only. A session established by any other
        // login surface is destroyed rather than admitted with narrower scope. The participant is read
        // from the connection this login opened: a login() queued behind it replaces the stored one.
        if (!isSystemParticipant(ret.participant)) {
            await this.logout()
            throw new Error('This client requires a system-scoped session')
        }
        return ret
    }
}

export const SYSTEM_USER_STATE: ISystemUserState = reactive(new SystemUserState())
