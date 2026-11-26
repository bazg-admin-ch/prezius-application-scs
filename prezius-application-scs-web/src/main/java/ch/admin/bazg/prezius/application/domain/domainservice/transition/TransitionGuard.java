package ch.admin.bazg.prezius.application.domain.domainservice.transition;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;

import java.util.List;

public interface TransitionGuard {

    Decision determineDecision(Application registrationApplication, ActorType actorType);

    record Decision(boolean isAllowed, ViolatedReasonType violatedReasonType, List<DocumentType> missingDocuments) {

        public static Decision allowed() {
            return new Decision(true, null, List.of());
        }

        public static Decision denied(final ViolatedReasonType reason, final List<DocumentType> missingDocuments) {
            return new Decision(false, reason, missingDocuments);
        }
        public static Decision denied(final ViolatedReasonType reason) {
            return new Decision(false, reason, List.of());
        }
    }

    enum ViolatedReasonType {
        WRONG_ACTOR_TYPE,
        MISSING_DOCUMENTS,
        INVOICE_NOT_PAID,
        INVOICE_ALREADY_PAID,
        AUDIT_PENDING,
    }

}