package ch.admin.bazg.prezius.application.adapter.in.rest.ui.applications;

import ch.admin.bazg.prezius.application.adapter.in.rest.ui.BusinessPartnerMapper;
import ch.admin.bazg.prezius.application.api.ui.model.ApplicationDetailsDto;
import ch.admin.bazg.prezius.application.application.ports.in.query.GetApplicationForUserQuery;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import ch.admin.bazg.prezius.application.domain.persisted.ApplicationStatusHistory;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;

import java.net.URI;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Mapper(componentModel = "spring", uses = {BusinessPartnerMapper.class, RequiredDocumentMapper.class})
interface GetApplicationDetailsResponseMapper {

    @Mapping(target = "status", source = "application.status")
    @Mapping(target = "auditStatus", source = "application.auditStatus")
    @Mapping(target = "applicationType", source = "application.applicationType")
    @Mapping(target = "submittedAt", source = "application.applicationStatusHistory", qualifiedByName = "toSubmittedAt")
    @Mapping(target = "registrationDetailType", source = "application.registrationDetailType", qualifiedByName = "toRegistrationDetailTypeDto")
    @Mapping(target = "businessPartner", source = "application.businessPartner")
    @Mapping(target = "businessId", source = "application.businessId")
    @Mapping(target = "requiredDocuments", source = "requiredDocuments")
    @Mapping(target = "invoiceDocumentLink", source = "application.invoiceDocumentLink")
    @Mapping(target = "businessActivity", source = "application.businessActivity")
    @Mapping(target = "businessActivityTypes", source = "application.businessActivityTypes", qualifiedByName = "mapBusinessActivityTypes")
    @Mapping(target = "markImageSource", source = "application.markImageSourceType")
    @Mapping(target = "markImageSourceRegistrationId", source = "application.markImageSourceRegistration.registrationId")
    @Mapping(target = "subjectRegistrationId", source = "application.subjectRegistrationId")
    ApplicationDetailsDto toDto(GetApplicationForUserQuery.Output output);

    @Named("mapBusinessActivityTypes")
    static List<ch.admin.bazg.prezius.application.api.ui.model.BusinessActivityType> mapBusinessActivityTypes(
            final List<ch.admin.bazg.prezius.application.domain.valueobject.BusinessActivityType> types) {
        if (types == null) {
            return List.of();
        }
        return types.stream()
                    .map(t -> ch.admin.bazg.prezius.application.api.ui.model.BusinessActivityType.fromValue(t.name()))
                    .toList();
    }

    @Named("toLocalDate")
    static LocalDate toLocalDate(java.time.Instant instant) {
        return instant == null ? null : instant.atZone(java.time.ZoneId.systemDefault()).toLocalDate();
    }

    @Named("toSubmittedAt")
    static LocalDate toSubmittedAt(final List<ApplicationStatusHistory> history) {
        if (history == null) {
            return null;
        }
        return history.stream()
                      .filter(h -> h.getStatus() == ApplicationStatus.SUBMITTED)
                      .findFirst()
                      .map(h -> h.getChangedAt().atZone(ZoneId.systemDefault()).toLocalDate())
                      .orElse(null);
    }

    @Named("toRegistrationDetailTypeDto")
    static ch.admin.bazg.prezius.application.api.ui.model.RegistrationDetailType toRegistrationDetailTypeDto(final RegistrationDetailType detailType) {
        if (detailType == null) {
            return null;
        }
        return ch.admin.bazg.prezius.application.api.ui.model.RegistrationDetailType.fromValue(detailType.getName());
    }

    default UUID map(final RegistrationReference registrationReference) {
        if (registrationReference == null) {
            return null;
        }
        return registrationReference.getRegistrationId();
    }

    default URI map(final String value) {
        if (value == null) {
            return null;
        }
        return URI.create(value);
    }

}
