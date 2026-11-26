package ch.admin.bazg.prezius.application.adapter.in.kafka;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.MarkAuditAsCompletedUseCase;
import ch.admin.bazg.prezius.event.application.PreziusAuditCaseClosedEvent;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class PreziusAuditCaseClosedEventAdapter {

    private final MarkAuditAsCompletedUseCase markAuditAsCompletedUseCase;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PreziusAuditCaseClosedEvent event) {
        final String applicationId = event.getReferences().getAuditCaseReference().getApplicationId();
        if (applicationId != null) {
            markAuditAsCompletedUseCase.process(new MarkAuditAsCompletedUseCase.Input(
                    UUID.fromString(applicationId),
                    event.getIdentity().getCreated()));
        }
    }
}
