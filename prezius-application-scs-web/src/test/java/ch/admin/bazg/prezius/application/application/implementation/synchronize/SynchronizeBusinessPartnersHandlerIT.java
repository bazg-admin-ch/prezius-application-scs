package ch.admin.bazg.prezius.application.application.implementation.synchronize;

import ch.admin.bazg.prezius.application.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.application.application.ports.out.external.GetBusinessPartnersRemotePort;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class SynchronizeBusinessPartnersHandlerIT extends ITBase {

    private static final String NEW_ID = "newId";
    private static final String NEW_NAME = "newName";
    private static final String NEW_STREET = "newStreet";
    private static final String NEW_STREET_NUMBER = "newStreetNumber";
    private static final String NEW_ZIP = "newZip";
    private static final String NEW_CITY = "newCity";
    private static final String NEW_COUNTRY = "newCountry";
    private static final String NEW_PHONE_NUMBER = "newPhoneNumber";
    private static final String NEW_EMAIL = "newEmail";
    private static final String NEW_CORRESPONDING_LANG = "de";

    private final SynchronizeBusinessPartnersHandler handlerUnderTest;

    @MockitoBean
    private final GetBusinessPartnersRemotePort getBusinessPartnersRemotePort;

    @Autowired
    private BusinessPartnerRepository businessPartnerRepository;

    @Test
    void synchronizeOne_whenBusinessPartnerExists_thenUpdateData() {
        final BusinessPartner businessPartnerBefore = storeBusinessPartner();
        createDatahubBusinessPartner(businessPartnerBefore.getId());

        handlerUnderTest.synchronizeOne(businessPartnerBefore.getId());

        final Optional<BusinessPartner> businessPartnerAfter = this.businessPartnerRepository.findById(businessPartnerBefore.getId());
        assertThat(businessPartnerAfter).isPresent();
        assertThat(businessPartnerAfter.get().getId()).isEqualTo(businessPartnerBefore.getId());
        assertThat(businessPartnerAfter.get().getName()).isEqualTo(NEW_NAME);
        assertThat(businessPartnerAfter.get().getAddressStreet()).isEqualTo(NEW_STREET);
        assertThat(businessPartnerAfter.get().getAddressNumber()).isEqualTo(NEW_STREET_NUMBER);
        assertThat(businessPartnerAfter.get().getAddressZipCode()).isEqualTo(NEW_ZIP);
        assertThat(businessPartnerAfter.get().getAddressCity()).isEqualTo(NEW_CITY);
        assertThat(businessPartnerAfter.get().getAddressCountry()).isEqualTo(NEW_COUNTRY);
        assertThat(businessPartnerAfter.get().getPhoneNumber()).isEqualTo(NEW_PHONE_NUMBER);
        assertThat(businessPartnerAfter.get().getEmail()).isEqualTo(NEW_EMAIL);
    }

    @Test
    void synchronizeOne_whenBusinessPartnerNotExists_thenCreateData() {
        createDatahubBusinessPartner(NEW_ID);

        handlerUnderTest.synchronizeOne(NEW_ID);

        final Optional<BusinessPartner> businessPartnerAfter = this.businessPartnerRepository.findById(NEW_ID);
        assertThat(businessPartnerAfter).isPresent();
        assertThat(businessPartnerAfter.get().getId()).isEqualTo(NEW_ID);
        assertThat(businessPartnerAfter.get().getName()).isEqualTo(NEW_NAME);
        assertThat(businessPartnerAfter.get().getAddressStreet()).isEqualTo(NEW_STREET);
        assertThat(businessPartnerAfter.get().getAddressNumber()).isEqualTo(NEW_STREET_NUMBER);
        assertThat(businessPartnerAfter.get().getAddressZipCode()).isEqualTo(NEW_ZIP);
        assertThat(businessPartnerAfter.get().getAddressCity()).isEqualTo(NEW_CITY);
        assertThat(businessPartnerAfter.get().getAddressCountry()).isEqualTo(NEW_COUNTRY);
        assertThat(businessPartnerAfter.get().getPhoneNumber()).isEqualTo(NEW_PHONE_NUMBER);
        assertThat(businessPartnerAfter.get().getEmail()).isEqualTo(NEW_EMAIL);
    }

    @Test
    void synchronizeAll_whenBusinessPartnerExists_thenUpdateData() {
        final BusinessPartner businessPartnerBefore = storeBusinessPartner();
        createDatahubBusinessPartner(businessPartnerBefore.getId());

        handlerUnderTest.synchronizeAll();

        final Optional<BusinessPartner> businessPartnerAfter = this.businessPartnerRepository.findById(businessPartnerBefore.getId());
        assertThat(businessPartnerAfter).isPresent();
        assertThat(businessPartnerAfter.get().getId()).isEqualTo(businessPartnerBefore.getId());
        assertThat(businessPartnerAfter.get().getName()).isEqualTo(NEW_NAME);
        assertThat(businessPartnerAfter.get().getAddressStreet()).isEqualTo(NEW_STREET);
        assertThat(businessPartnerAfter.get().getAddressNumber()).isEqualTo(NEW_STREET_NUMBER);
        assertThat(businessPartnerAfter.get().getAddressZipCode()).isEqualTo(NEW_ZIP);
        assertThat(businessPartnerAfter.get().getAddressCity()).isEqualTo(NEW_CITY);
        assertThat(businessPartnerAfter.get().getAddressCountry()).isEqualTo(NEW_COUNTRY);
        assertThat(businessPartnerAfter.get().getPhoneNumber()).isEqualTo(NEW_PHONE_NUMBER);
        assertThat(businessPartnerAfter.get().getEmail()).isEqualTo(NEW_EMAIL);
    }

    @Test
    void synchronizeAll_whenBusinessPartnerNotExists_thenCreateData() {
        createDatahubBusinessPartner(NEW_ID);

        handlerUnderTest.synchronizeAll();

        final Optional<BusinessPartner> businessPartner = this.businessPartnerRepository.findById(NEW_ID);
        assertThat(businessPartner).isPresent();
        assertThat(businessPartner.get().getId()).isEqualTo(NEW_ID);
        assertThat(businessPartner.get().getName()).isEqualTo(NEW_NAME);
    }

    private BusinessPartner storeBusinessPartner() {
        return businessPartnerRepository.save(BusinessPartnerGenerator.generate());
    }

    private void createDatahubBusinessPartner(final String id) {
        final var businessPartner = BusinessPartner.createNew(id, NEW_NAME, NEW_STREET, NEW_STREET_NUMBER, NEW_ZIP,
                                                              NEW_CITY, NEW_COUNTRY, NEW_PHONE_NUMBER, NEW_EMAIL, NEW_CORRESPONDING_LANG);
        when(this.getBusinessPartnersRemotePort.getById(id)).thenReturn(Optional.of(businessPartner));
        when(this.getBusinessPartnersRemotePort.getAll()).thenReturn(List.of(businessPartner));
    }
}
