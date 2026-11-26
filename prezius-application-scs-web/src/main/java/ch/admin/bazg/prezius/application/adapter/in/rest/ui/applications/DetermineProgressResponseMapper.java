package ch.admin.bazg.prezius.application.adapter.in.rest.ui.applications;

import ch.admin.bazg.prezius.application.api.ui.model.GetApplicationProgressDto;
import ch.admin.bazg.prezius.application.api.ui.model.ProgressBannerDto;
import ch.admin.bazg.prezius.application.api.ui.model.ProgressStepDto;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineProgressUseCase;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
interface DetermineProgressResponseMapper {

    GetApplicationProgressDto toDto(DetermineProgressUseCase.Output output);

    @Mapping(target = "state", source = "bannerState")
    ProgressBannerDto toBannerDto(DetermineProgressUseCase.BannerOutput banner);

    default ch.admin.bazg.prezius.application.api.ui.model.ApplicationStatus toApplicationStatusDto(
            ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus status) {
        if (status == null) {
            return null;
        }
        return ch.admin.bazg.prezius.application.api.ui.model.ApplicationStatus.fromValue(status.name());
    }

    default ProgressBannerDto.StateEnum toBannerStateDto(DetermineProgressUseCase.BannerState state) {
        if (state == null) {
            return null;
        }
        return switch (state) {
            case READY_FOR_USER_ACTION -> ProgressBannerDto.StateEnum.READY_FOR_USER_ACTION;
            case AWAITING_COUNTERPART -> ProgressBannerDto.StateEnum.AWAITING_COUNTERPART_ACTION;
            case REQUIREMENTS_NOT_MET -> ProgressBannerDto.StateEnum.PRECONDITIONS_NOT_MET;
            case SUCCESSFULLY_TERMINATED -> ProgressBannerDto.StateEnum.APPROVED;
            case CANCELED -> ProgressBannerDto.StateEnum.CANCELED;
        };
    }

    default ProgressBannerDto.RequirementsNotMetReasonEnum toRequirementsNotMetReasonDto(
            ch.admin.bazg.prezius.application.domain.domainservice.transition.TransitionGuard.ViolatedReasonType reason) {
        if (reason == null) {
            return null;
        }
        return switch (reason) {
            case MISSING_DOCUMENTS -> ProgressBannerDto.RequirementsNotMetReasonEnum.DOCUMENTS_REQUIRED;
            case INVOICE_NOT_PAID -> ProgressBannerDto.RequirementsNotMetReasonEnum.OUTSTANDING_PAYMENT;
            case AUDIT_PENDING -> ProgressBannerDto.RequirementsNotMetReasonEnum.AUDIT_PENDING;
            default -> null; // Handle other cases like WRONG_ACTOR_TYPE, INVOICE_ALREADY_PAID
        };
    }

    default ch.admin.bazg.prezius.application.api.ui.model.DocumentType toDocumentTypeDto(
            ch.admin.bazg.prezius.common.domain.documents.DocumentType documentType) {
        if (documentType == null) {
            return null;
        }
        return ch.admin.bazg.prezius.application.api.ui.model.DocumentType.fromValue(documentType.name());
    }

    ProgressStepDto toStepDto(DetermineProgressUseCase.StepOutput step);

    default ProgressStepDto.StepStateEnum toStepStateDto(DetermineProgressUseCase.StepState state) {
        if (state == null) {
            return null;
        }
        return switch (state) {
            case COMPLETED -> ProgressStepDto.StepStateEnum.COMPLETED;
            case ACTIVE -> ProgressStepDto.StepStateEnum.ACTIVE;
            case UPCOMING -> ProgressStepDto.StepStateEnum.UPCOMING;
        };
    }
}
