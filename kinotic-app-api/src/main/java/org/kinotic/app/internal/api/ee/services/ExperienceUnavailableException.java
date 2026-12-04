package org.kinotic.app.internal.api.ee.services;

/**
 * The User Specific Experience cannot serve the call, for a reason the user is told: the message is shown in the
 * chat as it is.
 */
public class ExperienceUnavailableException extends RuntimeException {

    public ExperienceUnavailableException(String message) {
        super(message);
    }
}
