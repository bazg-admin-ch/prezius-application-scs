package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.AcceptApplicationUseCase.Input;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.application.ports.out.message.SendNotificationPort;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationTypeNotSupportedException;
import ch.admin.bazg.prezius.application.domain.exception.EmployeeNotAuthorizedForApplicationCategoryException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class AcceptApplicationHandlerIT extends ITBase {

    private final AcceptApplicationHandler handlerUnderTest;

    @MockitoBean
    private PublishTransactionalEventsPort publishTransactionalEventsPort;

    @MockitoBean
    private SendNotificationPort sendNotificationPort;

    @Test
    void whenInputIsInvalid_thenConstraintViolationExceptionThrown() {
        final Input input1 = new Input(null, List.of(RegistrationType.LICENCE));
        assertThatThrownBy(() -> handlerUnderTest.accept(input1))
                .isInstanceOf(ConstraintViolationException.class);
        final Input input2 = new Input(UUID.randomUUID(), null);
        assertThatThrownBy(() -> handlerUnderTest.accept(input2))
                .isInstanceOf(ConstraintViolationException.class);
        assertThatThrownBy(() -> handlerUnderTest.accept(null))
                .isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void whenApplicationNotFound_thenApplicationNotFoundExceptionThrown() {
        final Input input = new Input(UUID.randomUUID(), List.of(RegistrationType.LICENCE));
        assertThatThrownBy(() -> handlerUnderTest.accept(input))
                .isInstanceOf(ApplicationNotFoundException.class);
    }

    @Test
    void whenApplicationTypeNotAllowed_thenEmployeeNotAuthorizedForApplicationCategoryExceptionThrown() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.SUBMITTED)));

        // allowedTypes does not match application's registrationDetailType.getType()
        final Input input = new Input(application.getId(), List.of(RegistrationType.AGREEMENT));
        assertThatThrownBy(() -> handlerUnderTest.accept(input))
                .isInstanceOf(EmployeeNotAuthorizedForApplicationCategoryException.class);
    }

    @Test
    void whenAcceptFullFlowApplication_thenStatusSetToAwaitingCustomerActionAndHistoryCreated() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.SUBMITTED).applicationType(ApplicationType.NEW_REGISTRATION)));
        final Input input = new Input(application.getId(), List.of(application.getRegistrationDetailType().getType()));

        handlerUnderTest.accept(input);

        final var updatedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updatedApp.getStatus()).isEqualTo(ApplicationStatus.AWAITING_CUSTOMER_ACTION);
        final var history = applicationStatusHistoryJpaRepository.findAll();
        assertThat(history).satisfiesExactly(statusHistory -> {
            Assertions.assertThat(statusHistory.getApplication().getId()).isEqualTo(application.getId());
            Assertions.assertThat(statusHistory.getStatus()).isEqualTo(ApplicationStatus.AWAITING_CUSTOMER_ACTION);
            Assertions.assertThat(statusHistory.getComment()).isNull();
            Assertions.assertThat(statusHistory.getChangedAt()).isNotNull();
        });
        verify(publishTransactionalEventsPort).publishApplicationAcceptedEvent(any(Application.class));
        verify(sendNotificationPort).sendApplicationAcceptedNotification(any(Application.class));
    }

    @Test
    void whenAcceptShortFlowApplication_thenStatusSetToAwaitingPaymentAndHistoryCreated() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.SUBMITTED).applicationType(ApplicationType.RENEWAL)));
        final Input input = new Input(application.getId(), List.of(application.getRegistrationDetailType().getType()));

        handlerUnderTest.accept(input);

        final var updatedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updatedApp.getStatus()).isEqualTo(ApplicationStatus.AWAITING_PAYMENT);
        final var history = applicationStatusHistoryJpaRepository.findAll();
        assertThat(history).satisfiesExactly(statusHistory -> {
            Assertions.assertThat(statusHistory.getApplication().getId()).isEqualTo(application.getId());
            Assertions.assertThat(statusHistory.getStatus()).isEqualTo(ApplicationStatus.AWAITING_PAYMENT);
            Assertions.assertThat(statusHistory.getComment()).isNull();
            Assertions.assertThat(statusHistory.getChangedAt()).isNotNull();
        });
        verify(publishTransactionalEventsPort).publishApplicationAcceptedEvent(any(Application.class));
        verify(sendNotificationPort).sendApplicationAcceptedNotification(any(Application.class));
    }

    @Test
    void whenAcceptDeletionFlowApplication_thenBusinessLogicExceptionThrownAndNoTransitionPerformed() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.SUBMITTED).applicationType(ApplicationType.DELETION)));
        final Input input = new Input(application.getId(), List.of(application.getRegistrationDetailType().getType()));

        assertThatThrownBy(() -> handlerUnderTest.accept(input))
                .isInstanceOf(ApplicationTypeNotSupportedException.class);

        final var unchangedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(unchangedApp.getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
    }

    @Test
    void givenShortFlowApplicationWithPendingAudit_whenAccepted_thenTransitionSucceedsAndEventsArePublished() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.SUBMITTED)
                .applicationType(ApplicationType.NEW_REGISTRATION)
                .registrationDetailType(LicenceType.PURCHASE_REGISTRATION)
                .auditStatus(AuditStatus.PENDING)));
        final Input input = new Input(application.getId(), List.of(application.getRegistrationDetailType().getType()));

        handlerUnderTest.accept(input);

        final var updatedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updatedApp.getStatus()).isEqualTo(ApplicationStatus.AWAITING_PAYMENT);
        assertThat(updatedApp.getAuditStatus()).isEqualTo(AuditStatus.PENDING);
        assertThat(applicationStatusHistoryJpaRepository.findAll())
                .singleElement()
                .satisfies(statusHistory -> {
                    assertThat(statusHistory.getApplication().getId()).isEqualTo(application.getId());
                    assertThat(statusHistory.getStatus()).isEqualTo(ApplicationStatus.AWAITING_PAYMENT);
                    assertThat(statusHistory.getComment()).isNull();
                    assertThat(statusHistory.getChangedAt()).isNotNull();
                });
        verify(publishTransactionalEventsPort).publishApplicationAcceptedEvent(any(Application.class));
        verify(sendNotificationPort).sendApplicationAcceptedNotification(any(Application.class));
    }

    @Test
    void whenNewRegistrationApplicationWithAuditStatusPendingAndStatusSubmitted_thenAuditStatusRemainsPending() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.SUBMITTED)
                .applicationType(ApplicationType.NEW_REGISTRATION)
                .auditStatus(AuditStatus.PENDING)));
        final Input input = new Input(application.getId(), List.of(application.getRegistrationDetailType().getType()));

        handlerUnderTest.accept(input);

        final var updatedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updatedApp.getAuditStatus()).isEqualTo(AuditStatus.PENDING);
    }

    @ParameterizedTest
    @EnumSource(value = ApplicationStatus.class, names = {"DRAFT", "SUBMITTED"}, mode = EnumSource.Mode.EXCLUDE)
    void whenStatusIsNotSubmitted_thenBusinessLogicExceptionThrown(final ApplicationStatus status) {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(status)));
        final Input input = new Input(application.getId(), List.of(application.getRegistrationDetailType().getType()));

        assertThatThrownBy(() -> handlerUnderTest.accept(input))
                .isInstanceOf(ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException.class);
        final var unchangedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(unchangedApp.getStatus()).isEqualTo(status);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
    }
}
