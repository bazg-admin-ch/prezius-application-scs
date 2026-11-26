package ch.admin.bazg.prezius.application.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

import java.util.UUID;

public class ApplicationCannotBeDeletedException extends PreziusBusinessLogicException {

    private static final String MESSAGE = "Application %s can't be deleted";

    public ApplicationCannotBeDeletedException(final UUID applicationId) {
        super(MESSAGE.formatted(applicationId));
    }
}
