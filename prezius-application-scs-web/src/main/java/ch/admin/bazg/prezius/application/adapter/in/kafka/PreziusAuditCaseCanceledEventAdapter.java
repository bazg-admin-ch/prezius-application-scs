package ch.admin.bazg.prezius.application.adapter.in.kafka;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.CancelApplicationUseCase;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.event.application.PreziusAuditCaseCanceledEvent;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class PreziusAuditCaseCanceledEventAdapter {

    private final CancelApplicationUseCase cancelApplicationUseCase;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PreziusAuditCaseCanceledEvent event) {
        final String applicationId = event.getReferences().getAuditCaseReference().getApplicationId();
        if (applicationId == null) {
            return;
        }
        cancelApplicationUseCase.cancel(CancelApplicationUseCase.Input.builder()
                .applicationId(UUID.fromString(applicationId))
                .authenticatedActorType(ActorType.SYSTEM)
                .cancelReason(CancelApplicationUseCase.AUDIT_CANCELED_REASON)
                .expired(false)
                .throwErrorIfApplicationNotFound(false)
                .build());
    }
}
