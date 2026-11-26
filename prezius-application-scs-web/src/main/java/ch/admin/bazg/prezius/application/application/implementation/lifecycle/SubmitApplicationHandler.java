package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.SubmitApplicationUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.application.services.ApplicationAuthorizationService;
import ch.admin.bazg.prezius.application.application.services.ApplicationStatusTransitionService;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class SubmitApplicationHandler implements SubmitApplicationUseCase {

    private final ApplicationAuthorizationService applicationAuthorizationService;
    private final ApplicationStatusTransitionService applicationStatusTransitionService;
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Override
    @Transactional
    public void submit(final Input input) {
        final var application = applicationAuthorizationService.getApplicationAsBusinessPartner(input.applicationId(), input.allowedBusinessPartnerId());

        applicationStatusTransitionService.performAndRecordTransition(application, ApplicationStatus.SUBMITTED, ActorType.BUSINESS_PARTNER);
        publishTransactionalEventsPort.publishApplicationSubmittedEvent(application);
    }
}
