package ch.admin.bazg.prezius.application.adapter.in.rest.ui.registrations;

import ch.admin.bazg.prezius.application.api.ui.model.RegistrationDetailType;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
interface RegistrationDetailTypeMapper {

    static ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType toDomain(RegistrationDetailType detailType) {
        if (detailType == null) {
            return null;
        }
        return ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType.fromName(detailType.getValue());
    }

    static RegistrationDetailType toUiApi(ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType domainType) {
        if (domainType == null) {
            return null;
        }
        return RegistrationDetailType.fromValue(domainType.getName());
    }

}
