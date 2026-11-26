package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineAvailableMarkImageSourceRegistrationUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class DetermineAvailableMarkImageSourceRegistrationHandlerIT extends ITBase {

    private final DetermineAvailableMarkImageSourceRegistrationHandler handlerUnderTest;

    @MockitoBean
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;

    @ParameterizedTest
    @EnumSource(value = LicenceType.class, names = {"INDIVIDUAL_MELTERS_LICENCE"}, mode = EnumSource.Mode.INCLUDE)
    @EnumSource(value = MarkType.class, names = {"INDIVIDUAL_MELTERS_MARK"}, mode = EnumSource.Mode.INCLUDE)
    void whenInputIsValid_thenReturnOutput(final RegistrationDetailType type) {
        final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id("2632599")));
        final var markImageSourceRegistration1 = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(storedBusinessPartner)
                .registrationDetailType(MarkType.RESPONSIBILITY_MARK)));
        final var markImageSourceRegistration2 = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(storedBusinessPartner)
                .registrationDetailType(MarkType.RESPONSIBILITY_MARK)));

        final var input = new DetermineAvailableMarkImageSourceRegistrationUseCase.Input(
                type, storedBusinessPartner.getId());

        final var output = handlerUnderTest.determine(input);

        assertThat(output.registrations()).hasSize(2);
        assertThat(output.registrations()).satisfiesExactlyInAnyOrder(
                ref1 -> assertThat(ref1.getRegistrationId()).isEqualTo(markImageSourceRegistration1.getRegistrationId()),
                ref2 -> assertThat(ref2.getRegistrationId()).isEqualTo(markImageSourceRegistration2.getRegistrationId())
                );
    }

    @ParameterizedTest
    @EnumSource(value = LicenceType.class, names = {"INDIVIDUAL_MELTERS_LICENCE"}, mode = EnumSource.Mode.EXCLUDE)
    @EnumSource(value = MarkType.class, names = {"INDIVIDUAL_MELTERS_MARK"}, mode = EnumSource.Mode.EXCLUDE)
    @EnumSource(AgreementType.class)
    void whenTypeIsNotAvailable_thenReturnEmptyList(final RegistrationDetailType type) {
        final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(storedBusinessPartner)
                .registrationDetailType(MarkType.RESPONSIBILITY_MARK)));

        final var input = new DetermineAvailableMarkImageSourceRegistrationUseCase.Input(
                type, storedBusinessPartner.getId());

        final var output = handlerUnderTest.determine(input);

        assertThat(output.registrations()).isEmpty();
    }

    @Test
    void whenRegistrationIsNotActive_thenDontReturnRegistration() {
        final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id("2632599")));
        storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(storedBusinessPartner)
                .registrationDetailType(MarkType.RESPONSIBILITY_MARK)
                .active(false)));

        final var input = new DetermineAvailableMarkImageSourceRegistrationUseCase.Input(
                LicenceType.INDIVIDUAL_MELTERS_LICENCE, storedBusinessPartner.getId());

        final var output = handlerUnderTest.determine(input);

        assertThat(output.registrations()).isEmpty();
    }

    @Test
    void whenBusinessPartnerIsNotTheSame_thenDontReturnRegistration() {
        final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id("2632599")));
        storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(storedBusinessPartner)
                .registrationDetailType(MarkType.RESPONSIBILITY_MARK)));

        final var input = new DetermineAvailableMarkImageSourceRegistrationUseCase.Input(
                LicenceType.INDIVIDUAL_MELTERS_LICENCE, "1000567");

        final var output = handlerUnderTest.determine(input);

        assertThat(output.registrations()).isEmpty();
    }

    @Test
    void whenNoResponsibilityMarkRegistrationExists_thenReturnEmptyList() {
        final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id("2632599")));
        storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(storedBusinessPartner)
                .registrationDetailType(MarkType.MELTERS_MARK)));

        final var input = new DetermineAvailableMarkImageSourceRegistrationUseCase.Input(
                LicenceType.INDIVIDUAL_MELTERS_LICENCE, storedBusinessPartner.getId());

        final var output = handlerUnderTest.determine(input);

        assertThat(output.registrations()).isEmpty();
    }

    @Test
    void whenResponsibilityMarkRegistrationIsAlreadyReferencedAsMarkImageSource_thenDontReturnIt() {
        final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id("2632599")));
        final var availableRegistration = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(storedBusinessPartner)
                .registrationDetailType(MarkType.RESPONSIBILITY_MARK)));
        final var alreadyReferencedRegistration = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(storedBusinessPartner)
                .registrationDetailType(MarkType.RESPONSIBILITY_MARK)));
        storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(storedBusinessPartner)
                .registrationDetailType(MarkType.INDIVIDUAL_MELTERS_MARK)
                .markImageSourceRegistration(alreadyReferencedRegistration)));

        final var input = new DetermineAvailableMarkImageSourceRegistrationUseCase.Input(
                LicenceType.INDIVIDUAL_MELTERS_LICENCE, storedBusinessPartner.getId());

        final var output = handlerUnderTest.determine(input);

        assertThat(output.registrations()).hasSize(1);
        assertThat(output.registrations().get(0).getRegistrationId()).isEqualTo(availableRegistration.getRegistrationId());
    }
}
