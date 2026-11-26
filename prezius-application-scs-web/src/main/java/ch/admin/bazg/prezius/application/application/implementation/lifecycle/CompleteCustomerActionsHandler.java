package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.CompleteCustomerActionsUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.application.services.ApplicationAuthorizationService;
import ch.admin.bazg.prezius.application.application.services.ApplicationStatusTransitionService;
import ch.admin.bazg.prezius.application.domain.exception.StatusChangeTransitionGuardNotFulFilledException;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
class CompleteCustomerActionsHandler implements CompleteCustomerActionsUseCase {

    private final ApplicationAuthorizationService applicationAuthorizationService;
    private final ApplicationStatusTransitionService applicationStatusTransitionService;
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Override
    @Transactional
    public void completeCustomerActions(final Input input) {
        final var application = applicationAuthorizationService.getApplicationAsBusinessPartner(input.applicationId(), input.allowedBusinessPartnerId());

        applicationStatusTransitionService.performAndRecordTransition(application, ApplicationStatus.AWAITING_PAYMENT, ActorType.BUSINESS_PARTNER);
        try {
            applicationStatusTransitionService.performAndRecordTransition(application, ApplicationStatus.READY_FOR_APPROVAL, ActorType.SYSTEM);
            publishTransactionalEventsPort.publishApplicationReadyForApprovalEvent(application);
        } catch (final StatusChangeTransitionGuardNotFulFilledException exception) {
            log.info("Application {} could not be transitioned to READY_FOR_APPROVAL due to unmet guard conditions: {}", application.getId(), exception.getMessage());
        }
    }
}
