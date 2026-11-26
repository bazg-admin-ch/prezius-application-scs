package ch.admin.bazg.prezius.application.domain.domainservice;

import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AvailableMarkImageSourceRegistrationCheckerTest {

    @Nested
    class IsTypeNotAvailable {

        @ParameterizedTest
        @EnumSource(LicenceType.class)
        @EnumSource(MarkType.class)
        @EnumSource(AgreementType.class)
        void given_anyRegistrationDetailType_when_called_then_returnRightValue(final RegistrationDetailType type) {
            assertThat(AvailableMarkImageSourceRegistrationChecker.isTypeNotAvailable(type)).isEqualTo(
                    type != MarkType.INDIVIDUAL_MELTERS_MARK && type != LicenceType.INDIVIDUAL_MELTERS_LICENCE
            );
        }
    }

    @Nested
    class IsValidMarkImageSourceForType {

        @Test
        void given_individualMeltersMark_andSourceIsResponsibilityMark_when_called_then_returnTrue() {
            assertThat(AvailableMarkImageSourceRegistrationChecker.isValidMarkImageSourceForType(
                    MarkType.RESPONSIBILITY_MARK, MarkType.INDIVIDUAL_MELTERS_MARK
            )).isTrue();
        }

        @Test
        void given_individualMeltersLicence_andSourceIsResponsibilityMark_when_called_then_returnTrue() {
            assertThat(AvailableMarkImageSourceRegistrationChecker.isValidMarkImageSourceForType(
                    MarkType.RESPONSIBILITY_MARK, LicenceType.INDIVIDUAL_MELTERS_LICENCE
            )).isTrue();
        }

        @Test
        void given_individualMeltersMark_andSourceIsIndividualMeltersMark_when_called_then_returnFalse() {
            assertThat(AvailableMarkImageSourceRegistrationChecker.isValidMarkImageSourceForType(
                    MarkType.INDIVIDUAL_MELTERS_MARK, MarkType.INDIVIDUAL_MELTERS_MARK
            )).isFalse();
        }

        @Test
        void given_individualMeltersLicence_andSourceIsIndividualMeltersMark_when_called_then_returnFalse() {
            assertThat(AvailableMarkImageSourceRegistrationChecker.isValidMarkImageSourceForType(
                    MarkType.INDIVIDUAL_MELTERS_MARK, LicenceType.INDIVIDUAL_MELTERS_LICENCE
            )).isFalse();
        }

        @Test
        void given_responsibilityMark_andSourceIsResponsibilityMark_when_called_then_returnFalse() {
            assertThat(AvailableMarkImageSourceRegistrationChecker.isValidMarkImageSourceForType(
                    MarkType.RESPONSIBILITY_MARK, MarkType.RESPONSIBILITY_MARK
            )).isFalse();
        }

        @Test
        void given_meltersMark_andSourceIsResponsibilityMark_when_called_then_returnFalse() {
            assertThat(AvailableMarkImageSourceRegistrationChecker.isValidMarkImageSourceForType(
                    MarkType.RESPONSIBILITY_MARK, MarkType.MELTERS_MARK
            )).isFalse();
        }
    }

    @Nested
    class GetUsedMarkImageSourceRegistrationIds {

        @Test
        void given_registrationsWithoutMarkImageSource_when_called_then_returnEmptyList() {
            final var registrations = List.of(
                    RegistrationReferenceGenerator.generate(),
                    RegistrationReferenceGenerator.generate()
            );

            final var result = AvailableMarkImageSourceRegistrationChecker.getUsedMarkImageSourceRegistrationIds(registrations);

            assertThat(result).isEmpty();
        }

        @Test
        void given_registrationsWithMarkImageSource_when_called_then_returnTheirIds() {
            final var usedSource = RegistrationReferenceGenerator.generate();
            final var registrationWithSource = RegistrationReferenceGenerator.generate(
                    b -> b.markImageSourceRegistration(usedSource));
            final var registrationWithoutSource = RegistrationReferenceGenerator.generate();

            final var result = AvailableMarkImageSourceRegistrationChecker.getUsedMarkImageSourceRegistrationIds(
                    List.of(registrationWithSource, registrationWithoutSource));

            assertThat(result).containsExactly(usedSource.getRegistrationId());
        }
    }

    @Nested
    class IsRegistrationAvailableAsMarkImageSource {

        @Test
        void given_availableCandidate_when_called_then_returnTrue() {
            final var candidate = RegistrationReferenceGenerator.generate();
            final var businessPartnerId = candidate.getBusinessPartner().getId();

            final var result = AvailableMarkImageSourceRegistrationChecker.isRegistrationAvailableAsMarkImageSource(
                    candidate, List.of(), businessPartnerId, MarkType.INDIVIDUAL_MELTERS_MARK);

            assertThat(result).isTrue();
        }

        @Test
        void given_alreadyUsedCandidate_when_called_then_returnFalse() {
            final var candidate = RegistrationReferenceGenerator.generate();
            final var businessPartnerId = candidate.getBusinessPartner().getId();
            final var usedIds = List.of(candidate.getRegistrationId());

            final var result = AvailableMarkImageSourceRegistrationChecker.isRegistrationAvailableAsMarkImageSource(
                    candidate, usedIds, businessPartnerId, MarkType.INDIVIDUAL_MELTERS_MARK);

            assertThat(result).isFalse();
        }

        @Test
        void given_candidateBelongingToDifferentBusinessPartner_when_called_then_returnFalse() {
            final var candidate = RegistrationReferenceGenerator.generate();

            final var result = AvailableMarkImageSourceRegistrationChecker.isRegistrationAvailableAsMarkImageSource(
                    candidate, List.of(), UUID.randomUUID().toString(), MarkType.INDIVIDUAL_MELTERS_MARK);

            assertThat(result).isFalse();
        }

        @Test
        void given_inactiveCandidate_when_called_then_returnFalse() {
            final var candidate = RegistrationReferenceGenerator.generate(b -> b.active(false));
            final var businessPartnerId = candidate.getBusinessPartner().getId();

            final var result = AvailableMarkImageSourceRegistrationChecker.isRegistrationAvailableAsMarkImageSource(
                    candidate, List.of(), businessPartnerId, MarkType.INDIVIDUAL_MELTERS_MARK);

            assertThat(result).isFalse();
        }

        @Test
        void given_candidateWithInvalidTypeForApplication_when_called_then_returnFalse() {
            final var candidate = RegistrationReferenceGenerator.generate(
                    b -> b.registrationDetailType(MarkType.INDIVIDUAL_MELTERS_MARK));
            final var businessPartnerId = candidate.getBusinessPartner().getId();

            final var result = AvailableMarkImageSourceRegistrationChecker.isRegistrationAvailableAsMarkImageSource(
                    candidate, List.of(), businessPartnerId, MarkType.INDIVIDUAL_MELTERS_MARK);

            assertThat(result).isFalse();
        }
    }
}
