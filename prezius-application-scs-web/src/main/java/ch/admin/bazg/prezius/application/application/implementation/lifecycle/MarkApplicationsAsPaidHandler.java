package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.MarkApplicationsAsPaidUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetApplicationPort;
import ch.admin.bazg.prezius.application.application.services.ApplicationStatusTransitionService;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.exception.StatusChangeTransitionGuardNotFulFilledException;
import ch.admin.bazg.prezius.application.domain.exception.StatusTransitionNotAllowedException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
@Slf4j
class MarkApplicationsAsPaidHandler implements MarkApplicationsAsPaidUseCase {

    private final GetApplicationPort getApplicationPort;
    private final ApplicationStatusTransitionService applicationStatusTransitionService;
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Override
    public void process(final Input input) {
        input.paidApplications().forEach(this::markSingleApplicationAsPaid);
    }

    private void markSingleApplicationAsPaid(final PaidApplication paidApplicationInput) {
        final Application foundApplication = getApplicationPort.getById(paidApplicationInput.applicationId())
                .orElseThrow(() -> new ApplicationNotFoundException(paidApplicationInput.applicationId()));

        foundApplication.markPaid(paidApplicationInput.paidAt());
        log.info("Marked application {} as paid at {}", foundApplication.getId(), foundApplication.getPaidAt());

        applicationStatusTransitionService.getMainTargetStatus(foundApplication.getApplicationFlowType(), ApplicationStatus.AWAITING_PAYMENT)
                .ifPresent(targetStatus -> tryAutomaticTransitionAfterPayment(foundApplication, targetStatus));
    }

    private void tryAutomaticTransitionAfterPayment(final Application application, final ApplicationStatus targetStatus) {
        try {
            applicationStatusTransitionService.performAndRecordTransition(application, targetStatus, ActorType.SYSTEM);
            publishTransitionEvent(application, targetStatus);
        } catch (StatusTransitionNotAllowedException | StatusChangeTransitionGuardNotFulFilledException e) {
            log.debug("Automatic transition to {} after payment not possible for application {}: {}", targetStatus, application.getId(), e.getMessage());
        }
    }

    private void publishTransitionEvent(final Application application, final ApplicationStatus targetStatus) {
        if (targetStatus == ApplicationStatus.APPROVED) {
            publishTransactionalEventsPort.publishApplicationApprovedEvent(application);
            log.info("Application {} transitioned to APPROVED after payment", application.getId());
        }

        if (targetStatus == ApplicationStatus.READY_FOR_APPROVAL) {
            publishTransactionalEventsPort.publishApplicationReadyForApprovalEvent(application);
            log.info("Application {} transitioned to READY_FOR_APPROVAL after payment", application.getId());
        }
    }
}
