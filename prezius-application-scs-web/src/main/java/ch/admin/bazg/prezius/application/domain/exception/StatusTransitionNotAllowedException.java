package ch.admin.bazg.prezius.application.domain.exception;

import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

public class StatusTransitionNotAllowedException extends PreziusBusinessLogicException {
    public StatusTransitionNotAllowedException(final ApplicationStatus from, final ApplicationStatus to) {
        super("Status transition not allowed: %s -> %s".formatted(from.name(), to.name()));
    }
}

