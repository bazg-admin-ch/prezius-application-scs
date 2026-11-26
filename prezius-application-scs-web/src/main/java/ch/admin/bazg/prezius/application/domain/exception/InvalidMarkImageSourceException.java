package ch.admin.bazg.prezius.application.domain.exception;

import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import ch.admin.bazg.prezius.common.exceptions.PreziusValidationException;

import java.util.UUID;

public class InvalidMarkImageSourceException extends PreziusValidationException {

    private static final String MESSAGE = "Invalid combination of markImageSource %s, markImageSourceRegistrationId %s and registrationDetailType %s.";

    public InvalidMarkImageSourceException(
            final MarkImageSourceType sourceType,
            final UUID markImageSourceRegistrationId,
            final RegistrationDetailType registrationDetailType) {
        super(MESSAGE.formatted(sourceType, markImageSourceRegistrationId, registrationDetailType.getName()));
    }
}

