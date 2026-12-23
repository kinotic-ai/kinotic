package org.kinotic.domain.api.ee.services.use;

import io.vertx.core.Future;
import io.vertx.core.Vertx;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.Validate;
import org.kinotic.domain.api.ee.exceptions.UseUnavailableException;
import org.kinotic.domain.api.model.use.UsePreference;
import org.kinotic.domain.api.ee.repositories.UsePreferenceRepository;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.model.security.participant.ScopedParticipant;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * What users asked the assistant to remember, each kept to the user who stated it: every call names the user, and
 * reads or changes that user's preferences in the scope they are signed in to, an application's or an organization's.
 */
@Component
@RequiredArgsConstructor
public class UsePreferenceService {

    private static final int MAX_PREFERENCES = 50;
    private static final int MAX_TEXT_LENGTH = 500;
    private static final String SAVE_RUNNING = "Another preference is being saved; try again in a moment";

    private static final String SAVE_LOCK_PREFIX = "use.preference.save:";
    private static final Duration SAVE_LOCK_TIMEOUT = Duration.ofSeconds(2);

    private final UsePreferenceRepository preferenceRepository;
    private final Vertx vertx;

    /**
     * @return the user's preferences, the oldest first
     */
    public Future<List<UsePreference>> findPreferences(ScopedParticipant participant) {
        return preferenceRepository.findAllForOwner(participant.getScope(), participant.getId(), Pageable.ofSize(MAX_PREFERENCES))
                                   .map(page -> page.getContent());
    }

    /**
     * Remembers a preference of the user.
     *
     * @param text the preference, at most 500 characters
     * @return the stored preference; fails when the user already has 50
     */
    public Future<UsePreference> savePreference(ScopedParticipant participant, String text) {
        Validate.notBlank(text, "text is required");
        Validate.isTrue(text.length() <= MAX_TEXT_LENGTH, "A preference holds at most %d characters", MAX_TEXT_LENGTH);
        ParticipantScope scope = participant.getScope();
        // two saves that both counted the preferences below the limit would pass it together, so a user's saves in
        // a scope run one at a time across the cluster and the preferences are counted under the lock
        String lockName = SAVE_LOCK_PREFIX + scope.organizationId() + "--" + scope.applicationId() + "--" + participant.getId();
        return vertx.sharedData()
                    .getLockWithTimeout(lockName, SAVE_LOCK_TIMEOUT.toMillis())
                    .recover(e -> Future.failedFuture(new UseUnavailableException(SAVE_RUNNING)))
                    .compose(lock -> findPreferences(participant).compose(existing -> {
                        Validate.validState(existing.size() < MAX_PREFERENCES,
                                            "%d preferences are remembered already; remove one first", MAX_PREFERENCES);
                        UsePreference preference = new UsePreference().setId(UUID.randomUUID().toString())
                                                                      .setOrganizationId(scope.organizationId())
                                                                      .setApplicationId(scope.applicationId())
                                                                      .setOwnerId(participant.getId())
                                                                      .setText(text.strip())
                                                                      .setCreated(new Date());
                        // refreshed before returning, since the next turn and the chat's list read the preferences
                        // right after, as does the save that takes the lock next
                        return preferenceRepository.createSync(preference, preference.getOrganizationId());
                    }).onComplete(saved -> lock.release()));
    }

    /**
     * Forgets a preference of the user; fails unless the user stated it in the scope they are signed in to.
     */
    public Future<Void> deletePreference(ScopedParticipant participant, String preferenceId) {
        Validate.notBlank(preferenceId, "preferenceId is required");
        return preferenceRepository.findById(preferenceId, participant.getScope().organizationId()).compose(preference -> {
            if (preference == null
                    || !Objects.equals(participant.getScope().applicationId(), preference.getApplicationId())
                    || !participant.getId().equals(preference.getOwnerId())) {
                throw new UseUnavailableException("That preference does not exist");
            }
            return preferenceRepository.deleteByIdSync(preference.getId(), preference.getOrganizationId());
        });
    }
}
