package ch.admin.bazg.prezius.application.adapter.in.kafka;

import ch.admin.bazg.prezius.PreziusFileUploadedEvent;
import ch.admin.bazg.prezius.application.common.event.DatahubBusinessPartnerCreatedEventGenerator;
import ch.admin.bazg.prezius.application.common.event.DatahubBusinessPartnerUpdatedEventGenerator;
import ch.admin.bazg.prezius.application.common.event.PreziusFileUploadedEventGenerator;
import ch.admin.bazg.prezius.application.common.event.PreziusInvoiceDocumentUploadedEventGenerator;
import ch.admin.bazg.prezius.application.common.event.PreziusInvoiceExpiredEventGenerator;
import ch.admin.bazg.prezius.application.common.event.PreziusInvoicePaidEventGenerator;
import ch.admin.bazg.prezius.application.common.event.PreziusRegistrationCreatedEventGenerator;
import ch.admin.bazg.prezius.application.common.event.PreziusRegistrationUpdatedEventGenerator;
import ch.admin.bazg.prezius.application.common.AvroWhitelistExtension;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bazg.prezius.common.kafka.consumer.PreziusMessageConsumer;
import ch.admin.bazg.prezius.event.application.PreziusAuditCaseCanceledEvent;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoiceDocumentUploadedEvent;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoiceExpiredEvent;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoicePaidEvent;
import ch.admin.bazg.prezius.event.registration.v1.PreziusRegistrationCreatedEvent;
import ch.admin.bazg.prezius.event.registration.v1.PreziusRegistrationUpdatedEvent;
import ch.admin.bit.jeap.messaging.avro.AvroMessage;
import ch.admin.ezv.datahub.businesspartner.infrastructure.kafka.event.DatahubBusinesspartnerCreatedEvent;
import ch.admin.ezv.datahub.businesspartner.infrastructure.kafka.event.DatahubBusinesspartnerUpdatedEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.support.Acknowledgment;

import java.time.Instant;
import java.util.UUID;
import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

@SuppressWarnings("unchecked")
@ExtendWith(AvroWhitelistExtension.class)
@ExtendWith(MockitoExtension.class)
class KafkaEventConsumerTest {

    @InjectMocks
    private KafkaEventConsumer consumerUnderTest;

    @Mock
    private DatahubBusinessPartnerCreatedEventAdapter datahubBusinesspartnerCreatedEventAdapter;
    @Mock
    private DatahubBusinessPartnerUpdatedEventAdapter datahubBusinesspartnerUpdatedEventAdapter;
    @Mock
    private PreziusRegistrationCreatedEventAdapter preziusRegistrationCreatedEventAdapter;
    @Mock
    private PreziusRegistrationUpdatedEventAdapter preziusRegistrationUpdatedEventAdapter;
    @Mock
    private PreziusFileUploadedEventAdapter preziusFileUploadedEventAdapter;
    @Mock
    private PreziusInvoicePaidEventAdapter preziusInvoicePaidEventAdapter;
    @Mock
    private PreziusInvoiceExpiredEventAdapter preziusInvoiceExpiredEventAdapter;
    @Mock
    private PreziusInvoiceDocumentUploadedEventAdapter preziusInvoiceDocumentUploadedEventAdapter;

    @Mock
    private PreziusAuditCaseCanceledEventAdapter preziusAuditCaseCanceledEventAdapter;
    @Mock
    private Acknowledgment ack;

    @Mock
    private PreziusMessageConsumer preziusMessageConsumer;


    @Test
    void whenConsumeDatahubBusinessPartnerCreatedEvent_thenCallAdapter() {
        final DatahubBusinessPartnerCreatedEventGenerator generator = new DatahubBusinessPartnerCreatedEventGenerator();
        final DatahubBusinesspartnerCreatedEvent event = generator.generate("12345");

        consumerUnderTest.consume(event, ack);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(datahubBusinesspartnerCreatedEventAdapter).process(event);
    }

    @Test
    void whenConsumeDatahubBusinessPartnerUpdatedEvent_thenCallAdapter() {
        final DatahubBusinessPartnerUpdatedEventGenerator generator = new DatahubBusinessPartnerUpdatedEventGenerator();
        final DatahubBusinesspartnerUpdatedEvent event = generator.generate("12345");

        consumerUnderTest.consume(event, ack);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(datahubBusinesspartnerUpdatedEventAdapter).process(event);
    }

    @Test
    void whenPreziusRegistrationCreatedEvent_thenCallAdapter() {
        final PreziusRegistrationCreatedEvent event = new PreziusRegistrationCreatedEventGenerator().generate(UUID.randomUUID());

        consumerUnderTest.consume(event, ack);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(preziusRegistrationCreatedEventAdapter).process(event);
    }

    @Test
    void whenPreziusRegistrationUpdatedEvent_thenCallAdapter() {
        final PreziusRegistrationUpdatedEvent event = new PreziusRegistrationUpdatedEventGenerator().generate(UUID.randomUUID());

        consumerUnderTest.consume(event, ack);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(preziusRegistrationUpdatedEventAdapter).process(event);
    }

    @Test
    void whenPreziusFileUploadedEvent_thenCallAdapter() {
        final PreziusFileUploadedEvent event = PreziusFileUploadedEventGenerator.generate(UUID.randomUUID(), DocumentType.ADDITIONAL_DOCUMENT, UUID.randomUUID());

        consumerUnderTest.consume(event, ack);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(preziusFileUploadedEventAdapter).process(event);
    }

    @Test
    void whenPreziusInvoicePaidEvent_thenCallAdapter() {
        final PreziusInvoicePaidEvent event = PreziusInvoicePaidEventGenerator.generate(UUID.randomUUID(), Instant.now());

        consumerUnderTest.consume(event, ack);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(preziusInvoicePaidEventAdapter).process(event);
    }

    @Test
    void whenPreziusInvoiceExpiredEvent_thenCallAdapter() {
        final PreziusInvoiceExpiredEvent event = PreziusInvoiceExpiredEventGenerator.generate(UUID.randomUUID());

        consumerUnderTest.consume(event, ack);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(preziusInvoiceExpiredEventAdapter).process(event);
    }

    @Test
    void whenPreziusInvoiceDocumentUploadedEvent_thenCallAdapter() {
        final PreziusInvoiceDocumentUploadedEvent event = PreziusInvoiceDocumentUploadedEventGenerator.generate(UUID.randomUUID(), "https://example.com/invoice.pdf");

        consumerUnderTest.consume(event, ack);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(preziusInvoiceDocumentUploadedEventAdapter).process(event);
    }

    @Test
    void whenPreziusAuditCaseCanceledEvent_thenCallAdapter() {
        final PreziusAuditCaseCanceledEvent event = new PreziusAuditCaseCanceledEvent();

        consumerUnderTest.consume(event, ack);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(preziusAuditCaseCanceledEventAdapter).process(event);
    }

}
