package org.kinotic.app.internal.api.ee.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.Validate;
import org.kinotic.app.api.model.experience.ExperiencePreference;
import org.kinotic.app.internal.api.ee.repositories.ExperiencePreferenceRepository;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * What the users of an application asked the assistant to remember, each kept to the user who stated it: every
 * call names the user, and reads or changes that user's preferences in the application they are signed in to.
 */
@Component
@RequiredArgsConstructor
public class ExperiencePreferenceService {

    private static final int MAX_PREFERENCES = 50;
    private static final int MAX_TEXT_LENGTH = 500;

    private final ExperiencePreferenceRepository preferenceRepository;

    /**
     * @return the user's preferences, the oldest first
     */
    public Future<List<ExperiencePreference>> findPreferences(ApplicationParticipant participant) {
        return preferenceRepository.findAllForOwner(new ApplicationKey(participant.getOrganizationId(), participant.getApplicationId()),
                                                    participant.getId(), Pageable.ofSize(MAX_PREFERENCES))
                                   .map(page -> page.getContent());
    }

    /**
     * Remembers a preference of the user.
     *
     * @param text the preference, at most 500 characters
     * @return the stored preference; fails when the user already has 50
     */
    public Future<ExperiencePreference> savePreference(ApplicationParticipant participant, String text) {
        Validate.notBlank(text, "text is required");
        Validate.isTrue(text.length() <= MAX_TEXT_LENGTH, "A preference holds at most %d characters", MAX_TEXT_LENGTH);
        return findPreferences(participant).compose(existing -> {
            Validate.validState(existing.size() < MAX_PREFERENCES,
                                "%d preferences are remembered already; remove one first", MAX_PREFERENCES);
            ExperiencePreference preference = new ExperiencePreference().setId(UUID.randomUUID().toString())
                                                                        .setOrganizationId(participant.getOrganizationId())
                                                                        .setApplicationId(participant.getApplicationId())
                                                                        .setOwnerId(participant.getId())
                                                                        .setText(text.strip())
                                                                        .setCreated(new Date());
            // refreshed before returning, since the next turn and the chat's list read the preferences right after
            return preferenceRepository.createSync(preference, participant.getOrganizationId());
        });
    }

    /**
     * Forgets a preference of the user; fails unless the user stated it in the application they are signed in to.
     */
    public Future<Void> deletePreference(ApplicationParticipant participant, String preferenceId) {
        Validate.notBlank(preferenceId, "preferenceId is required");
        return preferenceRepository.findById(preferenceId, participant.getOrganizationId()).compose(preference -> {
            if (preference == null
                    || !participant.getApplicationId().equals(preference.getApplicationId())
                    || !participant.getId().equals(preference.getOwnerId())) {
                throw new ExperienceUnavailableException("That preference does not exist");
            }
            return preferenceRepository.deleteByIdSync(preference.getId(), preference.getOrganizationId());
        });
    }
}
