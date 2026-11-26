package ch.admin.bazg.prezius.application.application.implementation.lifecycle.createapplication;

import ch.admin.bazg.prezius.common.exceptions.PreziusValidationException;

import java.util.UUID;

class SubjectRegistrationNotOwnedByBusinessPartnerException extends PreziusValidationException {

    private static final String MESSAGE = "Application cannot be started because subject registration %s is not owned by business partner %s";

    public SubjectRegistrationNotOwnedByBusinessPartnerException(final UUID subjectRegistrationId, final String businessPartnerId) {
        super(MESSAGE.formatted(subjectRegistrationId, businessPartnerId));
    }
}
