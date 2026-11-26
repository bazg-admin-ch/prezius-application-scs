package ch.admin.bazg.prezius.application.domain.valueobject;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ApplicationStatus {

    DRAFT(DocumentGate.SUBMISSION, 1),
    SUBMITTED(DocumentGate.SUBMISSION, 2),
    CUSTOMER_REVIEW_REQUESTED(DocumentGate.SUBMISSION, 2),
    AWAITING_CUSTOMER_ACTION(DocumentGate.APPROVAL, 3),
    AWAITING_PAYMENT(DocumentGate.APPROVAL, 3),
    READY_FOR_APPROVAL(DocumentGate.APPROVAL, 4),
    FINAL_REWORK_REQUESTED(DocumentGate.APPROVAL, 4),
    APPROVED(null, 5),
    CANCELLED(null, 5),
    ;

    private final DocumentGate documentGate;
    private final int phase;
}
