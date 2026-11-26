package ch.admin.bazg.prezius.application.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusAccessDeniedException;

public class BusinessPartnerNotAllowedToCancelApplicationException extends PreziusAccessDeniedException {

    private static final String MESSAGE = "Business Partner not allowed to cancel application";

    public BusinessPartnerNotAllowedToCancelApplicationException() {
        super(MESSAGE);
    }
}
