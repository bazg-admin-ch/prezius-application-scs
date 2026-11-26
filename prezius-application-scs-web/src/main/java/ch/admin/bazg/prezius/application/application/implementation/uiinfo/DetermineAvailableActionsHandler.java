package ch.admin.bazg.prezius.application.application.implementation.uiinfo;

import ch.admin.bazg.prezius.application.application.ports.common.ApplicationAuthorizationServiceInput;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineAvailableActionsUseCase;
import ch.admin.bazg.prezius.application.application.services.ApplicationAuthorizationService;
import ch.admin.bazg.prezius.application.application.services.ApplicationStatusTransitionService;
import ch.admin.bazg.prezius.application.domain.domainservice.transition.TransitionGuard;
import ch.admin.bazg.prezius.application.domain.domainservice.transition.TransitionGuardRegistry;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.properties.UiActionProperties;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationFlowType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.OtherAction;
import ch.admin.bazg.prezius.application.domain.valueobject.StatusTransition;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@RequiredArgsConstructor
@TransactionalReadReplica
@Component
class DetermineAvailableActionsHandler implements DetermineAvailableActionsUseCase {

    private final ApplicationAuthorizationService applicationAuthorizationService;
    private final ApplicationStatusTransitionService applicationStatusTransitionService;
    private final UiActionProperties uiActionProperties;

    @Override
    public Output process(final ApplicationAuthorizationServiceInput input) {
        final var application = applicationAuthorizationService.getApplication(input);

        final var statusChangeActionItems = applicationStatusTransitionService
                .getAvailableTargetStatus(application.getApplicationFlowType(), application.getStatus())
                .stream()
                .map(targetStatus -> mapToStatusChangeActionItem(application, targetStatus, input.authenticatedActorType()))
                .filter(item -> item.enabled() || item.disabledReasonKey() != TransitionGuard.ViolatedReasonType.WRONG_ACTOR_TYPE)
                .toList();

        final List<OtherActionItem> otherActionItems = buildOtherActionItems(application.getApplicationFlowType(), input.authenticatedActorType(), application.getStatus());

        return new DetermineAvailableActionsUseCase.Output(statusChangeActionItems, otherActionItems);
    }

    private List<OtherActionItem> buildOtherActionItems(final ApplicationFlowType applicationFlowType, final ActorType actorType, final ApplicationStatus status) {
        final var configuredActions = uiActionProperties.otherActions()
                .getOrDefault(actorType, Map.of())
                .getOrDefault(status, List.of())
                .stream()
                .map(OtherActionItem::new);

        if (applicationFlowType == ApplicationFlowType.DELETION) {
            return configuredActions.toList();
        }
        return Stream.concat(Stream.of(new OtherActionItem(OtherAction.EDIT_DOCUMENTS)), configuredActions).toList();
    }

    private StatusChangeActionItem mapToStatusChangeActionItem(final Application application, final ApplicationStatus targetStatus, final ActorType actorType) {

        final var action = TransitionGuardRegistry.findTransitionByFromAndToStatus(application.getApplicationFlowType(), application.getStatus(), targetStatus)
                .map(StatusTransition::action)
                .orElse(null);
        final var decision = applicationStatusTransitionService.evaluateGuards(application, targetStatus, actorType);

        return new StatusChangeActionItem(
                action,
                targetStatus,
                decision.isAllowed(),
                decision.violatedReasonType() == null ? null : decision.violatedReasonType());
    }
}
