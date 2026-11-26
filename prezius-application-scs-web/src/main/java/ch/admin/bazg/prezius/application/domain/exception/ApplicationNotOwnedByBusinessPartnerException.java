package ch.admin.bazg.prezius.application.domain.exception;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.common.exceptions.PreziusAccessDeniedException;

public class ApplicationNotOwnedByBusinessPartnerException extends PreziusAccessDeniedException {

    private static final String MESSAGE = "Application %s is not owned by BP %s but by BP %s";

    public ApplicationNotOwnedByBusinessPartnerException(final Application application, final String expectedBusinessPartnerId) {
        super(MESSAGE.formatted(application.getId(), application.getBusinessPartner().getId(), expectedBusinessPartnerId));
    }
}
