package ch.admin.bazg.prezius.application.application.implementation.lifecycle.updateapplication;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

import java.util.UUID;

class ApplicationDraftDetailsCannotBeUpdatedException extends PreziusBusinessLogicException {

    private static final String MESSAGE = "Application %s draft details can't be updated because it is not in DRAFT status";

    public ApplicationDraftDetailsCannotBeUpdatedException(final UUID applicationId) {
        super(MESSAGE.formatted(applicationId));
    }
}

