package ch.admin.bazg.prezius.application.common.event;

import ch.admin.bazg.prezius.event.invoice.BillableKind;
import ch.admin.bazg.prezius.event.invoice.BillableReference;
import ch.admin.bazg.prezius.event.invoice.InvoiceExpiredPayload;
import ch.admin.bazg.prezius.event.invoice.InvoiceExpiredReferences;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoiceExpiredEvent;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventIdentity;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventPublisher;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PACKAGE)
public class PreziusInvoiceExpiredEventGenerator {

    public static PreziusInvoiceExpiredEvent generate(final UUID applicationId) {
        return PreziusInvoiceExpiredEvent
                .newBuilder()
                .setIdentity(AvroDomainEventIdentity
                        .newBuilder()
                        .setEventId(UUID.randomUUID().toString())
                        .setIdempotenceId(UUID.randomUUID().toString())
                        .setCreated(Instant.now())
                        .build())
                .setType(AvroDomainEventType
                        .newBuilder()
                        .setName("PreziusInvoiceExpiredEvent")
                        .setVersion("1.0.0")
                        .build())
                .setPublisher(AvroDomainEventPublisher
                        .newBuilder()
                        .setSystem("Dazit")
                        .setService("Prezius")
                        .build())
                .setReferences(InvoiceExpiredReferences
                        .newBuilder()
                        .setBillableReferences(List.of(BillableReference
                                .newBuilder()
                                .setType("Invoice")
                                .setBillableId(applicationId.toString())
                                .setBillableKind(BillableKind.APPLICATION)
                                .build()))
                        .build())
                .setPayload(InvoiceExpiredPayload.newBuilder().build())
                .setDomainEventVersion("1.0.0")
                .build();
    }
}
