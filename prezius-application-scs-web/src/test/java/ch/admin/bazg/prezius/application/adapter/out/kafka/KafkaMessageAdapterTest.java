package ch.admin.bazg.prezius.application.adapter.out.kafka;

import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.common.AvroWhitelistExtension;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bazg.prezius.event.application.PreziusApplicationApprovedEvent;
import ch.admin.bazg.prezius.event.application.PreziusApplicationCreatedEvent;
import ch.admin.bazg.prezius.event.application.PreziusApplicationDeletedEvent;
import ch.admin.bazg.prezius.event.application.PreziusApplicationDocumentsRejectedEvent;
import ch.admin.bazg.prezius.event.application.PreziusApplicationReadyForApprovalEvent;
import ch.admin.bazg.prezius.event.application.PreziusApplicationSubmittedEvent;
import ch.admin.bazg.prezius.event.application.RejectedDocument;
import ch.admin.bazg.prezius.event.application.accepted.v1.PreziusApplicationAcceptedEvent;
import ch.admin.bazg.prezius.event.application.canceled.v1.PreziusApplicationCanceledEvent;
import ch.admin.bazg.prezius.event.application.draftrequireddocumentschanged.v1.PreziusDraftApplicationRequiredDocumentsChangedEvent;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(AvroWhitelistExtension.class)
@ExtendWith(MockitoExtension.class)
class KafkaMessageAdapterTest {

    @Mock
    private TransactionalOutbox transactionalOutbox;

    @InjectMocks
    private KafkaMessageAdapter adapterUnderTest;

    @Test
    void publishApplicationApprovedEvent_whenApplicationIsValid_thenCallTransactionalOutbox() {
        final var application = ApplicationGenerator.generate();

        adapterUnderTest.publishApplicationApprovedEvent(application);

        final var argumentCaptor = ArgumentCaptor.forClass(PreziusApplicationApprovedEvent.class);
        verify(transactionalOutbox).sendMessage(argumentCaptor.capture(), eq(PreziusApplicationApprovedEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(argumentCaptor.getValue().getReferences().getApplicationApprovedReference().getApplicationId()).isEqualTo(application.getId().toString());
        assertThat(argumentCaptor.getValue().getReferences().getApplicationApprovedReference().getApplicationType())
                .isEqualTo(ch.admin.bazg.prezius.event.application.ApplicationType.NEW_REGISTRATION);
        assertThat(argumentCaptor.getValue().getIdentity().getIdempotenceId()).isEqualTo(application.getId().toString());
    }

    @Test
    void givenDeletionApplication_whenPublishApplicationApprovedEvent_thenSendDeletionType() {
        final var application = ApplicationGenerator.generateWithApplicationType(ApplicationType.DELETION);

        adapterUnderTest.publishApplicationApprovedEvent(application);

        final var argumentCaptor = ArgumentCaptor.forClass(PreziusApplicationApprovedEvent.class);
        verify(transactionalOutbox).sendMessage(argumentCaptor.capture(), eq(PreziusApplicationApprovedEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(argumentCaptor.getValue().getReferences().getApplicationApprovedReference().getApplicationType())
                .isEqualTo(ch.admin.bazg.prezius.event.application.ApplicationType.DELETION);
    }

    @Test
    void publishApplicationAcceptedEvent_whenApplicationIsValid_thenCallTransactionalOutbox() {
        final var application = ApplicationGenerator.generate();

        adapterUnderTest.publishApplicationAcceptedEvent(application);

        final var argumentCaptor = ArgumentCaptor.forClass(PreziusApplicationAcceptedEvent.class);
        verify(transactionalOutbox).sendMessage(argumentCaptor.capture(), eq(PreziusApplicationAcceptedEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(argumentCaptor.getValue().getReferences().getApplicationReference().getApplicationId()).isEqualTo(application.getId().toString());
        assertThat(argumentCaptor.getValue().getReferences().getApplicationReference().getApplicationBusinessId()).isEqualTo(application.getBusinessId());
        assertThat(argumentCaptor.getValue().getReferences().getApplicationReference().getApplicationType()).isEqualTo(ch.admin.bazg.prezius.event.application.accepted.v1.ApplicationType.NEW_REGISTRATION);
        assertThat(argumentCaptor.getValue().getReferences().getBusinessPartnerReference().getBusinessPartnerId()).isEqualTo(application.getBusinessPartner().getId());
        assertThat(argumentCaptor.getValue().getIdentity().getIdempotenceId()).isEqualTo(application.getId().toString());
    }

    @Test
    void publishApplicationCanceledEvent_whenApplicationIsValid_thenCallTransactionalOutbox() {
        final var application = ApplicationGenerator.generate();
        final var previousStatus = ApplicationStatus.SUBMITTED;

        adapterUnderTest.publishApplicationCanceledEvent(application, previousStatus);

        final var argumentCaptor = ArgumentCaptor.forClass(PreziusApplicationCanceledEvent.class);
        verify(transactionalOutbox).sendMessage(argumentCaptor.capture(), eq(PreziusApplicationCanceledEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(argumentCaptor.getValue().getReferences().getApplicationReference().getApplicationId()).isEqualTo(application.getId().toString());
        assertThat(argumentCaptor.getValue().getReferences().getApplicationReference().getApplicationBusinessId()).isEqualTo(application.getBusinessId());
        assertThat(argumentCaptor.getValue().getIdentity().getIdempotenceId()).isEqualTo(application.getId().toString());
    }

    @Test
    void publishApplicationCanceledEvent_whenApplicationWasNotAccepted_thenAcceptedFieldIsFalse() {
        final var application = ApplicationGenerator.generateWithStatus(ApplicationStatus.CANCELLED);
        final var previousStatus = ApplicationStatus.SUBMITTED;

        adapterUnderTest.publishApplicationCanceledEvent(application, previousStatus);

        final var argumentCaptor = ArgumentCaptor.forClass(PreziusApplicationCanceledEvent.class);
        verify(transactionalOutbox).sendMessage(argumentCaptor.capture(), eq(PreziusApplicationCanceledEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(argumentCaptor.getValue().getReferences().getApplicationReference().getAccepted()).isFalse();
    }

    @Test
    void publishApplicationCanceledEvent_whenApplicationWasAccepted_thenAcceptedFieldIsTrue() {
        final var application = ApplicationGenerator.generateWithStatus(ApplicationStatus.CANCELLED);
        final var previousStatus = ApplicationStatus.AWAITING_CUSTOMER_ACTION;

        adapterUnderTest.publishApplicationCanceledEvent(application, previousStatus);

        final var argumentCaptor = ArgumentCaptor.forClass(PreziusApplicationCanceledEvent.class);
        verify(transactionalOutbox).sendMessage(argumentCaptor.capture(), eq(PreziusApplicationCanceledEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(argumentCaptor.getValue().getReferences().getApplicationReference().getAccepted()).isTrue();
    }

    @Test
    void publishApplicationCanceledEvent_whenPreviousStatusWasCustomerReviewRequested_thenAcceptedFieldIsFalse() {
        final var application = ApplicationGenerator.generateWithStatus(ApplicationStatus.CANCELLED);
        final var previousStatus = ApplicationStatus.CUSTOMER_REVIEW_REQUESTED;

        adapterUnderTest.publishApplicationCanceledEvent(application, previousStatus);

        final var argumentCaptor = ArgumentCaptor.forClass(PreziusApplicationCanceledEvent.class);
        verify(transactionalOutbox).sendMessage(argumentCaptor.capture(), eq(PreziusApplicationCanceledEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(argumentCaptor.getValue().getReferences().getApplicationReference().getAccepted()).isFalse();
    }

    @Test
    void publishApplicationCanceledEvent_whenPreviousStatusWasReadyForApproval_thenAcceptedFieldIsTrue() {
        final var application = ApplicationGenerator.generateWithStatus(ApplicationStatus.CANCELLED);
        final var previousStatus = ApplicationStatus.READY_FOR_APPROVAL;

        adapterUnderTest.publishApplicationCanceledEvent(application, previousStatus);

        final var argumentCaptor = ArgumentCaptor.forClass(PreziusApplicationCanceledEvent.class);
        verify(transactionalOutbox).sendMessage(argumentCaptor.capture(), eq(PreziusApplicationCanceledEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(argumentCaptor.getValue().getReferences().getApplicationReference().getAccepted()).isTrue();
    }

    @Test
    void publishApplicationCreatedEvent_whenApplicationIsValid_thenCallTransactionalOutbox() {
        final var application = ApplicationGenerator.generate();

        adapterUnderTest.publishApplicationCreatedEvent(application);

        final var argumentCaptor = ArgumentCaptor.forClass(PreziusApplicationCreatedEvent.class);
        verify(transactionalOutbox).sendMessage(argumentCaptor.capture(), eq(PreziusApplicationCreatedEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(argumentCaptor.getValue().getReferences().getApplicationReference().getApplicationId()).isEqualTo(application.getId().toString());
        assertThat(argumentCaptor.getValue().getIdentity().getIdempotenceId()).isEqualTo(application.getId().toString());
    }

    @Test
    void publishApplicationDeletedEvent_whenApplicationIsValid_thenCallTransactionalOutbox() {
        final var application = ApplicationGenerator.generate();

        adapterUnderTest.publishApplicationDeletedEvent(application);

        final var argumentCaptor = ArgumentCaptor.forClass(PreziusApplicationDeletedEvent.class);
        verify(transactionalOutbox).sendMessage(argumentCaptor.capture(), eq(PreziusApplicationDeletedEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(argumentCaptor.getValue().getReferences().getApplicationReference().getApplicationId()).isEqualTo(application.getId().toString());
        assertThat(argumentCaptor.getValue().getIdentity().getIdempotenceId()).isEqualTo(application.getId().toString());
    }

    @Test
    void publishApplicationDocumentsRejectedEvent_whenApplicationIsValid_thenCallTransactionalOutbox() {
        final var application = ApplicationGenerator.generate();
        final var rejectedDocuments = List.of(
                new PublishTransactionalEventsPort.RejectedDocument(DocumentType.MARK_IMAGE, List.of("mark-image.pdf")),
                new PublishTransactionalEventsPort.RejectedDocument(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, List.of("extract.pdf"))
        );

        adapterUnderTest.publishApplicationDocumentsRejectedEvent(application, rejectedDocuments);

        final var argumentCaptor = ArgumentCaptor.forClass(PreziusApplicationDocumentsRejectedEvent.class);
        verify(transactionalOutbox).sendMessage(argumentCaptor.capture(), eq(PreziusApplicationDocumentsRejectedEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(argumentCaptor.getValue().getReferences().getApplicationReference().getApplicationId()).isEqualTo(application.getId().toString());
        assertThat(argumentCaptor.getValue().getPayload().getRejectedDocuments())
                .extracting(RejectedDocument::getDocumentType, RejectedDocument::getFileNames)
                .containsExactlyInAnyOrder(
                        org.assertj.core.api.Assertions.tuple(DocumentType.MARK_IMAGE.name(), List.of("mark-image.pdf")),
                        org.assertj.core.api.Assertions.tuple(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER.name(), List.of("extract.pdf"))
                );
    }

    @Test
    void publishApplicationReadyForApprovalEvent_whenApplicationIsValid_thenCallTransactionalOutbox() {
        final var application = ApplicationGenerator.generate();

        adapterUnderTest.publishApplicationReadyForApprovalEvent(application);

        final var argumentCaptor = ArgumentCaptor.forClass(PreziusApplicationReadyForApprovalEvent.class);
        verify(transactionalOutbox).sendMessage(argumentCaptor.capture(), eq(PreziusApplicationReadyForApprovalEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(argumentCaptor.getValue().getReferences().getApplicationReference().getApplicationId()).isEqualTo(application.getId().toString());
    }

    @Test
    void publishDraftApplicationRequiredDocumentsChangedEvent_whenApplicationIsValid_thenCallTransactionalOutbox() {
        final var application = ApplicationGenerator.generate();

        adapterUnderTest.publishDraftApplicationRequiredDocumentsChangedEvent(application);

        final var argumentCaptor = ArgumentCaptor.forClass(PreziusDraftApplicationRequiredDocumentsChangedEvent.class);
        verify(transactionalOutbox).sendMessage(argumentCaptor.capture(), eq(PreziusDraftApplicationRequiredDocumentsChangedEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(argumentCaptor.getValue().getReferences().getApplicationReference().getApplicationId()).isEqualTo(application.getId().toString());
    }

    @Test
    void publishApplicationSubmittedEvent_whenApplicationIsValid_thenCallTransactionalOutbox() {
        final var application = ApplicationGenerator.generate();

        adapterUnderTest.publishApplicationSubmittedEvent(application);

        final var argumentCaptor = ArgumentCaptor.forClass(PreziusApplicationSubmittedEvent.class);
        verify(transactionalOutbox).sendMessage(argumentCaptor.capture(), eq(PreziusApplicationSubmittedEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(argumentCaptor.getValue().getReferences().getApplicationReference().getApplicationId()).isEqualTo(application.getId().toString());
    }
}
