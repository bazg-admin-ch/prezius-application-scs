package ch.admin.bazg.prezius.application.adapter.in.rest.ui.markattributes;

import ch.admin.bazg.prezius.application.api.ui.model.TranslatedItemDto;
import ch.admin.bazg.prezius.application.domain.valueobject.TranslatedMarkAttribute;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
interface MarkAttributesResponseMapper {

    TranslatedItemDto toDto(TranslatedMarkAttribute attribute);

    List<TranslatedItemDto> toDtoList(List<TranslatedMarkAttribute> attributes);
}
