package ch.admin.bazg.prezius.application.adapter.in.rest.ui.registrations;

import ch.admin.bazg.prezius.application.api.ui.model.GetAvailableMarkImageSourceRegistrations200Response;
import ch.admin.bazg.prezius.application.api.ui.model.GetAvailableMarkImageSourceRegistrations200ResponseRegistrationsInner;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineAvailableMarkImageSourceRegistrationUseCase;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
interface GetAvailableMarkImageSourceRegistrationResponseMapper {

    @Mapping(target = "registrations", source = "registrations")
    GetAvailableMarkImageSourceRegistrations200Response toDto(DetermineAvailableMarkImageSourceRegistrationUseCase.Output output);

    @Mapping(target = "id", source = "registrationId")
    @Mapping(target = "businessId", source = "businessId")
    GetAvailableMarkImageSourceRegistrations200ResponseRegistrationsInner toRegistrationDto(final RegistrationReference registrationReference);

    static ch.admin.bazg.prezius.application.api.ui.model.RegistrationDetailType toRegistrationDetailTypeDto(final RegistrationDetailType detailType) {
        if (detailType == null) {
            return null;
        }
        return ch.admin.bazg.prezius.application.api.ui.model.RegistrationDetailType.fromValue(detailType.getName());
    }

}
