import type {Identifiable} from '@/api/crud/Identifiable'

/**
 * Identifying information about a logged-in participant on the RPC layer.
 *
 * This is the base shape every participant shares, regardless of scope, and is what RPC-only
 * consumers work with directly. The Kinotic OS contract layers scope-typed participants on top
 * of it — see the participant types in {@code @kinotic-ai/management-api}.
 *
 * Mirrors the server {@code org.kinotic.core.api.security.Participant}.
 *
 * Created by Navíd Mitchell 🤪on 6/16/23.
 */
export interface IParticipant extends Identifiable<string> {

    /**
     * The identity of the participant.
     */
    id: string;

    /**
     * Key/value pairs carrying additional information about the participant.
     */
    metadata: Record<string, string>;

    /**
     * The roles the participant was authenticated with. A role granted in Kinotic OS is not among them: declare
     * the permission a function needs, and the gateway checks it before the call reaches the service.
     */
    roles: string[];
}
