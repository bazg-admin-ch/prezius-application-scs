package ch.admin.bazg.prezius.application.adapter.in.rest.ui.lifecylce;

import ch.admin.bazg.prezius.application.api.ui.model.ApproveApplicationRequestDto;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.ApproveApplicationUseCase;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;
import java.util.UUID;

@Mapper(componentModel = "spring")
interface ApproveApplicationRequestMapper {

    @Mapping(target = "charactersCombination", source = "attributes.charactersCombination")
    @Mapping(target = "numbersCombination", source = "attributes.numbersCombination")
    @Mapping(target = "markFrameIds", source = "attributes.markFrameIds")
    @Mapping(target = "markDescriptorIds", source = "attributes.markDescriptorIds")
    ApproveApplicationUseCase.Input toInput(UUID applicationId, List<RegistrationType> allowedTypes, ApproveApplicationRequestDto attributes);
}
