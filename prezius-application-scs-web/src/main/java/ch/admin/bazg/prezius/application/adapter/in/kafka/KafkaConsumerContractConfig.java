package ch.admin.bazg.prezius.application.adapter.in.kafka;

import ch.admin.bazg.prezius.PreziusFileUploadedEvent;
import ch.admin.bazg.prezius.event.application.PreziusAuditCaseClosedEvent;
import ch.admin.bazg.prezius.event.application.PreziusAuditCaseCanceledEvent;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoiceDocumentUploadedEvent;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoiceExpiredEvent;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoicePaidEvent;
import ch.admin.bazg.prezius.event.registration.v1.PreziusRegistrationCreatedEvent;
import ch.admin.bazg.prezius.event.registration.v1.PreziusRegistrationUpdatedEvent;
import ch.admin.bit.jeap.messaging.annotations.JeapMessageConsumerContracts;
import ch.admin.ezv.datahub.businesspartner.infrastructure.kafka.event.DatahubBusinesspartnerCreatedEvent;
import ch.admin.ezv.datahub.businesspartner.infrastructure.kafka.event.DatahubBusinesspartnerUpdatedEvent;
import org.springframework.context.annotation.Configuration;

@JeapMessageConsumerContracts({
        DatahubBusinesspartnerCreatedEvent.TypeRef.class,
        DatahubBusinesspartnerUpdatedEvent.TypeRef.class,
        PreziusRegistrationCreatedEvent.TypeRef.class,
        PreziusRegistrationUpdatedEvent.TypeRef.class,
        PreziusFileUploadedEvent.TypeRef.class,
        PreziusInvoicePaidEvent.TypeRef.class,
        PreziusInvoiceExpiredEvent.TypeRef.class,
        PreziusInvoiceDocumentUploadedEvent.TypeRef.class,
        PreziusAuditCaseCanceledEvent.TypeRef.class,
        PreziusAuditCaseClosedEvent.TypeRef.class
})
@Configuration
class KafkaConsumerContractConfig {
}
