package ch.admin.bazg.prezius.application.adapter.in.rest.ui.registrations;

import ch.admin.bazg.prezius.application.api.ui.model.RegistrationReferenceDto;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.UUID;

import static ch.admin.bazg.prezius.application.common.mocks.MockProfiles.TEST;
import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles(TEST)
@SpringBootTest(classes = {RegistrationReferenceMapperImpl.class})
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class RegistrationReferenceMapperTest {

    private final RegistrationReferenceMapper mapperUnderTest;

    @Test
    void toDto_whenMarkType_thenMapCorrectly() {
        final var registrationId = UUID.randomUUID();
        final var businessId = "260101-PMAP-00-123456";
        final var registrationReference = RegistrationReference.createNew(
                registrationId, businessId, MarkType.RESPONSIBILITY_MARK,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 15),
                LocalDate.of(2035, 1, 15), true,
                null, null);

        final RegistrationReferenceDto result = mapperUnderTest.toDto(registrationReference);

        assertThat(result.getRegistrationId()).isEqualTo(registrationId);
        assertThat(result.getBusinessId()).isEqualTo(businessId);
        assertThat(result.getRegistrationDetailType())
                .isEqualTo(ch.admin.bazg.prezius.application.api.ui.model.RegistrationDetailType.RESPONSIBILITY_MARK);
    }

    @Test
    void toDto_whenLicenceType_thenMapCorrectly() {
        final var registrationId = UUID.randomUUID();
        final var businessId = "260101-PMAP-00-789012";
        final var registrationReference = RegistrationReference.createNew(
                registrationId, businessId, LicenceType.MELTERS_LICENCE,
                LocalDate.of(2025, 3, 1), LocalDate.of(2025, 3, 15),
                LocalDate.of(2035, 3, 15), true,
                null, null);

        final RegistrationReferenceDto result = mapperUnderTest.toDto(registrationReference);

        assertThat(result.getRegistrationId()).isEqualTo(registrationId);
        assertThat(result.getBusinessId()).isEqualTo(businessId);
        assertThat(result.getRegistrationDetailType())
                .isEqualTo(ch.admin.bazg.prezius.application.api.ui.model.RegistrationDetailType.MELTERS_LICENCE);
    }

    @Test
    void toDto_whenNullRegistrationDetailType_thenMapToNull() {
        final var registrationId = UUID.randomUUID();
        final var registrationReference = RegistrationReference.createNew(
                registrationId, "260101-PMAP-00-000000", null,
                LocalDate.of(2025, 1, 1), null, null, false,
                null, null);

        final RegistrationReferenceDto result = mapperUnderTest.toDto(registrationReference);

        assertThat(result.getRegistrationId()).isEqualTo(registrationId);
        assertThat(result.getRegistrationDetailType()).isNull();
    }
}
