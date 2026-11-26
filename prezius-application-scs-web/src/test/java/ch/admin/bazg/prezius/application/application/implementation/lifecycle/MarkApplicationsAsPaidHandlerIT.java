package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.MarkApplicationsAsPaidUseCase.Input;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.MarkApplicationsAsPaidUseCase.PaidApplication;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.domain.valueobject.AuditStatus;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class MarkApplicationsAsPaidHandlerIT extends ITBase {

    private final MarkApplicationsAsPaidHandler handlerUnderTest;

    @MockitoBean
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Test
    void whenTwoApplicationsAwaitingPaymentMarkedAsPaid_thenBothMarkedPaidAndStatusesUpdatedCorrectly() {
        final var application1 = storageHelper.store(ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.NEW_REGISTRATION)
                .status(ApplicationStatus.AWAITING_PAYMENT)));
        final var application2 = storageHelper.store(ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.RENEWAL)
                .status(ApplicationStatus.AWAITING_PAYMENT)));

        final var paidAt1 = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        final var paidAt2 = Instant.now().truncatedTo(ChronoUnit.MILLIS);

        final var input = new Input(List.of(
                new PaidApplication(application1.getId(), paidAt1),
                new PaidApplication(application2.getId(), paidAt2)
        ));

        handlerUnderTest.process(input);

        final var foundApplication1 = applicationRepository.findById(application1.getId()).orElseThrow();
        assertThat(foundApplication1.getPaidAt()).isEqualTo(paidAt1);
        assertThat(foundApplication1.getStatus()).isEqualTo(ApplicationStatus.READY_FOR_APPROVAL);
        assertThat(foundApplication1.isPaid()).isTrue();

        final var foundApplication2 = applicationRepository.findById(application2.getId()).orElseThrow();
        assertThat(foundApplication2.getPaidAt()).isEqualTo(paidAt2);
        assertThat(foundApplication2.getStatus()).isEqualTo(ApplicationStatus.APPROVED);
        assertThat(foundApplication2.isPaid()).isTrue();
    }

    @Test
    void whenApplicationAlreadyPaidAndAwaitingPayment_thenPaidAtOverwritten() {
        final var firstPaidAt = Instant.now().minus(5, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MILLIS);
        final var savedApplication = storageHelper.store(ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.AWAITING_PAYMENT)
                .paidAt(firstPaidAt)));

        final var newPaidAt = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        final var input = new Input(List.of(
                new PaidApplication(savedApplication.getId(), newPaidAt)
        ));

        handlerUnderTest.process(input);

        final var updatedApp = applicationRepository.findById(savedApplication.getId()).orElseThrow();
        assertThat(updatedApp.getPaidAt()).isEqualTo(newPaidAt);
        assertThat(updatedApp.getStatus()).isEqualTo(ApplicationStatus.READY_FOR_APPROVAL);
    }

    @Test
    void whenApplicationDoesNotExist_thenNoExceptionThrown() {
        final var nonExistentApplicationId = UUID.randomUUID();
        final var paidAt = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        final var input = new Input(List.of(
                new PaidApplication(nonExistentApplicationId, paidAt)
        ));

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(ApplicationNotFoundException.class);
    }

    @Test
    void whenInputPaidApplicationsIsNull_thenConstraintViolationExceptionThrown() {
        final var input = new Input(null);

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void whenInputApplicationIdIsNull_thenConstraintViolationExceptionThrown() {
        final var paidAt = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        final var input = new Input(List.of(
                new PaidApplication(null, paidAt)
        ));

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void whenInputPaidAtIsNull_thenConstraintViolationExceptionThrown() {
        final var input = new Input(List.of(
                new PaidApplication(UUID.randomUUID(), null)
        ));

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void whenFullFlowApplicationCannotTransitionAfterPayment_thenNoExceptionThrownAndPaymentRecorded() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.NEW_REGISTRATION)
                .status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)));

        final var paidAt = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        final var input = new Input(List.of(
                new PaidApplication(application.getId(), paidAt)
        ));

        handlerUnderTest.process(input);

        final var unchangedApplication = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(unchangedApplication.getPaidAt()).isEqualTo(paidAt);
        assertThat(unchangedApplication.getStatus()).isEqualTo(ApplicationStatus.AWAITING_CUSTOMER_ACTION);
        verify(publishTransactionalEventsPort, never()).publishApplicationReadyForApprovalEvent(any(Application.class));
        verify(publishTransactionalEventsPort, never()).publishApplicationApprovedEvent(any(Application.class));
    }

    @Test
    void whenShortFlowApplicationCannotTransitionAfterPayment_thenNoExceptionThrownAndPaymentRecorded() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.RENEWAL)
                .status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)));

        final var paidAt = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        final var input = new Input(List.of(
                new PaidApplication(application.getId(), paidAt)
        ));

        handlerUnderTest.process(input);

        final var unchangedApplication = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(unchangedApplication.getPaidAt()).isEqualTo(paidAt);
        assertThat(unchangedApplication.getStatus()).isEqualTo(ApplicationStatus.AWAITING_CUSTOMER_ACTION);
        verify(publishTransactionalEventsPort, never()).publishApplicationReadyForApprovalEvent(any(Application.class));
        verify(publishTransactionalEventsPort, never()).publishApplicationApprovedEvent(any(Application.class));
    }

    @Test
    void whenShortFlowApplicationHasPendingAuditAndIsPaid_thenPaymentRecordedAndApplicationRemainsAwaitingPayment() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.RENEWAL)
                .status(ApplicationStatus.AWAITING_PAYMENT)
                .auditStatus(AuditStatus.PENDING)));

        final var paidAt = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        final var input = new Input(List.of(new PaidApplication(application.getId(), paidAt)));

        handlerUnderTest.process(input);

        final var updatedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updatedApp.getStatus()).isEqualTo(ApplicationStatus.AWAITING_PAYMENT);
        assertThat(updatedApp.getPaidAt()).isEqualTo(paidAt);
        assertThat(updatedApp.isPaid()).isTrue();
        verify(publishTransactionalEventsPort, never()).publishApplicationApprovedEvent(any(Application.class));
        verify(publishTransactionalEventsPort, never()).publishApplicationReadyForApprovalEvent(any(Application.class));
    }

    @Test
    void givenShortApplicationWithCompletedAudit_whenPaymentReceived_thenApplicationIsApproved() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.RENEWAL)
                .status(ApplicationStatus.AWAITING_PAYMENT)
                .auditStatus(AuditStatus.COMPLETED)));
        final Instant paidAt = Instant.parse("2026-01-01T12:00:00Z");

        handlerUnderTest.process(new Input(List.of(new PaidApplication(application.getId(), paidAt))));

        final var updated = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(ApplicationStatus.APPROVED);
        assertThat(updated.getAuditStatus()).isEqualTo(AuditStatus.COMPLETED);
        assertThat(updated.getPaidAt()).isEqualTo(paidAt);
        verify(publishTransactionalEventsPort).publishApplicationApprovedEvent(any(Application.class));
        verify(publishTransactionalEventsPort, never()).publishApplicationReadyForApprovalEvent(any(Application.class));
    }

    @Test
    void whenShortFlowApplicationIsAwaitingPayment_thenTransitionsToApprovedAndPublishesApprovedEvent() {
        final var application = storageHelper.store(
                ApplicationGenerator.generate(a -> a
                        .applicationType(ApplicationType.RENEWAL)
                        .status(ApplicationStatus.AWAITING_PAYMENT)));

        final var paidAt = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        final var input = new Input(List.of(new PaidApplication(application.getId(), paidAt)));

        handlerUnderTest.process(input);

        final var updatedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updatedApp.getStatus()).isEqualTo(ApplicationStatus.APPROVED);
        assertThat(updatedApp.getPaidAt()).isEqualTo(paidAt);
        assertThat(updatedApp.isPaid()).isTrue();

        final ArgumentCaptor<Application> publishedApplicationCaptor = ArgumentCaptor.forClass(Application.class);
        verify(publishTransactionalEventsPort).publishApplicationApprovedEvent(publishedApplicationCaptor.capture());
        final var publishedApplication = publishedApplicationCaptor.getValue();
        assertThat(publishedApplication.getId()).isEqualTo(application.getId());
        assertThat(publishedApplication.getApplicationType()).isEqualTo(ApplicationType.RENEWAL);
        assertThat(publishedApplication.getStatus()).isEqualTo(ApplicationStatus.APPROVED);
        assertThat(publishedApplication.getPaidAt()).isEqualTo(paidAt);
        verify(publishTransactionalEventsPort, never()).publishApplicationReadyForApprovalEvent(any(Application.class));
    }
}
