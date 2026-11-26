package ch.admin.bazg.prezius.application.application.implementation.uiinfo.progress;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineProgressUseCase;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationFlowType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static ch.admin.bazg.prezius.application.domain.domainservice.transition.ApplicationDocumentService.hasRequiredDocumentsUploaded;

@Component
@RequiredArgsConstructor
class ProgressStepsResolver {

    List<DetermineProgressUseCase.StepOutput> resolveProgressSteps(final Application application) {
        if (application.getStatus() == ApplicationStatus.CANCELLED) {
            return List.of();
        }

        return switch (application.getApplicationFlowType()) {
            case SHORT -> buildShortFlowSteps(application);
            case DELETION -> buildDeletionSteps(application);
            case FULL -> buildFullFlowSteps(application);
        };
    }

    private List<DetermineProgressUseCase.StepOutput> buildFullFlowSteps(final Application application) {
        final List<DetermineProgressUseCase.StepOutput> steps = new ArrayList<>();
        steps.add(createApplicationStep(application));
        steps.add(uploadDocumentsStep(application));
        steps.add(firstReviewStep(application));
        steps.add(physicalMarkImageStep(application));
        steps.add(paymentStep(application));
        steps.add(secondReviewStep(application));
        if (application.getAuditStatus() != AuditStatus.NOT_NEEDED) {
            steps.add(auditStep(application));
        }
        return List.copyOf(steps);
    }

    private List<DetermineProgressUseCase.StepOutput> buildShortFlowSteps(final Application application) {
        final List<DetermineProgressUseCase.StepOutput> steps = new ArrayList<>();
        steps.add(createApplicationStep(application));
        steps.add(uploadDocumentsStep(application));
        steps.add(firstReviewStep(application));
        steps.add(paymentStep(application));
        if (application.getAuditStatus() != AuditStatus.NOT_NEEDED) {
            steps.add(auditStep(application));
        }
        return List.copyOf(steps);
    }

    private List<DetermineProgressUseCase.StepOutput> buildDeletionSteps(final Application application) {
        return List.of(
                createApplicationStep(application),
                secondReviewStep(application)
        );
    }

    private DetermineProgressUseCase.StepOutput createApplicationStep(final Application application) {
        return DetermineProgressUseCase.StepOutput.builder()
                         .labelKey("createApplication")
                         .stepState(DetermineProgressUseCase.StepState.COMPLETED)
                         .changedAt(application.getCreatedAt().atZone(ZoneId.systemDefault()).toLocalDateTime())
                         .build();
    }

    private DetermineProgressUseCase.StepOutput uploadDocumentsStep(final Application application) {
        final DetermineProgressUseCase.StepState stepState = hasRequiredDocumentsUploaded(application, DocumentGate.SUBMISSION)
                ? DetermineProgressUseCase.StepState.COMPLETED
                : DetermineProgressUseCase.StepState.ACTIVE;

        return DetermineProgressUseCase.StepOutput.builder()
                         .labelKey("uploadDocuments")
                         .stepState(stepState)
                         .changedAt(resolveLastDocumentChange(application, DocumentGate.SUBMISSION))
                         .build();
    }

    private DetermineProgressUseCase.StepOutput firstReviewStep(final Application application) {
        final DetermineProgressUseCase.StepState stepState;
        if (application.getStatus().getPhase() > ApplicationStatus.SUBMITTED.getPhase()) {
            stepState = DetermineProgressUseCase.StepState.COMPLETED;
        } else if (application.getStatus() == ApplicationStatus.SUBMITTED) {
            stepState = DetermineProgressUseCase.StepState.ACTIVE;
        } else {
            stepState = DetermineProgressUseCase.StepState.UPCOMING;
        }

        final ApplicationStatus completionStatus = application.getApplicationFlowType() == ApplicationFlowType.SHORT
                ? ApplicationStatus.AWAITING_PAYMENT
                : ApplicationStatus.AWAITING_CUSTOMER_ACTION;

        return DetermineProgressUseCase.StepOutput.builder()
                         .labelKey("firstReview")
                         .stepState(stepState)
                         .changedAt(resolveLastStatusChange(application, completionStatus))
                         .build();
    }

    private DetermineProgressUseCase.StepOutput physicalMarkImageStep(final Application application) {
        final int currentPhase = application.getStatus().getPhase();
        final int awaitingCustomerPhase = ApplicationStatus.AWAITING_CUSTOMER_ACTION.getPhase();

        final DetermineProgressUseCase.StepState stepState;
        if (currentPhase > awaitingCustomerPhase) {
            stepState = DetermineProgressUseCase.StepState.COMPLETED;
        } else if ((application.getStatus() == ApplicationStatus.AWAITING_CUSTOMER_ACTION || application.getStatus() == ApplicationStatus.AWAITING_PAYMENT)
                && hasRequiredDocumentsUploaded(application, DocumentGate.APPROVAL)) {
            stepState = DetermineProgressUseCase.StepState.COMPLETED;
        } else if (currentPhase == awaitingCustomerPhase) {
            stepState = DetermineProgressUseCase.StepState.ACTIVE;
        } else {
            stepState = DetermineProgressUseCase.StepState.UPCOMING;
        }

        return DetermineProgressUseCase.StepOutput.builder()
                         .labelKey("physicalMarkImage")
                         .stepState(stepState)
                         .changedAt(resolveLastDocumentChange(application, DocumentGate.APPROVAL))
                         .build();
    }

    private DetermineProgressUseCase.StepOutput paymentStep(final Application application) {
        final int currentPhase = application.getStatus().getPhase();
        final int awaitingCustomerPhase = ApplicationStatus.AWAITING_CUSTOMER_ACTION.getPhase();

        final DetermineProgressUseCase.StepState stepState;
        if (currentPhase >= awaitingCustomerPhase && application.isPaid()) {
            stepState = DetermineProgressUseCase.StepState.COMPLETED;
        } else if (currentPhase >= awaitingCustomerPhase) {
            stepState = DetermineProgressUseCase.StepState.ACTIVE;
        } else {
            stepState = DetermineProgressUseCase.StepState.UPCOMING;
        }

        final LocalDateTime changedAt = application.isPaid()
                ? application.getPaidAt().atZone(ZoneId.systemDefault()).toLocalDateTime()
                : null;

        return DetermineProgressUseCase.StepOutput.builder()
                         .labelKey("payment")
                         .stepState(stepState)
                         .changedAt(changedAt)
                         .build();
    }

    private DetermineProgressUseCase.StepOutput secondReviewStep(final Application application) {
        final DetermineProgressUseCase.StepState stepState;
        if (application.getStatus() == ApplicationStatus.APPROVED) {
            stepState = DetermineProgressUseCase.StepState.COMPLETED;
        } else if (application.getStatus().getPhase() == ApplicationStatus.READY_FOR_APPROVAL.getPhase()) {
            stepState = DetermineProgressUseCase.StepState.ACTIVE;
        } else {
            stepState = DetermineProgressUseCase.StepState.UPCOMING;
        }

        return DetermineProgressUseCase.StepOutput.builder()
                         .labelKey("secondReview")
                         .stepState(stepState)
                         .changedAt(resolveLastStatusChange(application, ApplicationStatus.APPROVED))
                         .build();
    }

    private DetermineProgressUseCase.StepOutput auditStep(final Application application) {
        final DetermineProgressUseCase.StepState stepState = application.getAuditStatus() == AuditStatus.COMPLETED
                ? DetermineProgressUseCase.StepState.COMPLETED
                : DetermineProgressUseCase.StepState.ACTIVE;

        final LocalDateTime changedAt = application.getAuditCompletedAt() != null
                ? application.getAuditCompletedAt().atZone(ZoneId.systemDefault()).toLocalDateTime()
                : null;

        return DetermineProgressUseCase.StepOutput.builder()
                         .labelKey("audit")
                         .stepState(stepState)
                         .changedAt(changedAt)
                         .build();
    }

    private static LocalDateTime resolveLastDocumentChange(final Application application, final DocumentGate documentGate) {
        return application.getDocumentStatusTrackers()
                          .stream()
                          .filter(tracker -> tracker.getDocumentGate() == documentGate)
                          .filter(documentStatusTracker -> documentStatusTracker.getLastUploadedAt() != null)
                          .map(tracker -> tracker.getLastUploadedAt().atZone(ZoneId.systemDefault()).toLocalDateTime())
                          .max(LocalDateTime::compareTo)
                          .orElse(null);
    }

    private static LocalDateTime resolveLastStatusChange(final Application application, final ApplicationStatus status) {
        return application.getApplicationStatusHistory()
                          .stream()
                          .filter(history -> history.getStatus() == status)
                          .map(history -> history.getChangedAt().atZone(ZoneId.systemDefault()).toLocalDateTime())
                          .max(LocalDateTime::compareTo)
                          .orElse(null);
    }
}
