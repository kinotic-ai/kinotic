import {AuthorizationException} from './AuthorizationException'
import type {IParticipant} from './IParticipant'

/**
 * Returns the participant that called a service, narrowed by {@code guard} to the type the service requires.
 * A {@link Context} method passes the participant its {@code ServiceContext} carries.
 *
 * @param participant the calling participant, or undefined when the invocation carries none
 * @param guard the type guard the caller must satisfy
 * @return the participant narrowed to the guard's type
 * @throws Error if no participant is bound to the invocation
 * @throws AuthorizationException if the participant does not satisfy the guard
 */
export function requireParticipant<T extends IParticipant>(participant: IParticipant | undefined,
                                                          guard: (participant: IParticipant) => participant is T): T {
    if (!participant) {
        throw new Error('No participant is bound to the invocation')
    }
    if (!guard(participant)) {
        // Only the generic message reaches the caller, so a response cannot be probed for the participants
        // the service serves
        throw new AuthorizationException('Access denied')
    }
    return participant
}
