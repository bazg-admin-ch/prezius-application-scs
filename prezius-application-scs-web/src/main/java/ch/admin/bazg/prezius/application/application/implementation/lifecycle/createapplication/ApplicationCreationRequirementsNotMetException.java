package ch.admin.bazg.prezius.application.application.implementation.lifecycle.createapplication;

import ch.admin.bazg.prezius.application.domain.valueobject.startoption.StartBlockerType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

class ApplicationCreationRequirementsNotMetException extends PreziusBusinessLogicException {

    private static final String MESSAGE = "Application with detailType %s cannot be created for businessPartner %s because of blocker: %s";

    public ApplicationCreationRequirementsNotMetException(final RegistrationDetailType registrationDetailType, final String businessPartnerId, final StartBlockerType blockerType) {
        super(MESSAGE.formatted(registrationDetailType.getName(), businessPartnerId, blockerType.name()));
    }
}
