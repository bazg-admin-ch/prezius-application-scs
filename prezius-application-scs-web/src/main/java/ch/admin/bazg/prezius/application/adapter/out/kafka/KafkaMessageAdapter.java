package ch.admin.bazg.prezius.application.adapter.out.kafka;

import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort.RejectedDocument;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.event.application.ApplicationType;
import ch.admin.bazg.prezius.event.application.PreziusApplicationApprovedEvent;
import ch.admin.bazg.prezius.event.application.PreziusApplicationCreatedEvent;
import ch.admin.bazg.prezius.event.application.PreziusApplicationDeletedEvent;
import ch.admin.bazg.prezius.event.application.PreziusApplicationDocumentsRejectedEvent;
import ch.admin.bazg.prezius.event.application.PreziusApplicationReadyForApprovalEvent;
import ch.admin.bazg.prezius.event.application.PreziusApplicationSubmittedEvent;
import ch.admin.bazg.prezius.event.application.accepted.v1.PreziusApplicationAcceptedEvent;
import ch.admin.bazg.prezius.event.application.canceled.v1.PreziusApplicationCanceledEvent;
import ch.admin.bazg.prezius.event.application.draftrequireddocumentschanged.v1.PreziusDraftApplicationRequiredDocumentsChangedEvent;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@Profile("!mock-messagesender")
@Slf4j
@RequiredArgsConstructor
class KafkaMessageAdapter implements PublishTransactionalEventsPort {

    private static final String LOG_MESSAGE = "Sent {}: {}.";

    private final TransactionalOutbox outbox;

    @Override
    public void publishApplicationApprovedEvent(final Application application) {
        final PreziusApplicationApprovedEvent event = PreziusApplicationApprovedEventBuilder
                .create()
                .idempotenceId(application.getId().toString()) // an application can only be approved once
                .application(application.getId())
                .applicationType(ApplicationType.valueOf(application.getApplicationType().name()))
                .build();

        outbox.sendMessage(event, PreziusApplicationApprovedEvent.TypeRef.DEFAULT_TOPIC);

        log.info(LOG_MESSAGE, PreziusApplicationApprovedEvent.TypeRef.DEFAULT_TOPIC, application.getId());
    }

    @Override
    public void publishApplicationAcceptedEvent(final Application application) {
        final PreziusApplicationAcceptedEvent event = PreziusApplicationAcceptedEventBuilder
                .create()
                .idempotenceId(application.getId().toString()) // an application can only be accepted once
                .application(application)
                .build();

        outbox.sendMessage(event, PreziusApplicationAcceptedEvent.TypeRef.DEFAULT_TOPIC);

        log.info(LOG_MESSAGE, PreziusApplicationAcceptedEvent.TypeRef.DEFAULT_TOPIC, application.getId());
    }

    @Override
    public void publishApplicationCanceledEvent(final Application application, final ApplicationStatus previousStatus) {
        final PreziusApplicationCanceledEvent event = PreziusApplicationCanceledEventBuilder
                .create()
                .idempotenceId(application.getId().toString()) // an application can only be canceled once
                .application(application)
                .previousStatus(previousStatus)
                .build();

        outbox.sendMessage(event, PreziusApplicationCanceledEvent.TypeRef.DEFAULT_TOPIC);

        log.info(LOG_MESSAGE, PreziusApplicationCanceledEvent.TypeRef.DEFAULT_TOPIC, application.getId());
    }

    @Override
    public void publishApplicationCreatedEvent(final Application application) {
        final PreziusApplicationCreatedEvent event = PreziusApplicationCreatedEventBuilder
                .create()
                .idempotenceId(application.getId().toString()) // an application can only be created once
                .application(application)
                .build();

        outbox.sendMessage(event, PreziusApplicationCreatedEvent.TypeRef.DEFAULT_TOPIC);

        log.info(LOG_MESSAGE, PreziusApplicationCreatedEvent.TypeRef.DEFAULT_TOPIC, application.getId().toString());
    }

    @Override
    public void publishApplicationDeletedEvent(final Application application) {
        final PreziusApplicationDeletedEvent event = PreziusApplicationDeletedEventBuilder
                .create()
                .idempotenceId(application.getId().toString()) // an application can only be deleted once
                .application(application)
                .build();

        outbox.sendMessage(event, PreziusApplicationDeletedEvent.TypeRef.DEFAULT_TOPIC);

        log.info(LOG_MESSAGE, PreziusApplicationDeletedEvent.TypeRef.DEFAULT_TOPIC, application.getId().toString());
    }

    @Override
    public void publishApplicationDocumentsRejectedEvent(final Application application, final List<RejectedDocument> rejectedDocuments) {
        final List<ch.admin.bazg.prezius.event.application.RejectedDocument> avroRejectedDocuments = rejectedDocuments.stream()
                .map(rejectedDocument -> ch.admin.bazg.prezius.event.application.RejectedDocument.newBuilder()
                        .setDocumentType(rejectedDocument.documentType().name())
                        .setFileNames(rejectedDocument.fileNames())
                        .build())
                .toList();
        final PreziusApplicationDocumentsRejectedEvent event = PreziusApplicationDocumentsRejectedEventBuilder
                .create()
                .idempotenceId(UUID.randomUUID().toString()) // an application can have documents rejected several times
                .application(application)
                .rejectedDocuments(avroRejectedDocuments)
                .build();

        outbox.sendMessage(event, PreziusApplicationDocumentsRejectedEvent.TypeRef.DEFAULT_TOPIC);

        log.info(LOG_MESSAGE, PreziusApplicationDocumentsRejectedEvent.TypeRef.DEFAULT_TOPIC, application.getId().toString());
    }

    @Override
    public void publishApplicationReadyForApprovalEvent(final Application application) {
        final PreziusApplicationReadyForApprovalEvent event = PreziusApplicationReadyForApprovalEventBuilder
                .create()
                .idempotenceId(UUID.randomUUID().toString()) // an application can be ready for approval again after a rework request
                .application(application)
                .build();

        outbox.sendMessage(event, PreziusApplicationReadyForApprovalEvent.TypeRef.DEFAULT_TOPIC);

        log.info(LOG_MESSAGE, PreziusApplicationReadyForApprovalEvent.TypeRef.DEFAULT_TOPIC, application.getId().toString());
    }

    @Override
    public void publishDraftApplicationRequiredDocumentsChangedEvent(final Application application) {
        final PreziusDraftApplicationRequiredDocumentsChangedEvent event = PreziusDraftApplicationRequiredDocumentsChangedEventBuilder
                .create()
                .idempotenceId(UUID.randomUUID().toString()) // the required documents of a draft can change several times
                .application(application)
                .build();

        outbox.sendMessage(event, PreziusDraftApplicationRequiredDocumentsChangedEvent.TypeRef.DEFAULT_TOPIC);

        log.info(LOG_MESSAGE, PreziusDraftApplicationRequiredDocumentsChangedEvent.TypeRef.DEFAULT_TOPIC, application.getId());
    }

    @Override
    public void publishApplicationSubmittedEvent(final Application application) {
        final PreziusApplicationSubmittedEvent event = PreziusApplicationSubmittedEventBuilder
                .create()
                .idempotenceId(UUID.randomUUID().toString()) // an application can be resubmitted after a revision
                .application(application)
                .build();

        outbox.sendMessage(event, PreziusApplicationSubmittedEvent.TypeRef.DEFAULT_TOPIC);

        log.info(LOG_MESSAGE, PreziusApplicationSubmittedEvent.TypeRef.DEFAULT_TOPIC, application.getId().toString());
    }
}
