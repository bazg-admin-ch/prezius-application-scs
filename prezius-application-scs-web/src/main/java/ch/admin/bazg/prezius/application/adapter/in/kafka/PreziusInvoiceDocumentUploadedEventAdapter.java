package ch.admin.bazg.prezius.application.adapter.in.kafka;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.SetInvoiceDocumentLinkUseCase;
import ch.admin.bazg.prezius.event.invoice.BillableKind;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoiceDocumentUploadedEvent;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
class PreziusInvoiceDocumentUploadedEventAdapter {

    private final SetInvoiceDocumentLinkUseCase setInvoiceDocumentLinkUseCase;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PreziusInvoiceDocumentUploadedEvent event) {
        final String documentLink = event.getReferences().getDocumentReference().getLink();

        final var applicationIds = event.getReferences().getBillableReferences().stream()
                .filter(ref -> BillableKind.APPLICATION.equals(ref.getBillableKind()))
                .map(ref -> UUID.fromString(ref.getBillableId()))
                .toList();

        if (!applicationIds.isEmpty()) {
            setInvoiceDocumentLinkUseCase.process(new SetInvoiceDocumentLinkUseCase.Input(
                    applicationIds,
                    documentLink
            ));
            log.info("Set invoice document link for {} application(s)", applicationIds.size());
        }
    }
}
