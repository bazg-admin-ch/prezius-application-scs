package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.SubmitForApprovalUseCase.Input;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.application.domain.exception.StatusTransitionNotAllowedException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationStatusHistory;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class SubmitForApprovalHandlerIT extends ITBase {

    private final SubmitForApprovalHandler handlerUnderTest;

    @MockitoBean
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Test
    void whenInputIsInvalid_thenConstraintViolationExceptionThrown() {
        final Input input1 = new Input(null, "bp1");
        assertThatThrownBy(() -> handlerUnderTest.submitForApproval(input1))
                .isInstanceOf(ConstraintViolationException.class)
                .satisfies(ex -> assertThat(((ConstraintViolationException) ex).getConstraintViolations())
                        .extracting(v -> v.getPropertyPath().toString())
                        .containsExactly("submitForApproval.input.applicationId"));

        final Input input2 = new Input(UUID.randomUUID(), "");
        assertThatThrownBy(() -> handlerUnderTest.submitForApproval(input2))
                .isInstanceOf(ConstraintViolationException.class)
                .satisfies(ex -> assertThat(((ConstraintViolationException) ex).getConstraintViolations())
                        .extracting(v -> v.getPropertyPath().toString())
                        .containsExactly("submitForApproval.input.allowedBusinessPartnerId"));

        assertThatThrownBy(() -> handlerUnderTest.submitForApproval(null))
                .isInstanceOf(ConstraintViolationException.class)
                .satisfies(ex -> assertThat(((ConstraintViolationException) ex).getConstraintViolations())
                        .extracting(v -> v.getPropertyPath().toString())
                        .containsExactly("submitForApproval.input"));
    }

    @Test
    void whenApplicationNotFound_thenApplicationNotFoundExceptionThrown() {
        final Input input = new Input(UUID.randomUUID(), "bp1");

        assertThatThrownBy(() -> handlerUnderTest.submitForApproval(input))
                .isInstanceOf(ApplicationNotFoundException.class);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
    }

    @Test
    void whenApplicationNotOwnedByBusinessPartner_thenExceptionAndNoChange() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.applicationType(ApplicationType.DELETION).status(ApplicationStatus.DRAFT)));
        final Input input = new Input(application.getId(), "bp2");

        assertThatThrownBy(() -> handlerUnderTest.submitForApproval(input))
                .isInstanceOf(ApplicationNotOwnedByBusinessPartnerException.class);
        final var unchangedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(unchangedApp.getStatus()).isEqualTo(ApplicationStatus.DRAFT);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
    }

    @Test
    void whenApplicationTypeIsDeletion_thenTransitionsToReadyForApprovalAndPublishesEvent() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.applicationType(ApplicationType.DELETION).status(ApplicationStatus.DRAFT)));
        final Input input = new Input(application.getId(), application.getBusinessPartner().getId());

        handlerUnderTest.submitForApproval(input);

        final var updatedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updatedApp.getStatus()).isEqualTo(ApplicationStatus.READY_FOR_APPROVAL);
        final List<ApplicationStatusHistory> history = applicationStatusHistoryJpaRepository.findAll();
        assertThat(history).satisfiesExactly(
                applicationStatusHistory -> assertThat(applicationStatusHistory.getStatus()).isEqualTo(ApplicationStatus.READY_FOR_APPROVAL)
        );
        verify(publishTransactionalEventsPort).publishApplicationReadyForApprovalEvent(argThat(app -> app.getId().equals(application.getId())));
    }

    @Test
    void whenApplicationTypeIsNewRegistrationAndStatusIsFinalReworkRequested_thenTransitionsToReadyForApprovalAndPublishesEvent() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.NEW_REGISTRATION)
                .status(ApplicationStatus.FINAL_REWORK_REQUESTED)));
        final Input input = new Input(application.getId(), application.getBusinessPartner().getId());

        handlerUnderTest.submitForApproval(input);

        final var updatedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updatedApp.getStatus()).isEqualTo(ApplicationStatus.READY_FOR_APPROVAL);
        final List<ApplicationStatusHistory> history = applicationStatusHistoryJpaRepository.findAll();
        assertThat(history).satisfiesExactly(
                applicationStatusHistory -> assertThat(applicationStatusHistory.getStatus()).isEqualTo(ApplicationStatus.READY_FOR_APPROVAL)
        );
        verify(publishTransactionalEventsPort).publishApplicationReadyForApprovalEvent(argThat(app -> app.getId().equals(application.getId())));
    }

    @Test
    void whenApplicationTypeIsNewRegistrationAndStatusIsDraft_thenStatusTransitionNotAllowedExceptionThrown() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.DRAFT)));
        final Input input = new Input(application.getId(), application.getBusinessPartner().getId());

        assertThatThrownBy(() -> handlerUnderTest.submitForApproval(input))
                .isInstanceOf(StatusTransitionNotAllowedException.class);
        final var unchangedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(unchangedApp.getStatus()).isEqualTo(ApplicationStatus.DRAFT);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(value = ApplicationStatus.class, names = {"DRAFT"}, mode = EnumSource.Mode.EXCLUDE)
    void whenDeletionApplicationStatusIsNotDraft_thenBusinessLogicExceptionThrown(final ApplicationStatus status) {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.DELETION)
                .status(status)));
        final Input input = new Input(application.getId(), application.getBusinessPartner().getId());

        assertThatThrownBy(() -> handlerUnderTest.submitForApproval(input))
                .isInstanceOf(PreziusBusinessLogicException.class);
        final var unchangedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(unchangedApp.getStatus()).isEqualTo(status);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
    }
}
