package ch.admin.bazg.prezius.application.application.services;

import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.InvalidMarkImageSourceException;
import ch.admin.bazg.prezius.application.domain.exception.RegistrationReferenceNotFoundException;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class MarkImageSourceValidationServiceIT extends ITBase {

    private final MarkImageSourceValidationService serviceUnderTest;

    @Test
    void given_validMarkImageSource_when_validateAndResolve_then_returnRegistrationReference() {
        final var businessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var markImageSource = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(businessPartner)
                .registrationDetailType(MarkType.RESPONSIBILITY_MARK)));
        final var businessPartnerRegistrations = List.of(markImageSource);

        final var result = serviceUnderTest.validateAndResolve(
                LicenceType.INDIVIDUAL_MELTERS_LICENCE,
                markImageSource.getRegistrationId(),
                MarkImageSourceType.FROM_EXISTING_REGISTRATION,
                businessPartner.getId(),
                businessPartnerRegistrations);

        assertThat(result.getRegistrationId()).isEqualTo(markImageSource.getRegistrationId());
    }

    @Test
    void given_nullMarkImageSource_when_validateAndResolve_then_returnNull() {
        final var businessPartner = storageHelper.store(BusinessPartnerGenerator.generate());

        final var result = serviceUnderTest.validateAndResolve(
                LicenceType.INDIVIDUAL_MELTERS_LICENCE,
                null,
                MarkImageSourceType.UPLOAD,
                businessPartner.getId(),
                List.of());

        assertThat(result).isNull();
    }

    @Test
    void given_detailTypeNotAllowingFromExistingRegistration_when_validateAndResolve_then_throwInvalidMarkImageSourceException() {
        final var businessPartner = storageHelper.store(BusinessPartnerGenerator.generate());

        assertThrows(InvalidMarkImageSourceException.class, () ->
                serviceUnderTest.validateAndResolve(
                        MarkType.RESPONSIBILITY_MARK,
                        UUID.randomUUID(),
                        MarkImageSourceType.FROM_EXISTING_REGISTRATION,
                        businessPartner.getId(),
                        List.of()));
    }

    @Test
    void given_uploadTypeWithNonNullRegistrationId_when_validateAndResolve_then_throwInvalidMarkImageSourceException() {
        final var businessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var markImageSource = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r.businessPartner(businessPartner)));

        assertThrows(InvalidMarkImageSourceException.class, () ->
                serviceUnderTest.validateAndResolve(
                        LicenceType.INDIVIDUAL_MELTERS_LICENCE,
                        markImageSource.getRegistrationId(),
                        MarkImageSourceType.UPLOAD,
                        businessPartner.getId(),
                        List.of(markImageSource)));
    }

    @Test
    void given_nonExistentRegistrationReference_when_validateAndResolve_then_throwRegistrationReferenceNotFoundException() {
        final var businessPartner = storageHelper.store(BusinessPartnerGenerator.generate());

        assertThrows(RegistrationReferenceNotFoundException.class, () ->
                serviceUnderTest.validateAndResolve(
                        LicenceType.INDIVIDUAL_MELTERS_LICENCE,
                        UUID.randomUUID(),
                        MarkImageSourceType.FROM_EXISTING_REGISTRATION,
                        businessPartner.getId(),
                        List.of()));
    }

    @Test
    void given_registrationBelongingToDifferentBusinessPartner_when_validateAndResolve_then_throwInvalidMarkImageSourceException() {
        final var applicationBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var otherBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var markImageSource = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(otherBusinessPartner)
                .registrationDetailType(MarkType.RESPONSIBILITY_MARK)));

        assertThrows(InvalidMarkImageSourceException.class, () ->
                serviceUnderTest.validateAndResolve(
                        LicenceType.INDIVIDUAL_MELTERS_LICENCE,
                        markImageSource.getRegistrationId(),
                        MarkImageSourceType.FROM_EXISTING_REGISTRATION,
                        applicationBusinessPartner.getId(),
                        List.of(markImageSource)));
    }

    @Test
    void given_inactiveRegistrationReference_when_validateAndResolve_then_throwInvalidMarkImageSourceException() {
        final var businessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var inactiveMarkImageSource = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(businessPartner)
                .registrationDetailType(MarkType.RESPONSIBILITY_MARK)
                .active(false)));

        assertThrows(InvalidMarkImageSourceException.class, () ->
                serviceUnderTest.validateAndResolve(
                        LicenceType.INDIVIDUAL_MELTERS_LICENCE,
                        inactiveMarkImageSource.getRegistrationId(),
                        MarkImageSourceType.FROM_EXISTING_REGISTRATION,
                        businessPartner.getId(),
                        List.of(inactiveMarkImageSource)));
    }

    @Test
    void given_sourceRegistrationTypeNotResponsibilityMark_when_validateAndResolve_then_throwInvalidMarkImageSourceException() {
        final var businessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var markImageSource = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(businessPartner)
                .registrationDetailType(MarkType.INDIVIDUAL_MELTERS_MARK)));

        assertThrows(InvalidMarkImageSourceException.class, () ->
                serviceUnderTest.validateAndResolve(
                        LicenceType.INDIVIDUAL_MELTERS_LICENCE,
                        markImageSource.getRegistrationId(),
                        MarkImageSourceType.FROM_EXISTING_REGISTRATION,
                        businessPartner.getId(),
                        List.of(markImageSource)));
    }

    @Test
    void given_sourceRegistrationAlreadyUsedAsMarkImageSource_when_validateAndResolve_then_throwInvalidMarkImageSourceException() {
        final var businessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var markImageSource = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(businessPartner)
                .registrationDetailType(MarkType.RESPONSIBILITY_MARK)));
        final var existingRegistrationUsingMarkImageSource = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(businessPartner)
                .registrationDetailType(MarkType.INDIVIDUAL_MELTERS_MARK)
                .markImageSourceRegistration(markImageSource)));
        final var businessPartnerRegistrations = List.of(markImageSource, existingRegistrationUsingMarkImageSource);

        assertThrows(InvalidMarkImageSourceException.class, () ->
                serviceUnderTest.validateAndResolve(
                        LicenceType.INDIVIDUAL_MELTERS_LICENCE,
                        markImageSource.getRegistrationId(),
                        MarkImageSourceType.FROM_EXISTING_REGISTRATION,
                        businessPartner.getId(),
                        businessPartnerRegistrations));
    }
}

