package ch.admin.bazg.prezius.application.domain.domainservice.transition;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;

public class InvoiceNotPaidGuard implements TransitionGuard {
    @Override
    public Decision determineDecision(final Application application, final ActorType actorType) {
        if (!application.isPaid()) {
            return Decision.allowed();
        }
        return Decision.denied(ViolatedReasonType.INVOICE_ALREADY_PAID);
    }
}

