package ch.admin.bazg.prezius.application.adapter.in.rest.ui.applications;

import ch.admin.bazg.prezius.application.api.ui.model.ApplicationListItemDto;
import ch.admin.bazg.prezius.application.api.ui.model.GetApplicationsPageResponseDto;
import ch.admin.bazg.prezius.application.api.ui.model.RegistrationDetailType;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Mapper(componentModel = "spring")
interface ApplicationsPageMapper {

    @Mapping(target = "content", source = "content")
    @Mapping(target = "pageNumber", source = "number")
    @Mapping(target = "pageSize", source = "size")
    @Mapping(target = "totalElements", source = "totalElements")
    @Mapping(target = "totalPages", source = "totalPages")
    GetApplicationsPageResponseDto toDto(Page<Application> page);

    @Mapping(target = "submittedAt", source = "createdAt")
    @Mapping(target = "businessPartnerId", source = "businessPartner.id")
    @Mapping(target = "businessPartnerName", source = "businessPartner.name")
    @Mapping(target = "businessId", source = "businessId")
    ApplicationListItemDto toDto(Application application);

    default LocalDate toLocalDate(final Instant instant) {
        return instant == null ? null : instant.atZone(ZoneId.systemDefault()).toLocalDate();
    }

    default RegistrationDetailType toUiApiRegistrationDetailType(final ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType domainType) {
        if (domainType == null) {
            return null;
        }
        return RegistrationDetailType.fromValue(domainType.getName());
    }

    List<ApplicationListItemDto> mapContent(List<Application> applications);
}
