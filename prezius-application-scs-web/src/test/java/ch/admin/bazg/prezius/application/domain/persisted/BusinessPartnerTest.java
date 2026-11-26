package ch.admin.bazg.prezius.application.domain.persisted;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BusinessPartnerTest {

    @Test
    void createNew_whenCalled_thenObjectIsCreated() {
        final var id = "1234";
        final var name = "Rolex";
        final var addressStreet = "Rue de la Rochette";
        final var addressStreetNumber = "5b";
        final var addressZipCode = "1234";
        final var addressCity = "Rochefort";
        final var addressCountry = "CH";
        final var phoneNumber = "0123456789";
        final var email = "office@rolex.ch";
        final var correspondenceLanguage = "DE";

        final var created = BusinessPartner.createNew(
                id,
                name, addressStreet, addressStreetNumber,
                addressZipCode, addressCity,
                addressCountry, phoneNumber,
                email, correspondenceLanguage);

        assertThat(created.getId()).isEqualTo(id);
        assertThat(created.getName()).isEqualTo(name);
        assertThat(created.getAddressStreet()).isEqualTo(addressStreet);
        assertThat(created.getAddressNumber()).isEqualTo(addressStreetNumber);
        assertThat(created.getAddressZipCode()).isEqualTo(addressZipCode);
        assertThat(created.getAddressCity()).isEqualTo(addressCity);
        assertThat(created.getAddressCountry()).isEqualTo(addressCountry);
        assertThat(created.getPhoneNumber()).isEqualTo(phoneNumber);
        assertThat(created.getEmail()).isEqualTo(email);
        assertThat(created.getCorrespondenceLanguage()).isEqualTo(correspondenceLanguage);
    }

}
