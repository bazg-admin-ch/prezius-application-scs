package ch.admin.bazg.prezius.application.application.implementation.lifecycle.createapplication;

import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

class RenewalNotAllowedForRegistrationDetailTypeException extends PreziusBusinessLogicException {

    private static final String MESSAGE = "Renewal is not allowed for registration detail type %s because it has infinite validity";

    public RenewalNotAllowedForRegistrationDetailTypeException(final RegistrationDetailType registrationDetailType) {
        super(MESSAGE.formatted(registrationDetailType.getName()));
    }
}
