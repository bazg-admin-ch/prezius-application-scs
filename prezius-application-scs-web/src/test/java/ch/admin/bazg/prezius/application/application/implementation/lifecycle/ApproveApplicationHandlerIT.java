package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.ApproveApplicationUseCase.Input;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.exception.EmployeeNotAuthorizedForApplicationCategoryException;
import ch.admin.bazg.prezius.application.domain.exception.StatusTransitionNotAllowedException;
import ch.admin.bazg.prezius.application.domain.exception.StatusChangeTransitionGuardNotFulFilledException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class ApproveApplicationHandlerIT extends ITBase {

    private final ApproveApplicationHandler handlerUnderTest;

    @MockitoBean
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Test
    void whenInputIsInvalid_thenConstraintViolationExceptionThrown() {
        // Null applicationId
        final Input input1 = new Input(null, List.of(RegistrationType.LICENCE));
        assertThatThrownBy(() -> handlerUnderTest.approve(input1))
                .isInstanceOf(ConstraintViolationException.class);
        // Null allowedTypes
        final Input input2 = new Input(UUID.randomUUID(), null);
        assertThatThrownBy(() -> handlerUnderTest.approve(input2))
                .isInstanceOf(ConstraintViolationException.class);
        // null input
        assertThatThrownBy(() -> handlerUnderTest.approve(null))
                .isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void whenApplicationNotFound_thenApplicationNotFoundExceptionThrown() {
        final Input input = new Input(UUID.randomUUID(), List.of(RegistrationType.LICENCE));
        assertThatThrownBy(() -> handlerUnderTest.approve(input))
                .isInstanceOf(ApplicationNotFoundException.class);
    }

    @Test
    void whenApplicationTypeNotAllowed_thenEmployeeNotAuthorizedForApplicationCategoryExceptionThrown() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.READY_FOR_APPROVAL)));

        // allowedTypes does not match application's registrationDetailType.getType()
        final Input input = new Input(application.getId(), List.of(RegistrationType.AGREEMENT));
        assertThatThrownBy(() -> handlerUnderTest.approve(input))
                .isInstanceOf(EmployeeNotAuthorizedForApplicationCategoryException.class);
    }

    @Test
    void whenNewRegistrationApplicationWithStatusReadyForApproval_thenStatusSetAndEventWithNewRegistrationTypeSent() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.READY_FOR_APPROVAL)
                .applicationType(ApplicationType.NEW_REGISTRATION)));
        final Input input = new Input(application.getId(), List.of(application.getRegistrationDetailType().getType()));

        handlerUnderTest.approve(input);

        final var updatedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updatedApp.getStatus()).isEqualTo(ApplicationStatus.APPROVED);
        final var applicationCaptor = ArgumentCaptor.forClass(Application.class);
        verify(publishTransactionalEventsPort).publishApplicationApprovedEvent(applicationCaptor.capture());
        final var capturedApplication = applicationCaptor.getValue();
        assertThat(capturedApplication.getId()).isEqualTo(application.getId());
        assertThat(capturedApplication.getStatus()).isEqualTo(ApplicationStatus.APPROVED);
        assertThat(capturedApplication.getApplicationType()).isEqualTo(ApplicationType.NEW_REGISTRATION);
        assertThat(capturedApplication.getBusinessPartner().getId()).isEqualTo(application.getBusinessPartner().getId());
        final var history = applicationStatusHistoryJpaRepository.findAll();
        assertThat(history).satisfiesExactly(statusHistory -> {
            Assertions.assertThat(statusHistory.getApplication().getId()).isEqualTo(application.getId());
            Assertions.assertThat(statusHistory.getStatus()).isEqualTo(ApplicationStatus.APPROVED);
            Assertions.assertThat(statusHistory.getComment()).isNull();
            Assertions.assertThat(statusHistory.getChangedAt()).isNotNull();
        });
    }

    @Test
    void whenDeletionApplicationWithStatusReadyForApproval_thenStatusSetAndEventWithDeletionTypeSent() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.READY_FOR_APPROVAL)
                .applicationType(ApplicationType.DELETION)));
        final Input input = new Input(application.getId(), List.of(application.getRegistrationDetailType().getType()));

        handlerUnderTest.approve(input);

        final var updatedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updatedApp.getStatus()).isEqualTo(ApplicationStatus.APPROVED);
        final var applicationCaptor = ArgumentCaptor.forClass(Application.class);
        verify(publishTransactionalEventsPort).publishApplicationApprovedEvent(applicationCaptor.capture());
        final var capturedApplication = applicationCaptor.getValue();
        assertThat(capturedApplication.getId()).isEqualTo(application.getId());
        assertThat(capturedApplication.getStatus()).isEqualTo(ApplicationStatus.APPROVED);
        assertThat(capturedApplication.getApplicationType()).isEqualTo(ApplicationType.DELETION);
    }

    @Test
    void whenRenewalApplicationWithStatusReadyForApproval_thenThrowException() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.READY_FOR_APPROVAL)
                .applicationType(ApplicationType.RENEWAL)));
        final Input input = new Input(application.getId(), List.of(application.getRegistrationDetailType().getType()));

        assertThrows(StatusTransitionNotAllowedException.class, () -> handlerUnderTest.approve(input));
    }

    @Test
    void givenApplicationWithPendingAudit_whenApproved_thenTransitionIsRejected() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.READY_FOR_APPROVAL)
                .applicationType(ApplicationType.NEW_REGISTRATION)
                .auditStatus(AuditStatus.PENDING)));
        final Input input = new Input(application.getId(), List.of(application.getRegistrationDetailType().getType()));

        assertThatThrownBy(() -> handlerUnderTest.approve(input))
                .isInstanceOf(StatusChangeTransitionGuardNotFulFilledException.class);

        final var updatedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updatedApp.getStatus()).isEqualTo(ApplicationStatus.READY_FOR_APPROVAL);
        assertThat(updatedApp.getAuditStatus()).isEqualTo(AuditStatus.PENDING);
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void whenResponsibilityMarkNewRegistrationWithAuditStatusNotNeededAndStatusReadyForApproval_thenApplicationTransitionsToApproved() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.READY_FOR_APPROVAL)
                .applicationType(ApplicationType.NEW_REGISTRATION)
                .auditStatus(AuditStatus.NOT_NEEDED)
                .registrationDetailType(MarkType.RESPONSIBILITY_MARK)));
        final Input input = new Input(application.getId(), List.of(application.getRegistrationDetailType().getType()));

        handlerUnderTest.approve(input);

        final var updatedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updatedApp.getStatus()).isEqualTo(ApplicationStatus.APPROVED);
        assertThat(updatedApp.getAuditStatus()).isEqualTo(AuditStatus.NOT_NEEDED);
    }

    @ParameterizedTest
    @EnumSource(value = ApplicationStatus.class, names = {"DRAFT", "READY_FOR_APPROVAL"}, mode = EnumSource.Mode.EXCLUDE)
    void whenStatusIsNotDraftOrReadyForApproval_thenBusinessLogicExceptionThrown(ApplicationStatus status) {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(status)));
        final Input input = new Input(application.getId(), List.of(application.getRegistrationDetailType().getType()));

        assertThatThrownBy(() -> handlerUnderTest.approve(input))
                .isInstanceOf(ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException.class);
        // Status and history remain unchanged
        final var unchangedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(unchangedApp.getStatus()).isEqualTo(status);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
    }
}
