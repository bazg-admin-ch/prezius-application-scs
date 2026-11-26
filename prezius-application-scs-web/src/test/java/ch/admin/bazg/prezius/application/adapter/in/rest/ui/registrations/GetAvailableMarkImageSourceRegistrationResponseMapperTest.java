package ch.admin.bazg.prezius.application.adapter.in.rest.ui.registrations;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineAvailableMarkImageSourceRegistrationUseCase;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static ch.admin.bazg.prezius.application.common.mocks.MockProfiles.TEST;
import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles(TEST)
@SpringBootTest(classes = {GetAvailableMarkImageSourceRegistrationResponseMapperImpl.class})
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class GetAvailableMarkImageSourceRegistrationResponseMapperTest {

    private final GetAvailableMarkImageSourceRegistrationResponseMapper mapper;

    @ParameterizedTest
    @EnumSource(MarkType.class)
    @EnumSource(LicenceType.class)
    @EnumSource(AgreementType.class)
    void toDto_whenCalled_mapAllFieldsCorrectly(RegistrationDetailType type) {
        final var businessId = "123456789";
        final var registrationReference = RegistrationReferenceGenerator.generate(ref -> ref
                        .registrationDetailType(type)
                        .businessId(businessId));
        DetermineAvailableMarkImageSourceRegistrationUseCase.Output output = new DetermineAvailableMarkImageSourceRegistrationUseCase.Output(
                List.of(registrationReference));

        final var mappedOutput = mapper.toDto(output);

        assertThat(mappedOutput.getRegistrations()).hasSize(1);
        assertThat(mappedOutput.getRegistrations().getFirst().getId()).isEqualTo(registrationReference.getRegistrationId());
        assertThat(mappedOutput.getRegistrations().getFirst().getBusinessId()).isEqualTo(registrationReference.getBusinessId());
        assertThat(mappedOutput.getRegistrations().getFirst().getRegistrationDetailType().name()).isEqualTo(registrationReference.getRegistrationDetailType().getName());
    }

    @ParameterizedTest
    @EnumSource(MarkType.class)
    @EnumSource(LicenceType.class)
    @EnumSource(AgreementType.class)
    void toRegistrationDto_whenCalled_mapAllFieldsCorrectly(RegistrationDetailType type) {
        final var businessId = "123456789";
        final var registrationReference = RegistrationReferenceGenerator.generate(ref -> ref
                .registrationDetailType(type)
                .businessId(businessId));

        final var mappedRegistrationReference = mapper.toRegistrationDto(registrationReference);

        assertThat(mappedRegistrationReference.getId()).isEqualTo(registrationReference.getRegistrationId());
        assertThat(mappedRegistrationReference.getBusinessId()).isEqualTo(registrationReference.getBusinessId());
        assertThat(mappedRegistrationReference.getRegistrationDetailType().name()).isEqualTo(registrationReference.getRegistrationDetailType().getName());
    }

    @ParameterizedTest
    @EnumSource(MarkType.class)
    @EnumSource(LicenceType.class)
    @EnumSource(AgreementType.class)
    void toRegistrationDetailTypeDto_whenCalled_mapAllFieldsCorrectly(RegistrationDetailType type) {
        final var mappedType = GetAvailableMarkImageSourceRegistrationResponseMapper.toRegistrationDetailTypeDto(type);

        assertThat(mappedType.name()).isEqualTo(type.getName());
    }
}
