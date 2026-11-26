package ch.admin.bazg.prezius.application.domain.domainservice.transition;

import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationFlowType;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.StatusChangeAction;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TransitionGuardRegistryTest {

    @Test
    void whenTransitionExists_thenReturnTransitionWithAction() {
        final var result = TransitionGuardRegistry.findTransitionByFromAndToStatus(
                ApplicationFlowType.FULL,
                ApplicationStatus.DRAFT,
                ApplicationStatus.SUBMITTED
        );

        assertThat(result).isPresent();
        assertThat(result.get().from()).isEqualTo(ApplicationStatus.DRAFT);
        assertThat(result.get().to()).isEqualTo(ApplicationStatus.SUBMITTED);
        assertThat(result.get().action()).isEqualTo(StatusChangeAction.SUBMIT);
    }

    @Test
    void whenTransitionDoesNotExist_thenReturnEmpty() {
        final var result = TransitionGuardRegistry.findTransitionByFromAndToStatus(
                ApplicationFlowType.FULL,
                ApplicationStatus.DRAFT,
                ApplicationStatus.APPROVED
        );

        assertThat(result).isEmpty();
    }

    @Test
    void givenShortFlowPaymentTransition_whenGuardsRequested_thenAuditGuardIsNotIncluded() {
        final var guards = TransitionGuardRegistry.getGuardsFor(
                ApplicationFlowType.SHORT,
                ApplicationStatus.SUBMITTED,
                ApplicationStatus.AWAITING_PAYMENT);

        assertThat(guards).noneMatch(AuditStatusNotPendingGuard.class::isInstance);
    }

    @Test
    void givenShortFlowApprovalTransition_whenGuardsRequested_thenAuditGuardIsIncluded() {
        final var guards = TransitionGuardRegistry.getGuardsFor(
                ApplicationFlowType.SHORT,
                ApplicationStatus.AWAITING_PAYMENT,
                ApplicationStatus.APPROVED);

        assertThat(guards).anyMatch(AuditStatusNotPendingGuard.class::isInstance);
    }

    @Test
    void givenApprovalTransition_whenGuardsRequested_thenAuditGuardIsIncluded() {
        final var guards = TransitionGuardRegistry.getGuardsFor(
                ApplicationFlowType.FULL,
                ApplicationStatus.READY_FOR_APPROVAL,
                ApplicationStatus.APPROVED);

        assertThat(guards).anyMatch(AuditStatusNotPendingGuard.class::isInstance);
    }

    @Test
    void givenFullSubmittedCancellation_whenSystemActor_thenTransitionIsAllowed() {
        final var guards = TransitionGuardRegistry.getGuardsFor(
                ApplicationFlowType.FULL,
                ApplicationStatus.SUBMITTED,
                ApplicationStatus.CANCELLED);

        assertThat(guards).isNotEmpty().allSatisfy(guard ->
                assertThat(guard.determineDecision(null, ActorType.SYSTEM).isAllowed()).isTrue());
    }

    @Test
    void givenFullReadyForApprovalCancellation_whenSystemActor_thenTransitionIsAllowed() {
        final var guards = TransitionGuardRegistry.getGuardsFor(
                ApplicationFlowType.FULL,
                ApplicationStatus.READY_FOR_APPROVAL,
                ApplicationStatus.CANCELLED);

        assertThat(guards).isNotEmpty().allSatisfy(guard ->
                assertThat(guard.determineDecision(null, ActorType.SYSTEM).isAllowed()).isTrue());
    }

    @Test
    void givenShortSubmittedCancellation_whenSystemActor_thenTransitionIsAllowed() {
        final var guards = TransitionGuardRegistry.getGuardsFor(
                ApplicationFlowType.SHORT,
                ApplicationStatus.SUBMITTED,
                ApplicationStatus.CANCELLED);

        assertThat(guards).isNotEmpty().allSatisfy(guard ->
                assertThat(guard.determineDecision(null, ActorType.SYSTEM).isAllowed()).isTrue());
    }

}