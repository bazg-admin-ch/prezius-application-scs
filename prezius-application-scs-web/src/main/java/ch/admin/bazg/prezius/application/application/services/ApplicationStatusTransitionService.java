package ch.admin.bazg.prezius.application.application.services;

import ch.admin.bazg.prezius.application.application.ports.out.persistence.StoreApplicationStatusHistoryPort;
import ch.admin.bazg.prezius.application.domain.domainservice.transition.TransitionGuard;
import ch.admin.bazg.prezius.application.domain.domainservice.transition.TransitionGuardRegistry;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationStatusHistory;
import ch.admin.bazg.prezius.application.domain.properties.StateGraphProperties;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationFlowType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.exception.StatusTransitionNotAllowedException;
import ch.admin.bazg.prezius.application.domain.exception.StatusChangeTransitionGuardNotFulFilledException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ApplicationStatusTransitionService {

    private final StateGraphProperties stateGraphProperties;
    private final StoreApplicationStatusHistoryPort storeApplicationStatusHistoryPort;

    public void performAndRecordTransition(final Application application,
                                           final ApplicationStatus targetStatus,
                                           final ActorType actorType) {
        this.performAndRecordTransition(application, targetStatus, actorType, null);
    }

    public void performAndRecordTransition(final Application application,
                                           final ApplicationStatus targetStatus,
                                           final ActorType actorType,
                                           final String transitionReason) {
        this.ensureTransitionAllowedAndGuardsFulfilled(application, targetStatus, actorType);
        application.changeStatus(targetStatus);
        storeApplicationStatusHistoryPort.store(ApplicationStatusHistory.createNew(application, transitionReason));
    }

    public TransitionGuard.Decision evaluateGuards(final Application application, final ApplicationStatus targetStatus, final ActorType actorType) {
        final List<TransitionGuard> guards = TransitionGuardRegistry.getGuardsFor(application.getApplicationFlowType(), application.getStatus(), targetStatus);
        return guards.stream()
                     .map(guard -> guard.determineDecision(application, actorType))
                     .filter(decision -> !decision.isAllowed())
                     .findFirst()
                     .orElseGet(TransitionGuard.Decision::allowed);
    }

    public List<ApplicationStatus> getAvailableTargetStatus(final ApplicationFlowType applicationFlowType, final ApplicationStatus fromStatus) {
        return stateGraphProperties.getAvailableTargetStatus(applicationFlowType, fromStatus);
    }

    public Optional<ApplicationStatus> getMainTargetStatus(final ApplicationFlowType applicationFlowType, final ApplicationStatus fromStatus) {
        final var transition = stateGraphProperties.getWorkflowProperties(applicationFlowType).transitions().get(fromStatus);
        return Optional.ofNullable(transition)
                       .map(StateGraphProperties.Transitions::main);
    }

    private boolean isGraphTransitionAllowed(final ApplicationFlowType applicationFlowType, final ApplicationStatus from, final ApplicationStatus to) {
        return stateGraphProperties.getAvailableTargetStatus(applicationFlowType, from).contains(to);
    }

    private void ensureTransitionAllowedAndGuardsFulfilled(final Application application,
                                                           final ApplicationStatus targetStatus,
                                                           final ActorType actorType) {

        if (!isGraphTransitionAllowed(application.getApplicationFlowType(), application.getStatus(), targetStatus)) {
            throw new StatusTransitionNotAllowedException(application.getStatus(), targetStatus);
        }

        final TransitionGuard.Decision decision = evaluateGuards(application, targetStatus, actorType);
        if (!decision.isAllowed()) {
            throw new StatusChangeTransitionGuardNotFulFilledException(decision.violatedReasonType());
        }
    }
}
