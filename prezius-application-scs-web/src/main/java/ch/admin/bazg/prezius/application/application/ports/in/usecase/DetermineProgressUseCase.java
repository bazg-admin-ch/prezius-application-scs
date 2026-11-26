package ch.admin.bazg.prezius.application.application.ports.in.usecase;

import ch.admin.bazg.prezius.application.domain.domainservice.transition.TransitionGuard;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Validated
public interface DetermineProgressUseCase {

    Output determineProgress(@NotNull @Valid ch.admin.bazg.prezius.application.application.ports.common.ApplicationAuthorizationServiceInput input);

    @Builder
    record Output(
            BannerOutput banner,
            List<StepOutput> steps,
            ApplicationType applicationType
    ) {}

    @Builder
    record BannerOutput(
            ApplicationStatus applicationStatus,
            BannerState bannerState,
            String comment,
            TransitionGuard.ViolatedReasonType requirementsNotMetReason,
            List<DocumentType> missingDocuments,
            LocalDate expiresOn
    ) {}

    enum BannerState {
        READY_FOR_USER_ACTION,
        AWAITING_COUNTERPART,
        REQUIREMENTS_NOT_MET,
        SUCCESSFULLY_TERMINATED,
        CANCELED,
    }

    @Builder
    record StepOutput(
            StepState stepState,
            String labelKey,
            LocalDateTime changedAt
    ) {}

    enum StepState {
        COMPLETED,
        ACTIVE,
        UPCOMING,
    }
}
