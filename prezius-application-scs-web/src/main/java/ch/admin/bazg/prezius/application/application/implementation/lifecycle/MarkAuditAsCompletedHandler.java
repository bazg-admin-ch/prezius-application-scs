package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.MarkAuditAsCompletedUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetApplicationPort;
import ch.admin.bazg.prezius.application.application.services.ApplicationStatusTransitionService;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationFlowType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
@Slf4j
class MarkAuditAsCompletedHandler implements MarkAuditAsCompletedUseCase {

    private final GetApplicationPort getApplicationPort;
    private final ApplicationStatusTransitionService applicationStatusTransitionService;
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Override
    public void process(final Input input) {
        final Application application = getApplicationPort.getById(input.applicationId())
                .orElseThrow(() -> new ApplicationNotFoundException(input.applicationId()));

        application.markAuditCompleted(input.completedAt());
        log.info("Marked audit as completed for application {}", application.getId());

        if (application.getApplicationFlowType() == ApplicationFlowType.SHORT
                && application.getStatus() == ApplicationStatus.AWAITING_PAYMENT
                && application.isPaid()) {
            applicationStatusTransitionService.performAndRecordTransition(application, ApplicationStatus.APPROVED, ActorType.SYSTEM);
            publishTransactionalEventsPort.publishApplicationApprovedEvent(application);
            log.info("Application {} transitioned to APPROVED after audit completion", application.getId());
        }
    }
}
