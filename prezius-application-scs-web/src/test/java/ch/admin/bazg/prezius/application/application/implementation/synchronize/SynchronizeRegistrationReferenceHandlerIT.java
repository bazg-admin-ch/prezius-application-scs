package ch.admin.bazg.prezius.application.application.implementation.synchronize;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.SynchronizeRegistrationReferenceUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.external.GetExternalRegistrationReferencePort;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class SynchronizeRegistrationReferenceHandlerIT extends ITBase {

    @MockitoBean
    private GetExternalRegistrationReferencePort getExternalRegistrationReferencePort;

    private final SynchronizeRegistrationReferenceHandler handlerUnderTest;

    @Nested
    class CreateNewRegistration {
        @Test
        void whenRegistrationReferenceDoesNotExist_thenCreateNew() {
            final var registrationId = UUID.randomUUID();
            final var businessId = "B-1234";
            final var businessPartnerId = "2632563";
            final var licenceType = LicenceType.ASSAYER_LICENCE;
            final var appliedOn = LocalDate.of(2025, 9, 2);
            final var registeredOn = LocalDate.of(2025, 9, 11);
            final var expiresOn = LocalDate.of(2030, 9, 2);
            final var markImageSourceRegistration = RegistrationReferenceGenerator.generate();
            storageHelper.store(markImageSourceRegistration);
            storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId)));
            when(getExternalRegistrationReferencePort.getById(registrationId)).thenReturn(new GetExternalRegistrationReferencePort.Output(
                    registrationId, businessId,
                    businessPartnerId, licenceType,
                    true, appliedOn,
                    registeredOn, expiresOn, markImageSourceRegistration.getRegistrationId()
            ));

            handlerUnderTest.process(inputWithRegistrationId(registrationId));

            final var foundRegistrationReference = registrationReferenceRepository.findById(registrationId).orElseThrow();
            assertThat(foundRegistrationReference.getRegistrationId()).isEqualTo(registrationId);
            assertThat(foundRegistrationReference.isActive()).isTrue();
            assertThat(foundRegistrationReference.getBusinessId()).isEqualTo(businessId);
            assertThat(foundRegistrationReference.getRegistrationDetailType()).isEqualTo(licenceType);
            assertThat(foundRegistrationReference.getAppliedOn()).isEqualTo(appliedOn);
            assertThat(foundRegistrationReference.getRegisteredOn()).isEqualTo(registeredOn);
            assertThat(foundRegistrationReference.getExpiresOn()).isEqualTo(expiresOn);
            assertThat(foundRegistrationReference.getBusinessPartner().getId()).isEqualTo(businessPartnerId);
            assertThat(foundRegistrationReference.getMarkImageSourceRegistration().getRegistrationId()).isEqualTo(markImageSourceRegistration.getRegistrationId());
        }

        @Test
        void whenRegistrationReferenceDoesNotExistAndExternalPortReturnNullValues_thenCreateNewWithoutThem() {
            final var registrationId = UUID.randomUUID();
            final var businessPartnerId = "2632563";
            storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId)));
            when(getExternalRegistrationReferencePort.getById(registrationId)).thenReturn(new GetExternalRegistrationReferencePort.Output(
                    registrationId, "B-1234",
                    businessPartnerId, LicenceType.ASSAYER_LICENCE,
                    true, null,
                    null, null, null
            ));

            handlerUnderTest.process(inputWithRegistrationId(registrationId));

            final var foundRegistrationReference = registrationReferenceRepository.findById(registrationId).orElseThrow();
            assertThat(foundRegistrationReference.getRegistrationId()).isEqualTo(registrationId);
            assertThat(foundRegistrationReference.isActive()).isTrue();
            assertThat(foundRegistrationReference.getAppliedOn()).isNull();
            assertThat(foundRegistrationReference.getRegisteredOn()).isNull();
            assertThat(foundRegistrationReference.getExpiresOn()).isNull();
            assertThat(foundRegistrationReference.getBusinessPartner().getId()).isEqualTo(businessPartnerId);
            assertThat(foundRegistrationReference.getMarkImageSourceRegistration()).isNull();
        }

        @Test
        void whenReferencedBusinessPartnerDoesNotExist_thenThrowException() {
            final var registrationId = UUID.randomUUID();
            when(getExternalRegistrationReferencePort.getById(registrationId)).thenReturn(new GetExternalRegistrationReferencePort.Output(
                    registrationId, "5463",
                    "2632563", MarkType.ASSAYERS_MARK,
                    true, LocalDate.now(),
                    LocalDate.now(), LocalDate.now(), null
            ));
            final var input = inputWithRegistrationId(registrationId);

            assertThrows(BusinessPartnerNotFoundForRegistrationException.class, () -> handlerUnderTest.process(input));
        }

        @Test
        void whenNewRegistrationReferenceCreatedWithPrimaryApplicationLink_thenSubjectRegistrationIdSet() {
            final var registrationId = UUID.randomUUID();
            final var businessPartnerId = "2632563";
            final var businessPartner = BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId));
            storageHelper.store(businessPartner);
            final var application = storageHelper.store(ApplicationGenerator.generateWithBusinessPartner(
                    businessPartner, a -> a.status(ApplicationStatus.APPROVED)));
            when(getExternalRegistrationReferencePort.getById(registrationId)).thenReturn(new GetExternalRegistrationReferencePort.Output(
                    registrationId, "B-1234",
                    businessPartnerId, LicenceType.ASSAYER_LICENCE,
                    true, LocalDate.now(),
                    LocalDate.now(), LocalDate.now().plusYears(5), null
            ));

            handlerUnderTest.process(SynchronizeRegistrationReferenceUseCase.Input.builder()
                                                                                  .registrationId(registrationId)
                                                                                  .createdByApplicationId(application.getId())
                                                                                  .isPrimaryRegistration(true)
                                                                                  .build());

            final var updatedApplication = applicationRepository.findById(application.getId()).orElseThrow();
            assertThat(updatedApplication.getSubjectRegistrationId()).isEqualTo(registrationId);
        }

        @Test
        void whenNewRegistrationReferenceCreatedWithApplicationLinkButNotPrimary_thenSubjectRegistrationIdNotSet() {
            final var registrationId = UUID.randomUUID();
            final var businessPartnerId = "2632563";
            final var businessPartner = BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId));
            storageHelper.store(businessPartner);
            final var application = storageHelper.store(ApplicationGenerator.generateWithBusinessPartner(
                    businessPartner, a -> a.status(ApplicationStatus.APPROVED)));
            when(getExternalRegistrationReferencePort.getById(registrationId)).thenReturn(new GetExternalRegistrationReferencePort.Output(
                    registrationId, "B-1234",
                    businessPartnerId, LicenceType.ASSAYER_LICENCE,
                    true, LocalDate.now(),
                    LocalDate.now(), LocalDate.now().plusYears(5), null
            ));

            handlerUnderTest.process(SynchronizeRegistrationReferenceUseCase.Input.builder()
                                                                                  .registrationId(registrationId)
                                                                                  .createdByApplicationId(application.getId())
                                                                                  .isPrimaryRegistration(false)
                                                                                  .build());

            final var updatedApplication = applicationRepository.findById(application.getId()).orElseThrow();
            assertThat(updatedApplication.getSubjectRegistrationId()).isNull();
        }

        @Test
        void whenRegistrationReferenceAlreadyExistsWithPrimaryApplicationLink_thenSubjectRegistrationIdNotSet() {
            final var registrationId = UUID.randomUUID();
            final var businessPartnerId = "2632563";
            final var businessPartner = BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId));
            storageHelper.store(businessPartner);
            storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                    .businessPartner(businessPartner)
                    .registrationId(registrationId)));
            final var application = storageHelper.store(ApplicationGenerator.generateWithBusinessPartner(
                    businessPartner, a -> a.status(ApplicationStatus.APPROVED)));
            when(getExternalRegistrationReferencePort.getById(registrationId)).thenReturn(new GetExternalRegistrationReferencePort.Output(
                    registrationId, "B-1234",
                    businessPartnerId, LicenceType.ASSAYER_LICENCE,
                    true, LocalDate.now(),
                    LocalDate.now(), LocalDate.now().plusYears(5), null
            ));

            handlerUnderTest.process(SynchronizeRegistrationReferenceUseCase.Input.builder()
                                                                                  .registrationId(registrationId)
                                                                                  .createdByApplicationId(application.getId())
                                                                                  .isPrimaryRegistration(true)
                                                                                  .build());

            final var updatedApplication = applicationRepository.findById(application.getId()).orElseThrow();
            assertThat(updatedApplication.getSubjectRegistrationId()).isNull();
        }
    }

    @Nested
    class UpdateExistingRegistration {
        @Test
        void whenRegistrationReferenceAlreadyExists_thenUpdate() {
            final var registrationId = UUID.randomUUID();
            final var businessPartnerId = "2632563";
            final var expiresOn = LocalDate.of(2030, 9, 2);
            storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                    .businessPartner(BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId)))
                    .active(true)
                    .registrationId(registrationId)));
            final var markImageSourceRegistration = RegistrationReferenceGenerator.generate();
            storageHelper.store(markImageSourceRegistration);
            when(getExternalRegistrationReferencePort.getById(registrationId)).thenReturn(new GetExternalRegistrationReferencePort.Output(
                    registrationId, "jffspjp",
                    businessPartnerId, LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING,
                    false, LocalDate.now(),
                    LocalDate.now(), expiresOn, markImageSourceRegistration.getRegistrationId()
            ));

            handlerUnderTest.process(inputWithRegistrationId(registrationId));

            assertThat(registrationReferenceRepository.count()).isEqualTo(2);
            final var foundRegistrationReference = registrationReferenceRepository.findById(registrationId).orElseThrow();
            assertThat(foundRegistrationReference.getExpiresOn()).isEqualTo(expiresOn);
            assertThat(foundRegistrationReference.isActive()).isFalse();
            assertThat(foundRegistrationReference.getBusinessPartner().getId()).isEqualTo(businessPartnerId);
            assertThat(foundRegistrationReference.getMarkImageSourceRegistration().getRegistrationId()).isEqualTo(markImageSourceRegistration.getRegistrationId());
        }
    }

    private static SynchronizeRegistrationReferenceUseCase.Input inputWithRegistrationId(final UUID registrationId) {
        return SynchronizeRegistrationReferenceUseCase.Input.builder()
                .registrationId(registrationId)
                .build();
    }
}