package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.RequestCustomerRevisionUseCase.Input;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.RequestCustomerRevisionUseCase.RejectedDocument;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.application.ports.out.message.SendNotificationPort;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.exception.EmployeeNotAuthorizedForApplicationCategoryException;
import ch.admin.bazg.prezius.application.domain.exception.StatusTransitionNotAllowedException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationStatusHistory;
import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTracker;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class RequestCustomerRevisionHandlerIT extends ITBase {

    private final RequestCustomerRevisionHandler handlerUnderTest;

    @MockitoBean
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;

    @MockitoBean
    private final SendNotificationPort sendNotificationPort;

    @Test
    void whenInputIsInvalid_thenConstraintViolationExceptionThrown() {
        final Input input1 = new Input(null, List.of(RegistrationType.LICENCE), "reason", List.of(new RejectedDocument(UUID.randomUUID(), List.of("file.pdf"))));
        assertThatThrownBy(() -> handlerUnderTest.requestRevision(input1))
                .isInstanceOf(ConstraintViolationException.class);
        final Input input2 = new Input(UUID.randomUUID(), null, "reason", List.of(new RejectedDocument(UUID.randomUUID(), List.of("file.pdf"))));
        assertThatThrownBy(() -> handlerUnderTest.requestRevision(input2))
                .isInstanceOf(ConstraintViolationException.class);
        final Input input3 = new Input(UUID.randomUUID(), List.of(RegistrationType.LICENCE), null, List.of(new RejectedDocument(UUID.randomUUID(), List.of("file.pdf"))));
        assertThatThrownBy(() -> handlerUnderTest.requestRevision(input3))
                .isInstanceOf(ConstraintViolationException.class);
        final Input input4 = new Input(UUID.randomUUID(), List.of(RegistrationType.LICENCE), "reason", null);
        assertThatThrownBy(() -> handlerUnderTest.requestRevision(input4))
                .isInstanceOf(ConstraintViolationException.class);
        final Input input5 = new Input(UUID.randomUUID(), List.of(RegistrationType.LICENCE), "reason", List.of());
        assertThatThrownBy(() -> handlerUnderTest.requestRevision(input5))
                .isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void whenApplicationNotFound_thenApplicationNotFoundExceptionThrown() {
        final Input input = new Input(UUID.randomUUID(), List.of(RegistrationType.LICENCE), "reason", List.of(new RejectedDocument(UUID.randomUUID(), List.of("file.pdf"))));
        assertThatThrownBy(() -> handlerUnderTest.requestRevision(input))
                .isInstanceOf(ApplicationNotFoundException.class);
    }

    @Test
    void whenApplicationTypeNotAllowed_thenEmployeeNotAuthorizedForApplicationCategoryExceptionThrown() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.SUBMITTED)));

        final Input input = new Input(application.getId(), List.of(RegistrationType.AGREEMENT), "reason", List.of(new RejectedDocument(UUID.randomUUID(), List.of("file.pdf"))));
        assertThatThrownBy(() -> handlerUnderTest.requestRevision(input))
                .isInstanceOf(EmployeeNotAuthorizedForApplicationCategoryException.class);
    }

    @Test
    void whenApplicationTypeIsDeletion_thenStatusTransitionNotAllowedExceptionThrown() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.DELETION)
                .status(ApplicationStatus.SUBMITTED)));
        final Input input = new Input(application.getId(), List.of(RegistrationType.MARK), "reason", List.of(new RejectedDocument(UUID.randomUUID(), List.of("file.pdf"))));

        assertThatThrownBy(() -> handlerUnderTest.requestRevision(input))
                .isInstanceOf(StatusTransitionNotAllowedException.class);

        final var unchangedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(unchangedApp.getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
        verify(sendNotificationPort, never()).sendRequestCustomerRevisionNotification(any(Application.class), anyString(), anyList());
    }

    @ParameterizedTest
    @MethodSource("statusTransitionProvider")
    void whenStatusIsSubmittedOrReadyForApproval_thenTargetStatusSetAndHistoryCreated(final ApplicationStatus initialStatus, final ApplicationStatus expectedStatus) {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(initialStatus)));
        final String reason = "Revision requested";
        final Input input = new Input(application.getId(), List.of(application.getRegistrationDetailType().getType()), reason, List.of(new RejectedDocument(UUID.randomUUID(), List.of("file.pdf"))));

        handlerUnderTest.requestRevision(input);

        final var updatedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updatedApp.getStatus()).isEqualTo(expectedStatus);
        final List<ApplicationStatusHistory> history = applicationStatusHistoryJpaRepository.findAll();
        assertThat(history).satisfiesExactly(statusHistory -> {
            Assertions.assertThat(statusHistory.getApplication().getId()).isEqualTo(application.getId());
            Assertions.assertThat(statusHistory.getStatus()).isEqualTo(expectedStatus);
            Assertions.assertThat(statusHistory.getComment()).isEqualTo(reason);
            Assertions.assertThat(statusHistory.getChangedAt()).isNotNull();
        });
    }

    private static Stream<Arguments> statusTransitionProvider() {
        return Stream.of(
                Arguments.of(ApplicationStatus.SUBMITTED, ApplicationStatus.CUSTOMER_REVIEW_REQUESTED),
                Arguments.of(ApplicationStatus.READY_FOR_APPROVAL, ApplicationStatus.FINAL_REWORK_REQUESTED)
        );
    }

    @Test
    void whenDocumentIdsToReuploadSet_thenRequiredVersionUpdatedCorrectly() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.SUBMITTED)));
        final var savedApp = applicationRepository.save(application);

        final var doc1 = DocumentStatusTracker.createNew(application, DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION);
        doc1.trackNewUpload(UUID.randomUUID());
        final var doc2 = DocumentStatusTracker.createNew(application, DocumentType.MARK_IMAGE, DocumentGate.SUBMISSION);
        doc2.trackNewUpload(UUID.randomUUID());
        documentStatusTrackerJpaRepository.save(doc1);
        documentStatusTrackerJpaRepository.save(doc2);

        final Input input = new Input(savedApp.getId(), List.of(application.getRegistrationDetailType().getType()), "reason", List.of(new RejectedDocument(doc1.getId(), List.of("file.pdf"))));
        handlerUnderTest.requestRevision(input);

        final var updatedDoc1 = documentStatusTrackerJpaRepository.findById(doc1.getId()).orElseThrow();
        final var updatedDoc2 = documentStatusTrackerJpaRepository.findById(doc2.getId()).orElseThrow();
        assertThat(updatedDoc1.getRequiredVersion()).isEqualTo(updatedDoc1.getUploadedVersion() + 1);
        assertThat(updatedDoc2.getRequiredVersion()).isEqualTo(updatedDoc2.getUploadedVersion());
        verify(publishTransactionalEventsPort).publishApplicationDocumentsRejectedEvent(
                any(Application.class),
                eq(List.of(new PublishTransactionalEventsPort.RejectedDocument(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, List.of("file.pdf"))))
        );
    }

    @Test
    void whenRejectedDocumentHasFileNames_thenRejectedFileNamesRemovedFromUploadedFileNames() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.SUBMITTED)));
        final var savedApp = applicationRepository.save(application);

        final var doc = DocumentStatusTracker.createNew(application, DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION);
        doc.trackNewUpload(UUID.randomUUID(), "keep.pdf");
        doc.trackNewUpload(UUID.randomUUID(), "reject.pdf");
        documentStatusTrackerJpaRepository.save(doc);

        final Input input = new Input(savedApp.getId(), List.of(application.getRegistrationDetailType().getType()), "reason", List.of(new RejectedDocument(doc.getId(), List.of("reject.pdf"))));
        handlerUnderTest.requestRevision(input);

        final var updatedDoc = documentStatusTrackerJpaRepository.findById(doc.getId()).orElseThrow();
        assertThat(updatedDoc.getUploadedFileNameList()).containsExactly("keep.pdf");
    }

    @Test
    void whenRequestRevisionSucceeds_thenNotificationIsSent() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.SUBMITTED)));
        final var docTracker = DocumentStatusTracker.createNew(application, DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION);
        docTracker.trackNewUpload(UUID.randomUUID());
        documentStatusTrackerJpaRepository.save(docTracker);
        final Input input = new Input(application.getId(), List.of(application.getRegistrationDetailType().getType()), "revision reason", List.of(new RejectedDocument(docTracker.getId(), List.of("file.pdf"))));

        handlerUnderTest.requestRevision(input);

        verify(sendNotificationPort).sendRequestCustomerRevisionNotification(
                argThat(app -> app.getId().equals(application.getId())),
                eq("revision reason"),
                eq(List.of(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER))
        );
    }

    @ParameterizedTest
    @EnumSource(value = ApplicationStatus.class, names = {"DRAFT", "SUBMITTED", "READY_FOR_APPROVAL"}, mode = EnumSource.Mode.EXCLUDE)
    void whenStatusIsNotDraftOrSubmittedOrReadyForApproval_thenBusinessLogicException(final ApplicationStatus status) {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(status)));
        final String reason = "schnägg";
        final Input input = new Input(application.getId(), List.of(application.getRegistrationDetailType().getType()), reason, List.of(new RejectedDocument(UUID.randomUUID(), List.of("file.pdf"))));

        assertThatThrownBy(() -> handlerUnderTest.requestRevision(input))
                .isInstanceOf(PreziusBusinessLogicException.class);
        final var unchangedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(unchangedApp.getStatus()).isEqualTo(status);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
    }
}
