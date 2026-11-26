package ch.admin.bazg.prezius.application.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

public class ApplicationTypeNotSupportedException extends PreziusBusinessLogicException {
    public ApplicationTypeNotSupportedException(final String message) {
        super(message);
    }
}
