package ch.admin.bazg.prezius.application.adapter.in.rest.ui;

import ch.admin.bazg.prezius.application.api.ui.model.BusinessPartnerDto;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface BusinessPartnerMapper {
    @Mapping(target = "zipCode", source = "addressZipCode")
    @Mapping(target = "city", source = "addressCity")
    BusinessPartnerDto toDto(BusinessPartner businessPartner);

    List<BusinessPartnerDto> toDtoList(List<BusinessPartner> businessPartners);
}
