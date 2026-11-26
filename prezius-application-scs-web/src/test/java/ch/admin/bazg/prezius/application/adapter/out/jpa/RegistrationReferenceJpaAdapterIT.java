package ch.admin.bazg.prezius.application.adapter.out.jpa;

import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class RegistrationReferenceJpaAdapterIT extends ITBase {

    private final RegistrationReferenceJpaAdapter adapterUnderTest;

    @Test
    void getById_whenRegistrationReferenceExists_thenReturnRegistrationReference() {
        final var existingRegistrationReference = storageHelper.store(RegistrationReferenceGenerator.generate());

        final Optional<RegistrationReference> result = adapterUnderTest.getById(existingRegistrationReference.getRegistrationId());

        assertThat(result).isPresent();
        assertThat(result.get().getRegistrationId()).isEqualTo(existingRegistrationReference.getRegistrationId());
    }

    @Test
    void getById_whenRegistrationReferenceNotExists_thenReturnEmpty() {
        assertThat(adapterUnderTest.getById(UUID.randomUUID())).isEmpty();
    }

    @Test
    void getAllByBusinessPartnerId_whenTwoRegRefsExistForGivenBp_thenReturnThem() {
        final var existingBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var existingRegistrationReference1 = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r.businessPartner(existingBusinessPartner)));
        final var existingRegistrationReference2 = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r.businessPartner(existingBusinessPartner)));
        final var existingRegistrationReferenceForOtherBp = storageHelper.store(RegistrationReferenceGenerator.generate());

        final var result = adapterUnderTest.getAllByBusinessPartnerId(existingBusinessPartner.getId());

        assertThat(result)
                .hasSize(2)
                .map(RegistrationReference::getRegistrationId)
                .containsExactlyInAnyOrder(existingRegistrationReference1.getRegistrationId(), existingRegistrationReference2.getRegistrationId())
                .doesNotContain(existingRegistrationReferenceForOtherBp.getRegistrationId());
    }

    @Test
    void getAllActiveByBusinessPartnerId_whenActiveAndInactiveRegRefsExistForGivenBp_thenReturnOnlyActiveOnes() {
        final var existingBusinessPartner1 = storageHelper.store(BusinessPartnerGenerator.generate());
        final var existingBusinessPartner2 = storageHelper.store(BusinessPartnerGenerator.generate());
        final var existingActiveRegistrationReference1 = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(existingBusinessPartner1)
                .registrationDetailType(LicenceType.INDIVIDUAL_MELTERS_LICENCE)));
        final var existingActiveRegistrationReference2 = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(existingBusinessPartner1)
                .registrationDetailType(MarkType.INDIVIDUAL_MELTERS_MARK)));
        storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(existingBusinessPartner1)
                .registrationDetailType(LicenceType.INDIVIDUAL_MELTERS_LICENCE)
                .active(false)));
        storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(existingBusinessPartner2)
                .registrationDetailType(LicenceType.INDIVIDUAL_MELTERS_LICENCE)));

        final var result = adapterUnderTest.getAllActiveByBusinessPartnerId(existingBusinessPartner1.getId());

        assertThat(result)
                .hasSize(2)
                .map(RegistrationReference::getRegistrationId)
                .containsExactlyInAnyOrder(existingActiveRegistrationReference1.getRegistrationId(), existingActiveRegistrationReference2.getRegistrationId());
    }

    @Test
    void getAllActiveByBusinessPartnerIdAndRegistrationDetailTypes_whenTwoActiveRegRefsExistForGivenBpWithMatchingTypes_thenReturnThem() {
        final var registrationDetailType = LicenceType.INDIVIDUAL_MELTERS_LICENCE;
        final var existingBusinessPartner1 = storageHelper.store(BusinessPartnerGenerator.generate());
        final var existingBusinessPartner2 = storageHelper.store(BusinessPartnerGenerator.generate());
        final var existingRegistrationReference1 = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(existingBusinessPartner1)
                .registrationDetailType(registrationDetailType)));
        final var existingRegistrationReference2 = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(existingBusinessPartner1)
                .registrationDetailType(registrationDetailType)));
        storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(existingBusinessPartner2)
                .registrationDetailType(registrationDetailType)));
        storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(existingBusinessPartner1)
                .registrationDetailType(MarkType.INDIVIDUAL_MELTERS_MARK)));
        storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(existingBusinessPartner1)
                .registrationDetailType(registrationDetailType)
                .active(false)));

        final var result = adapterUnderTest.getAllActiveByBusinessPartnerIdAndRegistrationDetailTypes(existingBusinessPartner1.getId(), registrationDetailType);

        assertThat(result)
                .hasSize(2)
                .map(RegistrationReference::getRegistrationId)
                .containsExactlyInAnyOrder(existingRegistrationReference1.getRegistrationId(), existingRegistrationReference2.getRegistrationId());
    }

    @Test
    void store_whenCalledWithNewRegistrationReference_thenRegistrationReferenceStored() {
        final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());

        final var newRegistrationReference = RegistrationReferenceGenerator.generate(r -> r.businessPartner(storedBusinessPartner));

        final var stored = adapterUnderTest.store(newRegistrationReference);

        final var foundRegistrationReference = registrationReferenceRepository.findById(stored.getRegistrationId()).orElseThrow();
        assertThat(foundRegistrationReference.getRegistrationId()).isEqualTo(stored.getRegistrationId());
        assertThat(foundRegistrationReference.getBusinessPartner().getId()).isEqualTo(storedBusinessPartner.getId());
    }
}
