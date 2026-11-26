package ch.admin.bazg.prezius.application.common.event;

import ch.admin.bazg.prezius.event.application.AuditCaseClosedReference;
import ch.admin.bazg.prezius.event.application.BusinessPartnerReference;
import ch.admin.bazg.prezius.event.application.PreziusAuditCaseClosedEvent;
import ch.admin.bazg.prezius.event.application.PreziusAuditCaseClosedEventReferences;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventIdentity;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventPublisher;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class PreziusAuditCaseClosedEventGenerator {

    public static PreziusAuditCaseClosedEvent generate(final UUID applicationId) {
        final String auditCaseId = UUID.randomUUID().toString();
        return PreziusAuditCaseClosedEvent.newBuilder()
                .setDomainEventVersion("1.0.0")
                .setIdentity(AvroDomainEventIdentity.newBuilder()
                        .setEventId(UUID.randomUUID().toString())
                        .setIdempotenceId(auditCaseId)
                        .setCreated(Instant.now())
                        .build())
                .setType(AvroDomainEventType.newBuilder()
                        .setName("PreziusAuditCaseClosedEvent")
                        .setVersion("1.0.0")
                        .build())
                .setPublisher(AvroDomainEventPublisher.newBuilder()
                        .setSystem("PREZIUS")
                        .setService("prezius-audit-scs")
                        .build())
                .setReferences(PreziusAuditCaseClosedEventReferences.newBuilder()
                        .setAuditCaseReference(AuditCaseClosedReference.newBuilder()
                                .setType(applicationId == null ? "MANUAL" : "APPLICATION")
                                .setAuditCaseId(auditCaseId)
                                .setAuditCaseBusinessId("260101-PAUD-00-000001")
                                .setApplicationId(applicationId == null ? null : applicationId.toString())
                                .setApplicationBusinessId(applicationId == null ? null : "260101-PMAP-00-000001")
                                .build())
                        .setBusinessPartnerReference(BusinessPartnerReference.newBuilder()
                                .setBusinessPartnerId("12345")
                                .build())
                        .build())
                .build();
    }
}
