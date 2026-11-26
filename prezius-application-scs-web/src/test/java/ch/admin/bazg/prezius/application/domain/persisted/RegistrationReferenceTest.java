package ch.admin.bazg.prezius.application.domain.persisted;

import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import lombok.Cleanup;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RegistrationReferenceTest {

    @Test
    void createNew_whenCalled_thenCreateInstance() {
        final Instant fixedInstantNow = Instant.parse("2025-01-01T12:00:00Z");
        @Cleanup
        final MockedStatic<Instant> mockedStatic = Mockito.mockStatic(Instant.class, Mockito.CALLS_REAL_METHODS);
        mockedStatic.when(Instant::now).thenReturn(fixedInstantNow);

        final UUID registrationId = UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");
        final String businessId = "BIZ-123456";
        final RegistrationDetailType registrationDetailType = MarkType.RESPONSIBILITY_MARK;
        final LocalDate appliedOn = LocalDate.parse("2025-02-01");
        final LocalDate registeredOn = LocalDate.parse("2025-02-10");
        final LocalDate expiresOn = LocalDate.parse("2026-02-10");
        final boolean active = true;
        final BusinessPartner businessPartner = BusinessPartnerGenerator.generate();
        final RegistrationReference markImageSourceRegistration = RegistrationReferenceGenerator.generate();

        final var created = RegistrationReference.createNew(
                registrationId, businessId,
                registrationDetailType,
                appliedOn, registeredOn,
                expiresOn, active,
                businessPartner,
                markImageSourceRegistration
        );

        assertThat(created.getRegistrationId()).isEqualTo(registrationId);
        assertThat(created.getBusinessId()).isEqualTo(businessId);
        assertThat(created.getRegistrationDetailType()).isEqualTo(registrationDetailType);
        assertThat(created.getAppliedOn()).isEqualTo(appliedOn);
        assertThat(created.getRegisteredOn()).isEqualTo(registeredOn);
        assertThat(created.getExpiresOn()).isEqualTo(expiresOn);
        assertThat(created.isActive()).isEqualTo(active);
        assertThat(created.getCreatedAt()).isEqualTo(fixedInstantNow);
        assertThat(created.getModifiedAt()).isEqualTo(fixedInstantNow);
        assertThat(created.getBusinessPartner()).isEqualTo(businessPartner);
        assertThat(created.getMarkImageSourceRegistration().getRegistrationId()).isEqualTo(markImageSourceRegistration.getRegistrationId());
    }

    @Test
    void update_whenCalled_thenUpdateFields() {
        final UUID registrationId = UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");
        final String businessId = "BIZ-123456";
        final RegistrationDetailType registrationDetailType = MarkType.RESPONSIBILITY_MARK;
        final LocalDate appliedOn = LocalDate.parse("2025-02-01");
        final LocalDate registeredOn = LocalDate.parse("2025-02-10");
        final BusinessPartner businessPartner = BusinessPartnerGenerator.generate();
        final LocalDate newExpiresOn = LocalDate.parse("2026-02-10");
        final boolean newActive = false;
        final RegistrationReference newMarkImageSourceRegistration = RegistrationReferenceGenerator.generate();
        final var created = RegistrationReference.createNew(
                registrationId, businessId,
                registrationDetailType,
                appliedOn, registeredOn,
                LocalDate.now(), true,
                businessPartner,
                null);

        created.update(newExpiresOn, newActive, newMarkImageSourceRegistration);

        assertThat(created.getExpiresOn()).isEqualTo(newExpiresOn);
        assertThat(created.isActive()).isEqualTo(newActive);

        assertThat(created.getRegistrationId()).isEqualTo(registrationId);
        assertThat(created.getBusinessId()).isEqualTo(businessId);
        assertThat(created.getRegistrationDetailType()).isEqualTo(registrationDetailType);
        assertThat(created.getAppliedOn()).isEqualTo(appliedOn);
        assertThat(created.getRegisteredOn()).isEqualTo(registeredOn);
        assertThat(created.getBusinessPartner()).isEqualTo(businessPartner);
        assertThat(created.getMarkImageSourceRegistration().getRegistrationId()).isEqualTo(newMarkImageSourceRegistration.getRegistrationId());
    }
}
