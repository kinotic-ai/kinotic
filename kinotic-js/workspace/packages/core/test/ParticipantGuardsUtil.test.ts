import { describe, expect, it } from 'vitest'
import { AuthorizationException, requireParticipant, type IParticipant } from '../src'

interface Operator extends IParticipant {
    station: string
}

const OPERATOR = { id: 'operator', station: 'north', metadata: {}, roles: [] } as Operator
const VISITOR: IParticipant = { id: 'visitor', metadata: {}, roles: [] }

function isOperator(participant: IParticipant): participant is Operator {
    return 'station' in participant
}

describe('requireParticipant', () => {

    it('returns the participant narrowed to the type the guard names', () => {
        expect(requireParticipant(OPERATOR, isOperator).station).toBe('north')
    })

    it('refuses a participant the guard does not accept with only the generic message', () => {
        expect(() => requireParticipant(VISITOR, isOperator)).toThrow(AuthorizationException)
        expect(() => requireParticipant(VISITOR, isOperator)).toThrow('Access denied')
    })

    it('fails an invocation that carries no participant as a state error, not a refusal', () => {
        expect(() => requireParticipant(undefined, isOperator)).toThrow('No participant is bound to the invocation')
        expect(() => requireParticipant(undefined, isOperator)).not.toThrow(AuthorizationException)
    })
})
