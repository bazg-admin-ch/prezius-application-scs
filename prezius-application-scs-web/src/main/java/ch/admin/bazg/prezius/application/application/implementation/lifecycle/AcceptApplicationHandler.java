package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.AcceptApplicationUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.application.ports.out.message.SendNotificationPort;
import ch.admin.bazg.prezius.application.application.services.ApplicationAuthorizationService;
import ch.admin.bazg.prezius.application.application.services.ApplicationStatusTransitionService;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationTypeNotSupportedException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class AcceptApplicationHandler implements AcceptApplicationUseCase {

    private final ApplicationAuthorizationService applicationAuthorizationService;
    private final ApplicationStatusTransitionService applicationStatusTransitionService;
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;
    private final SendNotificationPort sendNotificationPort;

    @Override
    @Transactional
    public void accept(final Input input) {
        final var application = applicationAuthorizationService.getApplicationAsEmployee(input.applicationId(), input.allowedTypes());
        final ApplicationStatus targetStatus = determineTargetStatus(application);
        applicationStatusTransitionService.performAndRecordTransition(application, targetStatus, ActorType.EMPLOYEE_EMK);
        publishTransactionalEventsPort.publishApplicationAcceptedEvent(application);
        sendNotificationPort.sendApplicationAcceptedNotification(application);
    }

    private ApplicationStatus determineTargetStatus(final Application application) {
        return applicationStatusTransitionService.getMainTargetStatus(application.getApplicationFlowType(), ApplicationStatus.SUBMITTED)
                .orElseThrow(() -> new ApplicationTypeNotSupportedException(
                        "Accept is not allowed for application flow type: " + application.getApplicationFlowType()));
    }
}
