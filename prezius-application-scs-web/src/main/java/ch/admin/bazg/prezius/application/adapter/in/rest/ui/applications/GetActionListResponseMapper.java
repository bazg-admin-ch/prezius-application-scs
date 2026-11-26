package ch.admin.bazg.prezius.application.adapter.in.rest.ui.applications;

import ch.admin.bazg.prezius.application.api.ui.model.GetActionListResponseDto;
import ch.admin.bazg.prezius.application.api.ui.model.StatusChangeActionItemDto;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineAvailableActionsUseCase;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
interface GetActionListResponseMapper {

    @Mapping(target = "statusChangeActions", source = "statusChangeActionItems")
    @Mapping(target = "otherActions", source = "otherActionItems")
    GetActionListResponseDto toDto(DetermineAvailableActionsUseCase.Output output);

    @Mapping(target = "disabledReasonKey", source = "disabledReasonKey")
    StatusChangeActionItemDto toDto(DetermineAvailableActionsUseCase.StatusChangeActionItem item);
}
