package ch.admin.bazg.prezius.application.domain.exception;

import ch.admin.bazg.prezius.application.domain.domainservice.transition.TransitionGuard;
import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

public class StatusChangeTransitionGuardNotFulFilledException extends PreziusBusinessLogicException {
    public StatusChangeTransitionGuardNotFulFilledException(TransitionGuard.ViolatedReasonType violatedReason) {
        super("Status change transition guard not fulfilled. Violation reason: " + violatedReason);
    }
}
