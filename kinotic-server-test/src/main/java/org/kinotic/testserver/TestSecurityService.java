package org.kinotic.testserver;

import io.vertx.core.Future;
import org.kinotic.core.api.security.Participant;
import org.kinotic.core.api.security.AuthenticationContext;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.core.api.security.SecurityService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * {@link SecurityService} of the test server, which runs without the domain module's services and so
 * without the servers' security services (which resolve users from Elasticsearch).
 * It authenticates purely from the STOMP CONNECT headers with no
 * user store, so the {@code @kinotic-ai/core} suite can exercise the RPC mechanism in
 * isolation. The Kinotic CLI participant id maps to the ANONYMOUS role; every other client
 * maps to ADMIN. The participant belongs to the organization the {@code organizationId} header names, and is a
 * system participant without one.
 */
@Component
public class TestSecurityService implements SecurityService {

    private static final String CLI_PARTICIPANT_ID = "-42-Kinotic-CLI-42-";

    @Override
    public Future<Participant> authenticate(Map<String, String> authenticationInfo, AuthenticationContext context) {
        // STOMP preserves header case while HTTP callers lowercase; a case-insensitive view
        // lets both work with the same camelCase names.
        Map<String, String> authInfo = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        if (authenticationInfo != null) {
            authInfo.putAll(authenticationInfo);
        }

        String clientId = authInfo.get("clientId");
        String organizationId = authInfo.get("organizationId");

        String id = clientId != null ? clientId : "anonymous";
        List<String> roles = CLI_PARTICIPANT_ID.equals(clientId) ? List.of("ANONYMOUS") : List.of("ADMIN");
        Map<String, String> metadata = Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY,
                                               ParticipantConstants.PARTICIPANT_TYPE_USER);

        Participant participant = new TestParticipant().setId(id)
                                                        .setOrganizationId(organizationId)
                                                        .setMetadata(metadata)
                                                        .setRoles(roles);
        return Future.succeededFuture(participant);
    }

    @Override
    public Future<Participant> reauthenticate(Participant participant) {
        // there is no user store to resolve the participant against
        return Future.succeededFuture(participant);
    }
}
