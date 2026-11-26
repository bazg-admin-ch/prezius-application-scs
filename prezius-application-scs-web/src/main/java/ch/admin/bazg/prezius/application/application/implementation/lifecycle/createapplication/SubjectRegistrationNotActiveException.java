package ch.admin.bazg.prezius.application.application.implementation.lifecycle.createapplication;

import ch.admin.bazg.prezius.common.exceptions.PreziusValidationException;

import java.util.UUID;

class SubjectRegistrationNotActiveException extends PreziusValidationException {

    private static final String MESSAGE = "Application cannot be started because subject registration %s is not active";

    public SubjectRegistrationNotActiveException(final UUID subjectRegistrationId) {
        super(MESSAGE.formatted(subjectRegistrationId));
    }
}
