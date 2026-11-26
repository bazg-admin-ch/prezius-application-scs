package ch.admin.bazg.prezius.application.adapter.in.kafka;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.CancelApplicationUseCase;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.event.invoice.BillableKind;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoiceExpiredEvent;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
class PreziusInvoiceExpiredEventAdapter {

    private final CancelApplicationUseCase cancelApplicationUseCase;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PreziusInvoiceExpiredEvent event) {
        event.getReferences().getBillableReferences().stream()
                .filter(ref -> BillableKind.APPLICATION.equals(ref.getBillableKind()))
                .forEach(ref -> {
                    final UUID applicationId = UUID.fromString(ref.getBillableId());
                    cancelApplicationUseCase.cancel(CancelApplicationUseCase.Input.builder()
                            .applicationId(applicationId)
                            .authenticatedActorType(ActorType.SYSTEM)
                            .cancelReason("Invoice expired")
                            .expired(true)
                            .throwErrorIfApplicationNotFound(true)
                            .build());
                    log.info("Cancelled application {} due to invoice expiry", applicationId);
                });
    }
}
