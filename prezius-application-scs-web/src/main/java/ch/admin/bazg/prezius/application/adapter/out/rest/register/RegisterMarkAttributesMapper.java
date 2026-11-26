package ch.admin.bazg.prezius.application.adapter.out.rest.register;

import ch.admin.bazg.prezius.application.domain.valueobject.TranslatedMarkAttribute;
import ch.admin.bazg.prezius.register.publicapi.client.model.TranslatedItemDto;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
interface RegisterMarkAttributesMapper {

    TranslatedMarkAttribute toAttribute(TranslatedItemDto item);

    List<TranslatedMarkAttribute> toAttributes(List<TranslatedItemDto> items);
}
