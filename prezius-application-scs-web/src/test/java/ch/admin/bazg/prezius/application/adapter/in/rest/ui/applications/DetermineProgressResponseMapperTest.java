package ch.admin.bazg.prezius.application.adapter.in.rest.ui.applications;

import ch.admin.bazg.prezius.application.api.ui.model.GetApplicationProgressDto;
import ch.admin.bazg.prezius.application.api.ui.model.ProgressBannerDto;
import ch.admin.bazg.prezius.application.api.ui.model.ProgressStepDto;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineProgressUseCase;
import ch.admin.bazg.prezius.application.domain.domainservice.transition.TransitionGuard;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static ch.admin.bazg.prezius.application.common.mocks.MockProfiles.TEST;
import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles(TEST)
@SpringBootTest(classes = {
        DetermineProgressResponseMapperImpl.class
})
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class DetermineProgressResponseMapperTest {

    @Autowired
    private DetermineProgressResponseMapper mapper;

    @Test
    void mapsAllFieldsCorrectly() {
        // Arrange
        final var expiresOn = LocalDate.of(2027, 6, 30);
        final var banner = DetermineProgressUseCase.BannerOutput.builder()
                .applicationStatus(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED)
                .bannerState(DetermineProgressUseCase.BannerState.REQUIREMENTS_NOT_MET)
                .comment("Please upload the correct document")
                .requirementsNotMetReason(TransitionGuard.ViolatedReasonType.MISSING_DOCUMENTS)
                .missingDocuments(List.of(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentType.PHYSICAL_MARK_IMAGE))
                .expiresOn(expiresOn)
                .build();

        final var step1 = DetermineProgressUseCase.StepOutput.builder()
                .stepState(DetermineProgressUseCase.StepState.COMPLETED)
                .labelKey("step.submitted")
                .changedAt(LocalDateTime.of(2025, 11, 1, 10, 0))
                .build();

        final var step2 = DetermineProgressUseCase.StepOutput.builder()
                .stepState(DetermineProgressUseCase.StepState.ACTIVE)
                .labelKey("step.inReview")
                .changedAt(LocalDateTime.of(2025, 11, 2, 14, 30))
                .build();

        final var step3 = DetermineProgressUseCase.StepOutput.builder()
                .stepState(DetermineProgressUseCase.StepState.UPCOMING)
                .labelKey("step.approved")
                .changedAt(LocalDateTime.of(2025, 11, 3, 9, 15))
                .build();

        final var output = DetermineProgressUseCase.Output.builder()
                .banner(banner)
                .steps(List.of(step1, step2, step3))
                .applicationType(ApplicationType.RENEWAL)
                .build();

        // Act
        final GetApplicationProgressDto dto = mapper.toDto(output);

        // Assert
        assertThat(dto.getBanner()).isNotNull();
        assertThat(dto.getBanner().getApplicationStatus()).isEqualTo(ch.admin.bazg.prezius.application.api.ui.model.ApplicationStatus.CUSTOMER_REVIEW_REQUESTED);
        assertThat(dto.getBanner().getState()).isEqualTo(ProgressBannerDto.StateEnum.PRECONDITIONS_NOT_MET);
        assertThat(dto.getBanner().getComment()).isEqualTo("Please upload the correct document");
        assertThat(dto.getBanner().getRequirementsNotMetReason()).isEqualTo(ProgressBannerDto.RequirementsNotMetReasonEnum.DOCUMENTS_REQUIRED);
        assertThat(dto.getBanner().getMissingDocuments()).containsExactly(
                ch.admin.bazg.prezius.application.api.ui.model.DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER,
                ch.admin.bazg.prezius.application.api.ui.model.DocumentType.PHYSICAL_MARK_IMAGE
        );
        assertThat(dto.getBanner().getExpiresOn()).isEqualTo(expiresOn);

        assertThat(dto.getApplicationType()).isEqualTo(ch.admin.bazg.prezius.application.api.ui.model.ApplicationType.RENEWAL);

        assertThat(dto.getSteps()).hasSize(3);
        assertThat(dto.getSteps().get(0)).satisfies(stepDto -> {
            assertThat(stepDto.getStepState()).isEqualTo(ProgressStepDto.StepStateEnum.COMPLETED);
            assertThat(stepDto.getLabelKey()).isEqualTo("step.submitted");
            assertThat(stepDto.getChangedAt()).isEqualTo(LocalDateTime.of(2025, 11, 1, 10, 0));
        });
        assertThat(dto.getSteps().get(1)).satisfies(stepDto -> {
            assertThat(stepDto.getStepState()).isEqualTo(ProgressStepDto.StepStateEnum.ACTIVE);
            assertThat(stepDto.getLabelKey()).isEqualTo("step.inReview");
            assertThat(stepDto.getChangedAt()).isEqualTo(LocalDateTime.of(2025, 11, 2, 14, 30));
        });
        assertThat(dto.getSteps().get(2)).satisfies(stepDto -> {
            assertThat(stepDto.getStepState()).isEqualTo(ProgressStepDto.StepStateEnum.UPCOMING);
            assertThat(stepDto.getLabelKey()).isEqualTo("step.approved");
            assertThat(stepDto.getChangedAt()).isEqualTo(LocalDateTime.of(2025, 11, 3, 9, 15));
        });
    }

    @Test
    void mapsOutputWithoutBanner() {
        // Arrange
        final var step = DetermineProgressUseCase.StepOutput.builder()
                .stepState(DetermineProgressUseCase.StepState.COMPLETED)
                .labelKey("step.submitted")
                .changedAt(LocalDateTime.of(2025, 11, 1, 10, 0))
                .build();

        final var output = DetermineProgressUseCase.Output.builder()
                .banner(null)
                .steps(List.of(step))
                .build();

        // Act
        final GetApplicationProgressDto dto = mapper.toDto(output);

        // Assert
        assertThat(dto.getBanner()).isNull();
        assertThat(dto.getSteps()).hasSize(1);
    }

    @Test
    void mapsAllBannerStates() {
        assertThat(mapper.toBannerStateDto(DetermineProgressUseCase.BannerState.READY_FOR_USER_ACTION))
                .isEqualTo(ProgressBannerDto.StateEnum.READY_FOR_USER_ACTION);
        assertThat(mapper.toBannerStateDto(DetermineProgressUseCase.BannerState.AWAITING_COUNTERPART))
                .isEqualTo(ProgressBannerDto.StateEnum.AWAITING_COUNTERPART_ACTION);
        assertThat(mapper.toBannerStateDto(DetermineProgressUseCase.BannerState.REQUIREMENTS_NOT_MET))
                .isEqualTo(ProgressBannerDto.StateEnum.PRECONDITIONS_NOT_MET);
        assertThat(mapper.toBannerStateDto(DetermineProgressUseCase.BannerState.SUCCESSFULLY_TERMINATED))
                .isEqualTo(ProgressBannerDto.StateEnum.APPROVED);
        assertThat(mapper.toBannerStateDto(DetermineProgressUseCase.BannerState.CANCELED))
                .isEqualTo(ProgressBannerDto.StateEnum.CANCELED);
        assertThat(mapper.toBannerStateDto(null)).isNull();
    }

    @Test
    void mapsAllStepStates() {
        assertThat(mapper.toStepStateDto(DetermineProgressUseCase.StepState.COMPLETED))
                .isEqualTo(ProgressStepDto.StepStateEnum.COMPLETED);
        assertThat(mapper.toStepStateDto(DetermineProgressUseCase.StepState.ACTIVE))
                .isEqualTo(ProgressStepDto.StepStateEnum.ACTIVE);
        assertThat(mapper.toStepStateDto(DetermineProgressUseCase.StepState.UPCOMING))
                .isEqualTo(ProgressStepDto.StepStateEnum.UPCOMING);
        assertThat(mapper.toStepStateDto(null)).isNull();
    }

    @Test
    void mapsAllRequirementsNotMetReasons() {
        assertThat(mapper.toRequirementsNotMetReasonDto(TransitionGuard.ViolatedReasonType.MISSING_DOCUMENTS))
                .isEqualTo(ProgressBannerDto.RequirementsNotMetReasonEnum.DOCUMENTS_REQUIRED);
        assertThat(mapper.toRequirementsNotMetReasonDto(TransitionGuard.ViolatedReasonType.INVOICE_NOT_PAID))
                .isEqualTo(ProgressBannerDto.RequirementsNotMetReasonEnum.OUTSTANDING_PAYMENT);
        assertThat(mapper.toRequirementsNotMetReasonDto(TransitionGuard.ViolatedReasonType.AUDIT_PENDING))
                .isEqualTo(ProgressBannerDto.RequirementsNotMetReasonEnum.AUDIT_PENDING);
        assertThat(mapper.toRequirementsNotMetReasonDto(TransitionGuard.ViolatedReasonType.WRONG_ACTOR_TYPE))
                .isNull();
        assertThat(mapper.toRequirementsNotMetReasonDto(TransitionGuard.ViolatedReasonType.INVOICE_ALREADY_PAID))
                .isNull();
        assertThat(mapper.toRequirementsNotMetReasonDto(null)).isNull();
    }

    @Test
    void mapsApplicationStatus() {
        assertThat(mapper.toApplicationStatusDto(ApplicationStatus.SUBMITTED))
                .isEqualTo(ch.admin.bazg.prezius.application.api.ui.model.ApplicationStatus.SUBMITTED);
        assertThat(mapper.toApplicationStatusDto(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED))
                .isEqualTo(ch.admin.bazg.prezius.application.api.ui.model.ApplicationStatus.CUSTOMER_REVIEW_REQUESTED);
        assertThat(mapper.toApplicationStatusDto(null)).isNull();
    }

    @ParameterizedTest(
            name = "maps DocumentType.{0} to UI DocumentType.{0}"
    )
    @CsvSource({
            "EXTRACT_OF_COMMERCIAL_REGISTER, EXTRACT_OF_COMMERCIAL_REGISTER",
            "PHYSICAL_MARK_IMAGE, PHYSICAL_MARK_IMAGE",
            "MARK_IMAGE, MARK_IMAGE"
    })
    void mapsDocumentTypes(final DocumentType inputType, final ch.admin.bazg.prezius.application.api.ui.model.DocumentType expectedType) {
        final var result = mapper.toDocumentTypeDto(inputType);
        assertThat(result).isEqualTo(expectedType);
    }

    @Test
    void mapsNullDocumentType() {
        assertThat(mapper.toDocumentTypeDto(null)).isNull();
    }

    @Test
    void mapsBannerWithNullOptionalFields() {
        // Arrange
        final var banner = DetermineProgressUseCase.BannerOutput.builder()
                .applicationStatus(ApplicationStatus.SUBMITTED)
                .bannerState(DetermineProgressUseCase.BannerState.AWAITING_COUNTERPART)
                .comment(null)
                .requirementsNotMetReason(null)
                .missingDocuments(null)
                .build();

        // Act
        final ProgressBannerDto dto = mapper.toBannerDto(banner);

        // Assert
        assertThat(dto).isNotNull();
        assertThat(dto.getApplicationStatus()).isEqualTo(ch.admin.bazg.prezius.application.api.ui.model.ApplicationStatus.SUBMITTED);
        assertThat(dto.getState()).isEqualTo(ProgressBannerDto.StateEnum.AWAITING_COUNTERPART_ACTION);
        assertThat(dto.getComment()).isNull();
        assertThat(dto.getRequirementsNotMetReason()).isNull();
        assertThat(dto.getMissingDocuments()).isNull();
    }

    @Test
    void mapsNullExpiresOnInBanner() {
        final var banner = DetermineProgressUseCase.BannerOutput.builder()
                .applicationStatus(ApplicationStatus.APPROVED)
                .bannerState(DetermineProgressUseCase.BannerState.SUCCESSFULLY_TERMINATED)
                .expiresOn(null)
                .missingDocuments(List.of())
                .build();

        final ProgressBannerDto dto = mapper.toBannerDto(banner);

        assertThat(dto.getExpiresOn()).isNull();
        assertThat(dto).isNotNull();
        assertThat(dto.getApplicationStatus()).isEqualTo(ch.admin.bazg.prezius.application.api.ui.model.ApplicationStatus.APPROVED);
    }
}
