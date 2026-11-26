package ch.admin.bazg.prezius.application.domain.properties;

import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationFlowType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class StateGraphPropertiesTest extends ITBase {

    private final StateGraphProperties stateGraphProperties;

    @Test
    void getAvailableTargetStatus_forFullFlowSubmitted_returnsThree() {
        final var availableTransitions = stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.SUBMITTED);

        assertThat(availableTransitions)
                .hasSize(3)
                .contains(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED, ApplicationStatus.AWAITING_CUSTOMER_ACTION, ApplicationStatus.CANCELLED);
    }

    @Test
    void getAvailableTargetStatus_forShortFlowSubmitted_returnsThree() {
        final var availableTransitions = stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.SHORT, ApplicationStatus.SUBMITTED);

        assertThat(availableTransitions)
                .hasSize(3)
                .contains(ApplicationStatus.AWAITING_PAYMENT, ApplicationStatus.CUSTOMER_REVIEW_REQUESTED, ApplicationStatus.CANCELLED);
    }

    @Test
    void getAvailableTargetStatus_forDeletionDraft_returnsReadyForApproval() {
        final var availableTransitions = stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.DELETION, ApplicationStatus.DRAFT);

        assertThat(availableTransitions)
                .hasSize(1)
                .contains(ApplicationStatus.READY_FOR_APPROVAL);
    }

    @Test
    void getAvailableTargetStatus_whenTransitionNotFound_thenReturnEmpty() {
        final var availableTransitions = stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.APPROVED);

        assertThat(availableTransitions).isEmpty();
    }

    @Test
    void getWorkflowProperties_forFullFlow_returnsWorkflowWithTransitions() {
        final var workflowProperties = stateGraphProperties.getWorkflowProperties(ApplicationFlowType.FULL);

        assertThat(workflowProperties).isNotNull();
        assertThat(workflowProperties.transitions()).isNotEmpty();
    }

    @Test
    void getWorkflowProperties_forShortFlow_returnsWorkflowWithTransitions() {
        final var workflowProperties = stateGraphProperties.getWorkflowProperties(ApplicationFlowType.SHORT);

        assertThat(workflowProperties).isNotNull();
        assertThat(workflowProperties.transitions()).isNotEmpty();
    }

    @Test
    void getWorkflowProperties_forDeletion_returnsWorkflowWithTransitions() {
        final var workflowProperties = stateGraphProperties.getWorkflowProperties(ApplicationFlowType.DELETION);

        assertThat(workflowProperties).isNotNull();
        assertThat(workflowProperties.transitions()).isNotEmpty();
    }

    @Test
    void getWorkflowProperties_forUnknownType_throwsIllegalArgumentException() {
        final var emptyProperties = new StateGraphProperties(Map.of());

        assertThatThrownBy(() -> emptyProperties.getWorkflowProperties(ApplicationFlowType.FULL))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("FULL");
    }

}
