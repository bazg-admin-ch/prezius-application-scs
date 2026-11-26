package ch.admin.bazg.prezius.application.common.event;

import ch.admin.bazg.prezius.DocumentReference;
import ch.admin.bazg.prezius.FileUploadedReference;
import ch.admin.bazg.prezius.PreziusFileUploadedEvent;
import ch.admin.bazg.prezius.PreziusFileUploadedEventPayload;
import ch.admin.bazg.prezius.PreziusFileUploadedEventReferences;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventIdentity;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventPublisher;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PACKAGE)
public class PreziusFileUploadedEventGenerator {

    public static PreziusFileUploadedEvent generate(final UUID correlationId, final DocumentType documentType, final UUID fileId) {
        return PreziusFileUploadedEvent
                .newBuilder()
                .setIdentity(AvroDomainEventIdentity
                                     .newBuilder()
                                     .setEventId("12345678")
                                     .setIdempotenceId("abcdefgh")
                                     .setCreated(Instant.now())
                                     .build())
                .setType(AvroDomainEventType
                                 .newBuilder()
                                 .setName("PreziusFileUploadedEvent")
                                 .setVersion("1.4.0")
                                 .build())
                .setPublisher(AvroDomainEventPublisher
                                      .newBuilder()
                                      .setSystem("Dazit")
                                      .setService("Prezius")
                                      .build())
                .setReferences(PreziusFileUploadedEventReferences
                                       .newBuilder()
                                       .setDocumentReference(DocumentReference.newBuilder().setDocumentId("docId").build())
                                       .setFileUploadedReference(FileUploadedReference.newBuilder()
                                                                                     .setFileId(fileId.toString())
                                                                                     .setFileName("testFileName.pdf")
                                                                                     .build())
                                       .build())
                .setPayload(PreziusFileUploadedEventPayload
                                    .newBuilder()
                                    .setCorrelationId(correlationId.toString())
                                    .setDocumentType(documentType.name())
                                    .setPublishForBusinessPartner(false)
                                    .setDocumentSource("PREZIUS")
                                    .build())
                .setDomainEventVersion("1.0.1")
                .build();
    }
}
