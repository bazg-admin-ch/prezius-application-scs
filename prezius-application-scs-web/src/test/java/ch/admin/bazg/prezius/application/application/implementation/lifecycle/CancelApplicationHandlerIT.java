package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.CancelApplicationUseCase.Input;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.exception.BusinessPartnerNotAllowedToCancelApplicationException;
import ch.admin.bazg.prezius.application.domain.exception.EmployeeNotAuthorizedForApplicationCategoryException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class CancelApplicationHandlerIT extends ITBase {

    private final CancelApplicationHandler handlerUnderTest;

    @MockitoBean
    private PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Test
    void whenInputIsInvalid_thenConstraintViolationExceptionThrown() {
        // Null applicationId
        final Input input1 = new Input(null, ActorType.EMPLOYEE_EMK, List.of(RegistrationType.LICENCE), "reason", false, true);
        assertThatThrownBy(() -> handlerUnderTest.cancel(input1))
                .isInstanceOf(ConstraintViolationException.class);
        // Null authenticatedActorType
        final Input input2 = new Input(UUID.randomUUID(), null, List.of(RegistrationType.LICENCE), "reason", false, true);
        assertThatThrownBy(() -> handlerUnderTest.cancel(input2))
                .isInstanceOf(ConstraintViolationException.class);
        final Input input3 = new Input(UUID.randomUUID(), ActorType.SYSTEM, null, "reason", false, null);
        assertThatThrownBy(() -> handlerUnderTest.cancel(input3))
                .isInstanceOf(ConstraintViolationException.class);
        // null input
        assertThatThrownBy(() -> handlerUnderTest.cancel(null))
                .isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void whenApplicationNotFound_thenApplicationNotFoundExceptionThrown() {
        final Input input = new Input(UUID.randomUUID(), ActorType.SYSTEM, null, "reason", false, true);
        assertThatThrownBy(() -> handlerUnderTest.cancel(input))
                .isInstanceOf(ApplicationNotFoundException.class);
    }

    @Test
    void whenApplicationNotFoundAndErrorDisabled_thenDoNothing() {
        final Input input = new Input(UUID.randomUUID(), ActorType.SYSTEM, null, "Audit canceled", false, false);

        handlerUnderTest.cancel(input);

        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
        verify(publishTransactionalEventsPort, never())
                .publishApplicationCanceledEvent(any(Application.class), any(ApplicationStatus.class));
    }

    @Test
    void whenApplicationStatusIsInvalidAndErrorDisabled_thenBusinessLogicExceptionThrown() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.APPROVED)));
        final Input input = new Input(application.getId(), ActorType.SYSTEM, null, "Audit canceled", false, false);

        assertThatThrownBy(() -> handlerUnderTest.cancel(input))
                .isInstanceOf(ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException.class);
        assertThat(applicationRepository.findById(application.getId()).orElseThrow().getStatus())
                .isEqualTo(ApplicationStatus.APPROVED);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
    }

    @Test
    void whenEmployeeNotAllowedTypesNull_thenEmployeeNotAuthorizedForApplicationCategoryExceptionThrown() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.SUBMITTED)));

        final Input input = new Input(application.getId(), ActorType.EMPLOYEE_EMK, null, "reason", false, true);
        assertThatThrownBy(() -> handlerUnderTest.cancel(input))
                .isInstanceOf(EmployeeNotAuthorizedForApplicationCategoryException.class);
    }

    @Test
    void whenEmployeeNotAllowedTypesDoesNotContainType_thenEmployeeNotAuthorizedForApplicationCategoryExceptionThrown() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.SUBMITTED)));

        final Input input = new Input(application.getId(), ActorType.EMPLOYEE_EMK, List.of(RegistrationType.AGREEMENT), "reason", false, true);
        assertThatThrownBy(() -> handlerUnderTest.cancel(input))
                .isInstanceOf(EmployeeNotAuthorizedForApplicationCategoryException.class);
    }

    @Test
    void whenBusinessPartnerTriesToCancel_thenBusinessPartnerNotAllowedToModifyApplicationExceptionThrown() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.SUBMITTED)));

        final Input input = new Input(application.getId(), ActorType.BUSINESS_PARTNER, List.of(RegistrationType.AGREEMENT), "reason", false, true);
        assertThatThrownBy(() -> handlerUnderTest.cancel(input))
                .isInstanceOf(BusinessPartnerNotAllowedToCancelApplicationException.class);
    }

    @ParameterizedTest
    @EnumSource(value = ApplicationStatus.class, names = {"SUBMITTED", "READY_FOR_APPROVAL"})
    void whenEmployeeCancelsFromAllowedStatus_thenStatusSetAndHistoryCreated(final ApplicationStatus status) {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(status)));
        final Input input = new Input(application.getId(), ActorType.EMPLOYEE_EMK, List.of(application.getRegistrationDetailType().getType()), "cancelled by employee", false, true);

        handlerUnderTest.cancel(input);

        final var updatedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updatedApp.getStatus()).isEqualTo(ApplicationStatus.CANCELLED);
        final var history = applicationStatusHistoryJpaRepository.findAll();
        assertThat(history).satisfiesExactly(statusHistory -> {
            assertThat(statusHistory.getApplication().getId()).isEqualTo(application.getId());
            assertThat(statusHistory.getStatus()).isEqualTo(ApplicationStatus.CANCELLED);
            assertThat(statusHistory.getComment()).isEqualTo("cancelled by employee");
            assertThat(statusHistory.getChangedAt()).isNotNull();
        });
    }

    @ParameterizedTest
    @EnumSource(value = ApplicationStatus.class, names = {"AWAITING_PAYMENT", "AWAITING_CUSTOMER_ACTION"})
    void whenSystemCancelsFromAllowedStatus_thenStatusSetAndHistoryCreated(final ApplicationStatus status) {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(status)));
        final Input input = new Input(application.getId(), ActorType.SYSTEM, null, "cancelled by system", false, true);

        handlerUnderTest.cancel(input);

        final var updatedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updatedApp.getStatus()).isEqualTo(ApplicationStatus.CANCELLED);
        final var history = applicationStatusHistoryJpaRepository.findAll();
        assertThat(history).satisfiesExactly(statusHistory -> {
            assertThat(statusHistory.getApplication().getId()).isEqualTo(application.getId());
            assertThat(statusHistory.getStatus()).isEqualTo(ApplicationStatus.CANCELLED);
            assertThat(statusHistory.getComment()).isEqualTo("cancelled by system");
            assertThat(statusHistory.getChangedAt()).isNotNull();
        });
    }

    @ParameterizedTest
    @EnumSource(value = ApplicationStatus.class,
            names = {"SUBMITTED", "AWAITING_CUSTOMER_ACTION", "AWAITING_PAYMENT", "READY_FOR_APPROVAL", "FINAL_REWORK_REQUESTED"})
    void givenAuditPendingApplication_whenSystemCancelsFromCancellableStatus_thenStatusSetAndHistoryCreated(final ApplicationStatus status) {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .status(status)
                .auditStatus(AuditStatus.PENDING)));
        final Input input = new Input(application.getId(), ActorType.SYSTEM, null, "Audit canceled", false, true);

        handlerUnderTest.cancel(input);

        final var updatedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(updatedApp.getStatus()).isEqualTo(ApplicationStatus.CANCELLED);
        assertThat(applicationStatusHistoryJpaRepository.findAll())
                .singleElement()
                .satisfies(statusHistory -> {
                    assertThat(statusHistory.getApplication().getId()).isEqualTo(application.getId());
                    assertThat(statusHistory.getStatus()).isEqualTo(ApplicationStatus.CANCELLED);
                    assertThat(statusHistory.getComment()).isEqualTo("Audit canceled");
                    assertThat(statusHistory.getChangedAt()).isNotNull();
                });
    }

    @Test
    void givenAlreadyCanceledApplication_whenSystemCancels_thenDoesNothing() {
        final var application = storageHelper.store(ApplicationGenerator.generate(
                a -> a.status(ApplicationStatus.CANCELLED)));
        final Input input = new Input(application.getId(), ActorType.SYSTEM, null, "Audit canceled", false, true);

        handlerUnderTest.cancel(input);

        assertThat(applicationRepository.findById(application.getId()).orElseThrow().getStatus())
                .isEqualTo(ApplicationStatus.CANCELLED);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
        verify(publishTransactionalEventsPort, never())
                .publishApplicationCanceledEvent(any(Application.class), any(ApplicationStatus.class));
    }

    @Test
    void whenCancelWithExpiredFalse_thenEventIsPublished() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.SUBMITTED)));
        final Input input = new Input(application.getId(), ActorType.EMPLOYEE_EMK, List.of(application.getRegistrationDetailType().getType()), "cancelled", false, true);

        handlerUnderTest.cancel(input);

        verify(publishTransactionalEventsPort).publishApplicationCanceledEvent(any(Application.class), any(ApplicationStatus.class));
    }

    @Test
    void whenCancelWithExpiredFalse_thenEventIsPublishedWithCorrectPreviousStatus() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.AWAITING_PAYMENT)));
        final Input input = new Input(application.getId(), ActorType.SYSTEM, null, "cancelled", false, true);

        handlerUnderTest.cancel(input);

        verify(publishTransactionalEventsPort).publishApplicationCanceledEvent(any(Application.class), eq(ApplicationStatus.AWAITING_PAYMENT));
    }

    @Test
    void whenCancelWithExpiredTrue_thenEventIsNotPublished() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.AWAITING_PAYMENT)));
        final Input input = new Input(application.getId(), ActorType.SYSTEM, null, "expired payment", true, true);

        handlerUnderTest.cancel(input);

        verify(publishTransactionalEventsPort, never()).publishApplicationCanceledEvent(any(Application.class), any(ApplicationStatus.class));
    }

    static Stream<InvalidCancelCase> invalidCancelCases() {
        return Stream.of(
                // EMPLOYEE_EMK: invalid statuses
                new InvalidCancelCase(ActorType.EMPLOYEE_EMK, ApplicationStatus.CUSTOMER_REVIEW_REQUESTED),
                new InvalidCancelCase(ActorType.EMPLOYEE_EMK, ApplicationStatus.AWAITING_CUSTOMER_ACTION),
                new InvalidCancelCase(ActorType.EMPLOYEE_EMK, ApplicationStatus.AWAITING_PAYMENT),
                new InvalidCancelCase(ActorType.EMPLOYEE_EMK, ApplicationStatus.FINAL_REWORK_REQUESTED),
                new InvalidCancelCase(ActorType.EMPLOYEE_EMK, ApplicationStatus.APPROVED),
                new InvalidCancelCase(ActorType.EMPLOYEE_EMK, ApplicationStatus.CANCELLED),
                // SYSTEM: invalid statuses
                new InvalidCancelCase(ActorType.SYSTEM, ApplicationStatus.DRAFT),
                new InvalidCancelCase(ActorType.SYSTEM, ApplicationStatus.CUSTOMER_REVIEW_REQUESTED),
                new InvalidCancelCase(ActorType.SYSTEM, ApplicationStatus.APPROVED)
                        );
    }

    @ParameterizedTest
    @MethodSource("invalidCancelCases")
    void whenCancelFromInvalidStatusOrActor_thenBusinessLogicExceptionThrown(final InvalidCancelCase testCase) {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.status(testCase.status)));
        final List<RegistrationType> allowedTypes = Arrays.asList(RegistrationType.values());
        final Input input = new Input(application.getId(), testCase.actorType, allowedTypes, "reason", false, true);

        assertThatThrownBy(() -> handlerUnderTest.cancel(input))
                .isInstanceOf(ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException.class);
        // Status and history remain unchanged
        final var unchangedApp = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(unchangedApp.getStatus()).isEqualTo(testCase.status);
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
    }

    record InvalidCancelCase(ActorType actorType, ApplicationStatus status) {
    }
}
