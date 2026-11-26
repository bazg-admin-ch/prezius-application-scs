package ch.admin.bazg.prezius.application.application.implementation.getregistrationreference;

import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.RegistrationReferenceNotFoundException;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class GetRegistrationReferenceHandlerTest extends ITBase {

    private final GetRegistrationReferenceHandler handlerUnderTest;

    @Test
    void getById_whenRegistrationExists_thenReturnRegistrationReference() {
        final var businessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var registrationId = UUID.randomUUID();
        final var registrationReference = RegistrationReference.createNew(
                registrationId, "260101-PMAP-00-123456", MarkType.RESPONSIBILITY_MARK,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 15),
                LocalDate.of(2035, 1, 15), true,
                businessPartner, null);
        registrationReferenceRepository.save(registrationReference);

        final RegistrationReference result = handlerUnderTest.getById(registrationId);

        assertThat(result.getRegistrationId()).isEqualTo(registrationId);
        assertThat(result.getBusinessId()).isEqualTo("260101-PMAP-00-123456");
        assertThat(result.getRegistrationDetailType()).isEqualTo(MarkType.RESPONSIBILITY_MARK);
    }

    @Test
    void getById_whenRegistrationDoesNotExist_thenThrowNotFoundException() {
        final var nonExistentId = UUID.randomUUID();

        assertThatThrownBy(() -> handlerUnderTest.getById(nonExistentId))
                .isInstanceOf(RegistrationReferenceNotFoundException.class);
    }
}
