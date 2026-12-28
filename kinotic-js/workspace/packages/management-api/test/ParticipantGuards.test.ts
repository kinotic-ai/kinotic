import { describe, expect, it } from 'bun:test'
import type { IParticipant } from '@kinotic-ai/core'
import { isApplicationParticipant, isOrganizationParticipant, isSystemParticipant } from '../src/api/model/security/ParticipantGuards'

// Participants as the server serializes them: the base fields plus the scope discriminator and ids
const ORGANIZATION = { type: 'organization', id: 'org-user', organizationId: 'acme-org', metadata: {}, roles: [] } as unknown as IParticipant
const SYSTEM = { type: 'system', id: 'system-user', metadata: {}, roles: [] } as unknown as IParticipant
const APPLICATION = { type: 'application', id: 'app-user', organizationId: 'acme-org', applicationId: 'orders-app', metadata: {}, roles: [] } as unknown as IParticipant

describe('the participant guards', () => {

    it('accept the participants of their own scope alone', () => {
        const participants = [SYSTEM, ORGANIZATION, APPLICATION]

        expect(participants.filter(isSystemParticipant)).toEqual([SYSTEM])
        expect(participants.filter(isOrganizationParticipant).map(p => p.organizationId)).toEqual(['acme-org'])
        expect(participants.filter(isApplicationParticipant).map(p => p.applicationId)).toEqual(['orders-app'])
    })
})
