package ch.admin.bazg.prezius.application.domain.domainservice.transition;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.AuditStatus;

public class AuditStatusNotPendingGuard implements TransitionGuard {

    @Override
    public Decision determineDecision(final Application application, final ActorType actorType) {
        if (application.getAuditStatus() != AuditStatus.PENDING) {
            return Decision.allowed();
        }
        return Decision.denied(ViolatedReasonType.AUDIT_PENDING);
    }
}
