package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.SubmitApplicationUseCase.Input;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.application.domain.exception.StatusChangeTransitionGuardNotFulFilledException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationStatusHistory;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class SubmitApplicationHandlerIT extends ITBase {

    private final SubmitApplicationHandler handlerUnderTest;

    @MockitoBean
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Test
    void whenInputIsInvalid_thenConstraintViolationExceptionThrown() {
        // Null applicationId
        final Input input1 = new Input(null, "bp1");
        assertThatThrownBy(() -> handlerUnderTest.submit(input1))
                .isInstanceOf(ConstraintViolationException.class);

        // Blank allowedBusinessPartnerId
        final Input input2 = new Input(UUID.randomUUID(), "");
        assertThatThrownBy(() -> handlerUnderTest.submit(input2))
                .isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @EnumSource(value = ApplicationStatus.class,
                names = {"DRAFT", "CUSTOMER_REVIEW_REQUESTED"})
    void whenBusinessPartnerSubmitsApplicationInAllowedStatus_thenStatusChangesAndHistoryCreated(final ApplicationStatus status) {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(status)));
        final Input input = new Input(application.getId(), application.getBusinessPartner().getId());

        handlerUnderTest.submit(input);

        final var updatedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updatedApp.getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
        final List<ApplicationStatusHistory> history = applicationStatusHistoryJpaRepository.findAll();
        assertThat(history).satisfiesExactly(h -> {
            assertThat(h.getApplication().getId()).isEqualTo(application.getId());
            assertThat(h.getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
            assertThat(h.getComment()).isNull();
            assertThat(h.getChangedAt()).isNotNull();
        });
    }

    @Test
    void whenBusinessPartnerSubmitsApplicationOfAnotherBP_thenExceptionAndNoChange() {
        final String bpId2 = "bp2";
        storageHelper.store(BusinessPartnerGenerator.generate(b -> b.id(bpId2)));
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.DRAFT)));
        final Input input = new Input(application.getId(), bpId2);

        assertThatThrownBy(() -> handlerUnderTest.submit(input))
                .isInstanceOf(ApplicationNotOwnedByBusinessPartnerException.class);
        final var unchangedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(unchangedApp.getStatus()).isEqualTo(ApplicationStatus.DRAFT);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
    }

    @Test
    void whenApplicationDoesNotExist_thenApplicationNotFoundExceptionThrown() {
        final Input input = new Input(UUID.randomUUID(), "bp1");
        assertThatThrownBy(() -> handlerUnderTest.submit(input))
                .isInstanceOf(ApplicationNotFoundException.class);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(value = ApplicationStatus.class,
                names = {"SUBMITTED", "AWAITING_CUSTOMER_ACTION", "AWAITING_PAYMENT", "READY_FOR_APPROVAL", "FINAL_REWORK_REQUESTED", "APPROVED",
                         "CANCELLED"})
    void whenBPSubmitsApplicationNotInAllowedStatus_thenNoChangeAndBusinessLogicException(final ApplicationStatus status) {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(status)));
        final Input input = new Input(application.getId(), application.getBusinessPartner().getId());

        assertThatThrownBy(() -> handlerUnderTest.submit(input))
                .isInstanceOf(PreziusBusinessLogicException.class);
        final var unchangedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(unchangedApp.getStatus()).isEqualTo(status);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
    }

    @Test
    void whenSubmitApplication_thenEventIsPublished() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.DRAFT)));
        final Input input = new Input(application.getId(), application.getBusinessPartner().getId());

        handlerUnderTest.submit(input);

        verify(publishTransactionalEventsPort).publishApplicationSubmittedEvent(any(Application.class));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("renewalDocumentTypes")
    void givenRenewalWithoutDocument_whenSubmitting_thenRejectSubmission(
            final RegistrationDetailType registrationDetailType) {
        final var businessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var application = storageHelper.store(Application.createRenewal(
                registrationDetailType, businessPartner, "Juwelier", null, UUID.randomUUID()));
        final Input input = new Input(application.getId(), businessPartner.getId());

        assertThat(documentStatusTrackerJpaRepository.findAll())
                .singleElement()
                .satisfies(tracker -> {
                    assertThat(tracker.getDocumentType())
                            .isEqualTo(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER);
                    assertThat(tracker.getDocumentGate()).isEqualTo(DocumentGate.SUBMISSION);
                    assertThat(tracker.isFulfilled()).isFalse();
                });

        assertThatThrownBy(() -> handlerUnderTest.submit(input))
                .isInstanceOf(StatusChangeTransitionGuardNotFulFilledException.class)
                .hasMessageContaining("MISSING_DOCUMENTS");

        final var rejectedApplication = applicationRepository.findById(application.getId())
                .orElseThrow();
        assertThat(rejectedApplication.getStatus()).isEqualTo(ApplicationStatus.DRAFT);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
        verify(publishTransactionalEventsPort, never())
                .publishApplicationSubmittedEvent(any(Application.class));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("renewalDocumentTypes")
    void givenRenewalWithUploadedDocument_whenSubmitting_thenSubmitApplication(
            final RegistrationDetailType registrationDetailType) {
        final var businessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var application = storageHelper.store(Application.createRenewal(
                registrationDetailType, businessPartner, "Juwelier", null, UUID.randomUUID()));
        final Input input = new Input(application.getId(), businessPartner.getId());

        final var tracker = documentStatusTrackerJpaRepository.findAll().getFirst();
        tracker.trackNewUpload(UUID.randomUUID(), "commercial-register-extract.pdf");
        documentStatusTrackerJpaRepository.save(tracker);

        handlerUnderTest.submit(input);

        final var submittedApplication = applicationRepository.findById(application.getId())
                .orElseThrow();
        assertThat(submittedApplication.getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
        verify(publishTransactionalEventsPort)
                .publishApplicationSubmittedEvent(any(Application.class));
    }

    private static Stream<RegistrationDetailType> renewalDocumentTypes() {
        return Stream.of(
                MarkType.COLLECTIVE_RESPONSIBILITY_MARK,
                LicenceType.INDIVIDUAL_MELTERS_LICENCE);
    }
}
