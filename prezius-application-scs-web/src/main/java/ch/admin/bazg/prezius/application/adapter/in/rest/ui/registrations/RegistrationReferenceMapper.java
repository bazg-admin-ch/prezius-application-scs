package ch.admin.bazg.prezius.application.adapter.in.rest.ui.registrations;

import ch.admin.bazg.prezius.application.api.ui.model.RegistrationReferenceDto;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
interface RegistrationReferenceMapper {

    @Mapping(target = "registrationDetailType", source = "registrationDetailType")
    RegistrationReferenceDto toDto(RegistrationReference registrationReference);

    default ch.admin.bazg.prezius.application.api.ui.model.RegistrationDetailType map(RegistrationDetailType domainType) {
        return RegistrationDetailTypeMapper.toUiApi(domainType);
    }
}
