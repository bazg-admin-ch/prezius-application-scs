package ch.admin.bazg.prezius.application.adapter.in.kafka;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.MarkApplicationsAsPaidUseCase;
import ch.admin.bazg.prezius.event.invoice.BillableKind;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoicePaidEvent;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
class PreziusInvoicePaidEventAdapter {

    private final MarkApplicationsAsPaidUseCase markApplicationsAsPaidUseCase;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PreziusInvoicePaidEvent event) {
        final var paidApplications = event.getReferences().getBillableReferences().stream()
                .filter(ref -> BillableKind.APPLICATION.equals(ref.getBillableKind()))
                .map(ref -> new MarkApplicationsAsPaidUseCase.PaidApplication(
                        UUID.fromString(ref.getBillableId()),
                        event.getPayload().getPaidAt()
                ))
                .toList();

        if (!paidApplications.isEmpty()) {
            markApplicationsAsPaidUseCase.process(new MarkApplicationsAsPaidUseCase.Input(paidApplications));
            log.info("Processed PreziusInvoicePaidEvent for {} application(s)", paidApplications.size());
        }
    }
}
