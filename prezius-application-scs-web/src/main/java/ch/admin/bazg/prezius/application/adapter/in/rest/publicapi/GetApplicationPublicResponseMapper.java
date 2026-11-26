package ch.admin.bazg.prezius.application.adapter.in.rest.publicapi;

import ch.admin.bazg.prezius.application.application.ports.in.query.GetApplicationForPublicQuery;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.application.publicapi.model.ApplicationStatus;
import ch.admin.bazg.prezius.application.publicapi.model.ApplicationType;
import ch.admin.bazg.prezius.application.publicapi.model.RegistrationApplicationDto;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ValueMapping;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import static ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus.CANCELLED;

@Mapper(componentModel = "spring")
interface GetApplicationPublicResponseMapper {

    @Mapping(target = "businessPartnerId", source = "application.businessPartner.id")
    @Mapping(target = "registrationDetailType", source = "application.registrationDetailType", qualifiedByName = "toRegistrationDetailTypeDto")
    @Mapping(target = "status", source = "application.status")
    @Mapping(target = "applicationType", source = "application.applicationType")
    @Mapping(target = "submittedAt", source = "application.createdAt")
    @Mapping(target = "markImageSourceRegistrationId", source = "application.markImageSourceRegistration.registrationId")
    @Mapping(target = "subjectRegistrationId", source = "application.subjectRegistrationId")
    @Mapping(target = "requiredRegistrationId", source = "application.requiredRegistrationId")
    @Mapping(target = "auditPending", source = "application", qualifiedByName = "isAuditPending")
    @Mapping(target = "businessId", source = "application.businessId")
    @Mapping(target = "subjectRegistrationExpiresOn", source = "subjectRegistrationExpiresOn")
    @Mapping(target = "charactersCombination", source = "application.markAttributes.charactersCombination")
    @Mapping(target = "numbersCombination", source = "application.markAttributes.numbersCombination")
    @Mapping(target = "markFrameIds", source = "application.markAttributes.markFrameIds")
    @Mapping(target = "markDescriptorIds", source = "application.markAttributes.markDescriptorIds")
    RegistrationApplicationDto toDto(GetApplicationForPublicQuery.Output output);

    @ValueMapping(source = "CANCELLED", target = "CANCELED")
    ApplicationStatus toApplicationStatusDto(ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus status);

    ApplicationType toApplicationTypeDto(ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType applicationType);

    @Named("isAuditPending")
    static boolean isAuditPending(final Application application) {
        return application != null
                && application.getStatus() != CANCELLED
                && application.getAuditStatus() == AuditStatus.PENDING;
    }

    @Named("toRegistrationDetailTypeDto")
    static ch.admin.bazg.prezius.application.publicapi.model.RegistrationDetailType toRegistrationDetailTypeDto(final RegistrationDetailType detailType) {
        if (detailType == null) {
            return null;
        }
        return ch.admin.bazg.prezius.application.publicapi.model.RegistrationDetailType.fromValue(detailType.getName());
    }

    default LocalDate toLocalDate(Instant instant) {
        if (instant == null) {
            return null;
        }
        return instant.atZone(ZoneId.systemDefault()).toLocalDate();
    }
}
