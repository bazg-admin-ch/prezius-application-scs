package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.CancelApplicationUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetApplicationPort;
import ch.admin.bazg.prezius.application.application.services.ApplicationAuthorizationService;
import ch.admin.bazg.prezius.application.application.services.ApplicationStatusTransitionService;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.exception.BusinessPartnerNotAllowedToCancelApplicationException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class CancelApplicationHandler implements CancelApplicationUseCase {

    private final GetApplicationPort getApplicationPort;
    private final ApplicationAuthorizationService applicationAuthorizationService;
    private final ApplicationStatusTransitionService applicationStatusTransitionService;
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Override
    @Transactional
    public void cancel(final Input input) {
        final Application application;
        try {
            application = switch (input.authenticatedActorType()) {
                case BUSINESS_PARTNER -> throw new BusinessPartnerNotAllowedToCancelApplicationException();
                case EMPLOYEE_EMK -> applicationAuthorizationService.getApplicationAsEmployee(input.applicationId(), input.allowedTypes());
                case SYSTEM -> getApplicationPort.getById(input.applicationId()).orElseThrow(() -> new ApplicationNotFoundException(input.applicationId()));
            };
        } catch (final ApplicationNotFoundException applicationNotFoundException) {
            if (!input.throwErrorIfApplicationNotFound()) {
                return;
            }
            throw applicationNotFoundException;
        }
        if (input.authenticatedActorType() == ActorType.SYSTEM && application.getStatus() == ApplicationStatus.CANCELLED) {
            return;
        }
        final var previousStatus = application.getStatus();
        applicationStatusTransitionService.performAndRecordTransition(application, ApplicationStatus.CANCELLED, input.authenticatedActorType(), input.cancelReason());

        if (!input.expired()) {
            publishTransactionalEventsPort.publishApplicationCanceledEvent(application, previousStatus);
        }
    }
}
