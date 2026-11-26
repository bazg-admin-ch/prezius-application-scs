package ch.admin.bazg.prezius.application.domain.exception;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.common.exceptions.PreziusAccessDeniedException;

public class EmployeeNotAuthorizedForApplicationCategoryException extends PreziusAccessDeniedException {

    private static final String MESSAGE = "EMK Employee not authorized to access Application %s of type %s";

    public EmployeeNotAuthorizedForApplicationCategoryException(final Application application) {
        super(MESSAGE.formatted(application.getId(), application.getRegistrationDetailType().getType()));
    }
}
