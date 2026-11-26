package ch.admin.bazg.prezius.application.common.event;

import ch.admin.bazg.prezius.event.invoice.BillableKind;
import ch.admin.bazg.prezius.event.invoice.BillableReference;
import ch.admin.bazg.prezius.event.invoice.DocumentReference;
import ch.admin.bazg.prezius.event.invoice.InvoiceDocumentUploadedReferences;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoiceDocumentUploadedEvent;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventIdentity;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventPublisher;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PACKAGE)
public class PreziusInvoiceDocumentUploadedEventGenerator {

    public static PreziusInvoiceDocumentUploadedEvent generate(final UUID applicationId, final String documentLink) {
        return PreziusInvoiceDocumentUploadedEvent
                .newBuilder()
                .setIdentity(AvroDomainEventIdentity
                        .newBuilder()
                        .setEventId(UUID.randomUUID().toString())
                        .setIdempotenceId(UUID.randomUUID().toString())
                        .setCreated(Instant.now())
                        .build())
                .setType(AvroDomainEventType
                        .newBuilder()
                        .setName("PreziusInvoiceDocumentUploadedEvent")
                        .setVersion("1.0.0")
                        .build())
                .setPublisher(AvroDomainEventPublisher
                        .newBuilder()
                        .setSystem("Dazit")
                        .setService("Prezius")
                        .build())
                .setReferences(InvoiceDocumentUploadedReferences
                        .newBuilder()
                        .setBillableReferences(List.of(BillableReference
                                .newBuilder()
                                .setType("Invoice")
                                .setBillableId(applicationId.toString())
                                .setBillableKind(BillableKind.APPLICATION)
                                .build()))
                        .setDocumentReference(DocumentReference
                                .newBuilder()
                                .setType("documentLink")
                                .setLink(documentLink)
                                .build())
                        .build())
                .setDomainEventVersion("1.0.0")
                .build();
    }
}
