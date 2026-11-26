package ch.admin.bazg.prezius.application.domain.exception;

import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

public class NotValidApplicationStartOptionException extends PreziusBusinessLogicException {

    private static final String MESSAGE = "No ApplicationStartOption found for %s:%s";

    public NotValidApplicationStartOptionException(final RegistrationDetailType detailType) {
        super(MESSAGE.formatted(detailType.getType(), detailType.getName()));
    }
}