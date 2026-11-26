package ch.admin.bazg.prezius.application.adapter.in.kafka;

import ch.admin.bazg.prezius.PreziusFileUploadedEvent;
import ch.admin.bazg.prezius.common.kafka.consumer.PreziusMessageConsumer;
import ch.admin.bazg.prezius.event.application.PreziusAuditCaseCanceledEvent;
import ch.admin.bazg.prezius.event.application.PreziusAuditCaseClosedEvent;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoiceDocumentUploadedEvent;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoiceExpiredEvent;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoicePaidEvent;
import ch.admin.bazg.prezius.event.registration.v1.PreziusRegistrationCreatedEvent;
import ch.admin.bazg.prezius.event.registration.v1.PreziusRegistrationUpdatedEvent;
import ch.admin.ezv.datahub.businesspartner.infrastructure.kafka.event.DatahubBusinesspartnerCreatedEvent;
import ch.admin.ezv.datahub.businesspartner.infrastructure.kafka.event.DatahubBusinesspartnerUpdatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
@Profile("!test")
@RequiredArgsConstructor
class KafkaEventConsumer {

    private final DatahubBusinessPartnerCreatedEventAdapter datahubBusinesspartnerCreatedEventAdapter;
    private final DatahubBusinessPartnerUpdatedEventAdapter datahubBusinesspartnerUpdatedEventAdapter;
    private final PreziusRegistrationCreatedEventAdapter preziusRegistrationCreatedEventAdapter;
    private final PreziusRegistrationUpdatedEventAdapter preziusRegistrationUpdatedEventAdapter;
    private final PreziusFileUploadedEventAdapter preziusFileUploadedEventAdapter;
    private final PreziusInvoicePaidEventAdapter preziusInvoicePaidEventAdapter;
    private final PreziusInvoiceExpiredEventAdapter preziusInvoiceExpiredEventAdapter;
    private final PreziusInvoiceDocumentUploadedEventAdapter preziusInvoiceDocumentUploadedEventAdapter;
    private final PreziusAuditCaseCanceledEventAdapter preziusAuditCaseCanceledEventAdapter;
    private final PreziusAuditCaseClosedEventAdapter preziusAuditCaseClosedEventAdapter;

    private final PreziusMessageConsumer messageConsumer;

    @KafkaListener(topics = DatahubBusinesspartnerCreatedEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final DatahubBusinesspartnerCreatedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> datahubBusinesspartnerCreatedEventAdapter.process(event), event, ack);
    }

    @KafkaListener(topics = DatahubBusinesspartnerUpdatedEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final DatahubBusinesspartnerUpdatedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> datahubBusinesspartnerUpdatedEventAdapter.process(event), event, ack);
    }

    @KafkaListener(topics = PreziusRegistrationCreatedEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final PreziusRegistrationCreatedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> preziusRegistrationCreatedEventAdapter.process(event), event, ack);
    }

    @KafkaListener(topics = PreziusRegistrationUpdatedEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final PreziusRegistrationUpdatedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> preziusRegistrationUpdatedEventAdapter.process(event), event, ack);
    }

    @KafkaListener(topics = PreziusFileUploadedEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final PreziusFileUploadedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> preziusFileUploadedEventAdapter.process(event), event, ack);
    }

    @KafkaListener(topics = PreziusInvoicePaidEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final PreziusInvoicePaidEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> preziusInvoicePaidEventAdapter.process(event), event, ack);
    }

    @KafkaListener(topics = PreziusInvoiceExpiredEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final PreziusInvoiceExpiredEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> preziusInvoiceExpiredEventAdapter.process(event), event, ack);
    }

    @KafkaListener(topics = PreziusInvoiceDocumentUploadedEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final PreziusInvoiceDocumentUploadedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> preziusInvoiceDocumentUploadedEventAdapter.process(event), event, ack);
    }

    @KafkaListener(topics = PreziusAuditCaseCanceledEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final PreziusAuditCaseCanceledEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> preziusAuditCaseCanceledEventAdapter.process(event), event, ack);
    }
    @KafkaListener(topics = PreziusAuditCaseClosedEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final PreziusAuditCaseClosedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> preziusAuditCaseClosedEventAdapter.process(event), event, ack);
    }

}
