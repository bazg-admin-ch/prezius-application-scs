package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.ApproveApplicationUseCase;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.MarkApplicationsAsPaidUseCase;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.MarkAuditAsCompletedUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.exception.StatusChangeTransitionGuardNotFulFilledException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class MarkAuditAsCompletedHandlerIT extends ITBase {

    private static final Instant PAID_AT = Instant.parse("2026-01-01T12:00:00Z");
    private static final Instant COMPLETED_AT = Instant.parse("2026-01-02T08:30:00Z");

    private final MarkAuditAsCompletedHandler handlerUnderTest;
    private final MarkApplicationsAsPaidUseCase paymentUseCase;
    private final ApproveApplicationUseCase approvalUseCase;

    @MockitoBean
    private PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Test
    void givenPendingAudit_whenCompletedTwice_thenOnlyCorrespondingApplicationAuditIsUpdated() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.READY_FOR_APPROVAL).auditStatus(AuditStatus.PENDING)));
        final var other = storageHelper.store(ApplicationGenerator.generate(a -> a.auditStatus(AuditStatus.PENDING)));

        handlerUnderTest.process(new MarkAuditAsCompletedUseCase.Input(application.getId(), COMPLETED_AT));
        handlerUnderTest.process(new MarkAuditAsCompletedUseCase.Input(application.getId(), COMPLETED_AT));

        final var updated = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updated.getAuditStatus()).isEqualTo(AuditStatus.COMPLETED);
        assertThat(updated.getAuditCompletedAt()).isEqualTo(COMPLETED_AT);
        assertThat(updated.getStatus()).isEqualTo(ApplicationStatus.READY_FOR_APPROVAL);
        assertThat(updated.getPaidAt()).isNull();
        assertThat(applicationRepository.findById(other.getId()).orElseThrow().getAuditStatus()).isEqualTo(AuditStatus.PENDING);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @ParameterizedTest
    @EnumSource(value = ApplicationType.class, names = {"NEW_REGISTRATION", "RENEWAL"})
    void givenPaidShortApplication_whenAuditCompletedTwice_thenApplicationIsApprovedOnce(final ApplicationType applicationType) {
        final var application = storeShortApplication(applicationType, PAID_AT, AuditStatus.PENDING);

        handlerUnderTest.process(new MarkAuditAsCompletedUseCase.Input(application.getId(), COMPLETED_AT));
        handlerUnderTest.process(new MarkAuditAsCompletedUseCase.Input(application.getId(), COMPLETED_AT));

        assertApprovedOnce(application.getId());
    }

    @ParameterizedTest
    @EnumSource(value = ApplicationType.class, names = {"NEW_REGISTRATION", "RENEWAL"})
    void givenUnpaidShortApplication_whenAuditCompleted_thenApplicationRemainsAwaitingPayment(final ApplicationType applicationType) {
        final var application = storeShortApplication(applicationType, null, AuditStatus.PENDING);

        handlerUnderTest.process(new MarkAuditAsCompletedUseCase.Input(application.getId(), COMPLETED_AT));

        final var updated = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updated.getAuditStatus()).isEqualTo(AuditStatus.COMPLETED);
        assertThat(updated.getStatus()).isEqualTo(ApplicationStatus.AWAITING_PAYMENT);
        assertThat(updated.isPaid()).isFalse();
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @ParameterizedTest
    @EnumSource(value = ApplicationStatus.class, names = "AWAITING_PAYMENT", mode = EnumSource.Mode.EXCLUDE)
    void givenShortApplicationInOtherStatus_whenAuditCompleted_thenStatusIsUnchanged(final ApplicationStatus status) {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.RENEWAL)
                .status(status).paidAt(PAID_AT).auditStatus(AuditStatus.PENDING)));

        handlerUnderTest.process(new MarkAuditAsCompletedUseCase.Input(application.getId(), COMPLETED_AT));

        final var updated = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(status);
        assertThat(updated.getAuditStatus()).isEqualTo(AuditStatus.COMPLETED);
        assertThat(updated.getPaidAt()).isEqualTo(PAID_AT);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @ParameterizedTest
    @EnumSource(value = ApplicationStatus.class, names = {"AWAITING_PAYMENT", "READY_FOR_APPROVAL"})
    void givenPaidFullApplication_whenAuditCompleted_thenNoAutomaticTransitionOccurs(final ApplicationStatus status) {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .status(status).paidAt(PAID_AT).auditStatus(AuditStatus.PENDING)));

        handlerUnderTest.process(new MarkAuditAsCompletedUseCase.Input(application.getId(), COMPLETED_AT));

        final var updated = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(status);
        assertThat(updated.getAuditStatus()).isEqualTo(AuditStatus.COMPLETED);
        assertThat(updated.getPaidAt()).isEqualTo(PAID_AT);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenDeletionApplication_whenAuditCompleted_thenNoAutomaticApprovalOccurs() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.DELETION)
                .status(ApplicationStatus.READY_FOR_APPROVAL).paidAt(PAID_AT).auditStatus(AuditStatus.PENDING)));

        handlerUnderTest.process(new MarkAuditAsCompletedUseCase.Input(application.getId(), COMPLETED_AT));

        final var updated = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(ApplicationStatus.READY_FOR_APPROVAL);
        assertThat(updated.getAuditStatus()).isEqualTo(AuditStatus.COMPLETED);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenFullApplicationWithPendingAudit_whenAuditCompletes_thenManualApprovalIsUnblocked() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .registrationDetailType(LicenceType.MELTERS_LICENCE)
                .status(ApplicationStatus.READY_FOR_APPROVAL).paidAt(PAID_AT).auditStatus(AuditStatus.PENDING)));
        final var approval = new ApproveApplicationUseCase.Input(application.getId(), List.of(application.getRegistrationDetailType().getType()));

        assertThatThrownBy(() -> approvalUseCase.approve(approval)).isInstanceOf(StatusChangeTransitionGuardNotFulFilledException.class);

        handlerUnderTest.process(new MarkAuditAsCompletedUseCase.Input(application.getId(), COMPLETED_AT));
        assertThat(applicationRepository.findById(application.getId()).orElseThrow().getStatus()).isEqualTo(ApplicationStatus.READY_FOR_APPROVAL);
        verifyNoInteractions(publishTransactionalEventsPort);

        approvalUseCase.approve(approval);

        assertApprovedOnce(application.getId());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void givenUnpaidShortApplication_whenPaymentAndAuditCompleteInEitherOrder_thenApplicationIsApprovedOnce(final boolean paymentFirst) {
        final var application = storeShortApplication(ApplicationType.RENEWAL, null, AuditStatus.PENDING);
        final var payment = new MarkApplicationsAsPaidUseCase.Input(List.of(
                new MarkApplicationsAsPaidUseCase.PaidApplication(application.getId(), PAID_AT)));
        final var completion = new MarkAuditAsCompletedUseCase.Input(application.getId(), COMPLETED_AT);

        if (paymentFirst) {
            paymentUseCase.process(payment);
        } else {
            handlerUnderTest.process(completion);
        }

        final var intermediate = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(intermediate.getStatus()).isEqualTo(ApplicationStatus.AWAITING_PAYMENT);
        assertThat(intermediate.isPaid()).isEqualTo(paymentFirst);
        assertThat(intermediate.getAuditStatus()).isEqualTo(paymentFirst ? AuditStatus.PENDING : AuditStatus.COMPLETED);
        verifyNoInteractions(publishTransactionalEventsPort);

        if (paymentFirst) {
            handlerUnderTest.process(completion);
        } else {
            paymentUseCase.process(payment);
        }

        assertApprovedOnce(application.getId());
    }

    @Test
    void givenCompletedAuditAndPaidShortApplication_whenCompletionReceived_thenOutstandingApprovalIsPerformed() {
        final var application = storeShortApplication(ApplicationType.RENEWAL, PAID_AT, AuditStatus.COMPLETED);

        handlerUnderTest.process(new MarkAuditAsCompletedUseCase.Input(application.getId(), COMPLETED_AT));

        assertApprovedOnce(application.getId());
    }

    @Test
    void givenUnknownApplication_whenAuditCompleted_thenApplicationNotFoundIsThrown() {
        final UUID applicationId = UUID.randomUUID();

        assertThatThrownBy(() -> handlerUnderTest.process(new MarkAuditAsCompletedUseCase.Input(applicationId, COMPLETED_AT)))
                .isInstanceOf(ApplicationNotFoundException.class)
                .hasMessageContaining(applicationId.toString());
        assertThat(applicationRepository.count()).isZero();
        assertThat(applicationStatusHistoryJpaRepository.count()).isZero();
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenInvalidInput_whenAuditCompleted_thenConstraintViolationIsThrown() {
        assertThatThrownBy(() -> handlerUnderTest.process(null)).isInstanceOf(ConstraintViolationException.class);
        assertThatThrownBy(() -> handlerUnderTest.process(new MarkAuditAsCompletedUseCase.Input(null, COMPLETED_AT)))
                .isInstanceOf(ConstraintViolationException.class);
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenPublicationFailure_whenAuditCompleted_thenAuditStatusAndApprovalAndHistoryRollBack() {
        final var application = storeShortApplication(ApplicationType.RENEWAL, PAID_AT, AuditStatus.PENDING);
        doThrow(new IllegalStateException("publication failed")).when(publishTransactionalEventsPort).publishApplicationApprovedEvent(any(Application.class));

        assertThatThrownBy(() -> handlerUnderTest.process(new MarkAuditAsCompletedUseCase.Input(application.getId(), COMPLETED_AT)))
                .isInstanceOf(IllegalStateException.class).hasMessage("publication failed");

        final var unchanged = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(unchanged.getAuditStatus()).isEqualTo(AuditStatus.PENDING);
        assertThat(unchanged.getStatus()).isEqualTo(ApplicationStatus.AWAITING_PAYMENT);
        assertThat(unchanged.getPaidAt()).isEqualTo(PAID_AT);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
    }

    private Application storeShortApplication(final ApplicationType applicationType, final Instant paidAt, final AuditStatus auditStatus) {
        return storageHelper.store(ApplicationGenerator.generate(a -> a
                .applicationType(applicationType)
                .registrationDetailType(LicenceType.PURCHASE_REGISTRATION)
                .status(ApplicationStatus.AWAITING_PAYMENT)
                .paidAt(paidAt).auditStatus(auditStatus)));
    }

    private void assertApprovedOnce(final UUID applicationId) {
        final var updated = applicationRepository.findById(applicationId).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(ApplicationStatus.APPROVED);
        assertThat(updated.getAuditStatus()).isEqualTo(AuditStatus.COMPLETED);
        assertThat(updated.getPaidAt()).isEqualTo(PAID_AT);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).satisfiesExactly(history -> {
            assertThat(history.getApplication().getId()).isEqualTo(applicationId);
            assertThat(history.getStatus()).isEqualTo(ApplicationStatus.APPROVED);
            assertThat(history.getChangedAt()).isNotNull();
        });
        final var captor = ArgumentCaptor.forClass(Application.class);
        verify(publishTransactionalEventsPort).publishApplicationApprovedEvent(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(applicationId);
        assertThat(captor.getValue().getStatus()).isEqualTo(ApplicationStatus.APPROVED);
        assertThat(captor.getValue().getAuditStatus()).isEqualTo(AuditStatus.COMPLETED);
        assertThat(captor.getValue().getApplicationType()).isEqualTo(updated.getApplicationType());
        verify(publishTransactionalEventsPort, never()).publishApplicationReadyForApprovalEvent(any(Application.class));
        verifyNoMoreInteractions(publishTransactionalEventsPort);
    }
}
