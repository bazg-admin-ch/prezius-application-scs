package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.ApproveApplicationUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.application.services.ApplicationAuthorizationService;
import ch.admin.bazg.prezius.application.application.services.ApplicationStatusTransitionService;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.persisted.MarkAttributes;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class ApproveApplicationHandler implements ApproveApplicationUseCase {

    private final ApplicationAuthorizationService applicationAuthorizationService;
    private final ApplicationStatusTransitionService applicationStatusTransitionService;
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Override
    @Transactional
    public void approve(final Input input) {
        final var application = applicationAuthorizationService.getApplicationAsEmployee(input.applicationId(), input.allowedTypes());
        applicationStatusTransitionService.performAndRecordTransition(application, ApplicationStatus.APPROVED, ActorType.EMPLOYEE_EMK);
        application.captureMarkAttributes(MarkAttributes.of(input.charactersCombination(), input.numbersCombination(),
                input.markFrameIds(), input.markDescriptorIds()));
        publishTransactionalEventsPort.publishApplicationApprovedEvent(application);
    }
}
