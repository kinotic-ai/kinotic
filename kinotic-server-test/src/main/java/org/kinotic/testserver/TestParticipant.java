package org.kinotic.testserver;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;
import org.kinotic.core.api.security.Participant;

import java.util.List;
import java.util.Map;

/**
 * A participant {@link TestSecurityService} authenticates: a member of an organization when it has an
 * {@code organizationId}, and a system participant otherwise.
 */
@Getter
@Setter
@NoArgsConstructor
@ToString
@Accessors(chain = true)
public class TestParticipant implements Participant {

    private String id;

    /** The organization the participant belongs to, or null for a system participant. */
    private String organizationId;

    private Map<String, String> metadata;

    private List<String> roles;

}
