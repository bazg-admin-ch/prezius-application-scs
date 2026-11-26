package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.CompleteCustomerActionsUseCase.Input;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationStatusHistory;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class CompleteCustomerActionsHandlerIT extends ITBase {

    private final CompleteCustomerActionsHandler handlerUnderTest;

    @MockitoBean
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Test
    void whenInputIsInvalid_thenConstraintViolationExceptionThrown() {
        final Input input1 = new Input(null, "bp1");
        assertThatThrownBy(() -> handlerUnderTest.completeCustomerActions(input1))
                .isInstanceOf(ConstraintViolationException.class);

        final Input input2 = new Input(UUID.randomUUID(), "");
        assertThatThrownBy(() -> handlerUnderTest.completeCustomerActions(input2))
                .isInstanceOf(ConstraintViolationException.class);

        assertThatThrownBy(() -> handlerUnderTest.completeCustomerActions(null))
                .isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void whenApplicationNotFound_thenApplicationNotFoundExceptionThrown() {
        final Input input = new Input(UUID.randomUUID(), "bp1");
        assertThatThrownBy(() -> handlerUnderTest.completeCustomerActions(input))
                .isInstanceOf(ApplicationNotFoundException.class);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
    }

    @Test
    void whenApplicationNotOwnedByBusinessPartner_thenExceptionAndNoChange() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)));
        final Input input = new Input(application.getId(), "bp2");

        assertThatThrownBy(() -> handlerUnderTest.completeCustomerActions(input))
                .isInstanceOf(ApplicationNotOwnedByBusinessPartnerException.class);
        final var unchangedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(unchangedApp.getStatus()).isEqualTo(ApplicationStatus.AWAITING_CUSTOMER_ACTION);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
    }

    @Test
    void whenApplicationIsPaidAndStatusAwaitingCustomerAction_thenTransitionsToReadyForApproval() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.AWAITING_CUSTOMER_ACTION).paidAt(Instant.now())));
        final Input input = new Input(application.getId(), application.getBusinessPartner().getId());

        handlerUnderTest.completeCustomerActions(input);

        final var updatedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updatedApp.getStatus()).isEqualTo(ApplicationStatus.READY_FOR_APPROVAL);
        final List<ApplicationStatusHistory> history = applicationStatusHistoryJpaRepository.findAll();
        assertThat(history).satisfiesExactly(
                applicationStatusHistory1 -> assertThat(applicationStatusHistory1.getStatus()).isEqualTo(ApplicationStatus.AWAITING_PAYMENT),
                applicationStatusHistory2 -> assertThat(applicationStatusHistory2.getStatus()).isEqualTo(ApplicationStatus.READY_FOR_APPROVAL)
        );
        verify(publishTransactionalEventsPort).publishApplicationReadyForApprovalEvent(any(Application.class));
    }

    @Test
    void whenApplicationIsNotPaid_thenOnlyTransitionsToAwaitingPayment() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)));
        final Input input = new Input(application.getId(), application.getBusinessPartner().getId());

        handlerUnderTest.completeCustomerActions(input);

        final var updatedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updatedApp.getStatus()).isEqualTo(ApplicationStatus.AWAITING_PAYMENT);
        final List<ApplicationStatusHistory> history = applicationStatusHistoryJpaRepository.findAll();
        assertThat(history).satisfiesExactly(applicationStatusHistory -> {
            assertThat(applicationStatusHistory.getApplication().getId()).isEqualTo(application.getId());
            assertThat(applicationStatusHistory.getStatus()).isEqualTo(ApplicationStatus.AWAITING_PAYMENT);
            assertThat(applicationStatusHistory.getComment()).isNull();
            assertThat(applicationStatusHistory.getChangedAt()).isNotNull();
        });
        verify(publishTransactionalEventsPort, never()).publishApplicationReadyForApprovalEvent(any(Application.class));
    }

    @ParameterizedTest
    @EnumSource(value = ApplicationStatus.class, names = {"AWAITING_CUSTOMER_ACTION"}, mode = EnumSource.Mode.EXCLUDE)
    void whenStatusIsNotAwaitingCustomerAction_thenBusinessLogicExceptionThrown(final ApplicationStatus status) {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(status)));
        final Input input = new Input(application.getId(), application.getBusinessPartner().getId());

        assertThatThrownBy(() -> handlerUnderTest.completeCustomerActions(input))
                .isInstanceOf(PreziusBusinessLogicException.class);
        final var unchangedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(unchangedApp.getStatus()).isEqualTo(status);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
    }
}
