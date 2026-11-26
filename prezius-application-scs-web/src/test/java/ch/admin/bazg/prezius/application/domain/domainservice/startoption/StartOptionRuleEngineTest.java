package ch.admin.bazg.prezius.application.domain.domainservice.startoption;

import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption;
import ch.admin.bazg.prezius.application.domain.valueobject.startoption.StartBlockerType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class StartOptionRuleEngineTest {

    @Nested
    class Assess {
        @Test
        void whenNoRuleExists_thenReturnStartableTrue() {
            final var startOption = ApplicationStartOption.RESPONSIBILITY_MARK;

            final var resultAssessment = StartOptionRuleEngine.assess(startOption, List.of(RegistrationReferenceGenerator.generate()));

            assertThat(resultAssessment.startable()).isTrue();
            assertThat(resultAssessment.startOption()).isEqualTo(startOption);
            assertThat(resultAssessment.uniqueRegistrationDetailType()).isEqualTo(MarkType.RESPONSIBILITY_MARK);
            assertThat(resultAssessment.registrationType()).isEqualTo(RegistrationType.MARK);
            assertThat(resultAssessment.blocker()).isNull();
            assertThat(resultAssessment.existingRegistration()).isNull();
        }

        @Test
        void whenOneRuleExistsAndIsFulfilled_thenReturnStartableTrue() {
            final var startOption = ApplicationStartOption.ADDITIONAL_MELTERS_MARK;
            final var registrationReference = RegistrationReferenceGenerator.generate(r -> r.registrationDetailType(LicenceType.MELTERS_LICENCE));

            final var resultAssessment = StartOptionRuleEngine.assess(startOption, List.of(registrationReference));

            assertThat(resultAssessment.startable()).isTrue();
            assertThat(resultAssessment.startOption()).isEqualTo(startOption);
            assertThat(resultAssessment.uniqueRegistrationDetailType()).isEqualTo(MarkType.MELTERS_MARK);
            assertThat(resultAssessment.registrationType()).isEqualTo(RegistrationType.MARK);
            assertThat(resultAssessment.blocker()).isNull();
            assertThat(resultAssessment.existingRegistration()).isNull();

        }

        @Test
        void whenUniqueRegistrationRuleIsNotFulfilled_thenReturnStartableFalse() {
            final var startOption = ApplicationStartOption.MELTERS_LICENCE_AND_MARK;
            final var registrationMeltersLicence = RegistrationReferenceGenerator.generate(r -> r.registrationDetailType(LicenceType.MELTERS_LICENCE));
            final var registrationAssayerLicence = RegistrationReferenceGenerator.generate(r -> r.registrationDetailType(LicenceType.ASSAYER_LICENCE));

            final var resultAssessment = StartOptionRuleEngine.assess(startOption, List.of(registrationMeltersLicence, registrationAssayerLicence));

            assertThat(resultAssessment.startOption()).isEqualTo(startOption);
            assertThat(resultAssessment.uniqueRegistrationDetailType()).isEqualTo(LicenceType.MELTERS_LICENCE);
            assertThat(resultAssessment.registrationType()).isEqualTo(RegistrationType.LICENCE);
            assertThat(resultAssessment.startable()).isFalse();
            assertThat(resultAssessment.blocker()).isInstanceOf(UniqueRegistrationRule.Blocker.class);
            assertThat(resultAssessment.existingRegistration()).isEqualTo(registrationMeltersLicence);
        }

        @Test
        void whenRegistrationRequiredRuleIsNotFulfilled_thenReturnStartableFalse() {
            final var startOption = ApplicationStartOption.ADDITIONAL_MELTERS_MARK;
            final var registrationAssayerLicence = RegistrationReferenceGenerator.generate(r -> r.registrationDetailType(LicenceType.ASSAYER_LICENCE));

            final var resultAssessment = StartOptionRuleEngine.assess(startOption, List.of(registrationAssayerLicence));

            assertThat(resultAssessment.startOption()).isEqualTo(startOption);
            assertThat(resultAssessment.uniqueRegistrationDetailType()).isEqualTo(MarkType.MELTERS_MARK);
            assertThat(resultAssessment.registrationType()).isEqualTo(RegistrationType.MARK);
            assertThat(resultAssessment.startable()).isFalse();
            assertThat(resultAssessment.blocker()).isInstanceOf(RequiresRegistrationRule.Blocker.class);
            assertThat(resultAssessment.existingRegistration()).isNull();
        }

        @Test
        void whenTwoRulesExistAndFirstIsNotFulfilled_thenReturnAssessmentWithStartableFalseWithBlockerOfFirstRule() {
            final var startOption = ApplicationStartOption.ASSAYER_LICENCE_AND_MARK;
            final var registrationReference = RegistrationReferenceGenerator.generate(r -> r.registrationDetailType(LicenceType.ASSAYER_LICENCE));

            final var resultAssessment = StartOptionRuleEngine.assess(startOption, List.of(registrationReference));

            assertThat(resultAssessment.startable()).isFalse();
            assertThat(resultAssessment.startOption()).isEqualTo(startOption);
            assertThat(resultAssessment.uniqueRegistrationDetailType()).isEqualTo(LicenceType.ASSAYER_LICENCE);
            assertThat(resultAssessment.registrationType()).isEqualTo(RegistrationType.LICENCE);
            assertThat(resultAssessment.blocker().getType()).isEqualTo(StartBlockerType.ALREADY_REGISTERED);
            assertThat(resultAssessment.existingRegistration()).isEqualTo(registrationReference);
        }

        @Test
        void whenTwoRulesExistAndSecondIsNotFulfilled_thenReturnAssessmentWithStartableFalseWithBlockerOfSecondRule() {
            final var startOption = ApplicationStartOption.ASSAYER_LICENCE_AND_MARK;

            final var resultAssessment = StartOptionRuleEngine.assess(startOption, List.of(RegistrationReferenceGenerator.generate(r -> r.registrationDetailType(MarkType.RESPONSIBILITY_MARK))));

            assertThat(resultAssessment.startable()).isFalse();
            assertThat(resultAssessment.startOption()).isEqualTo(startOption);
            assertThat(resultAssessment.uniqueRegistrationDetailType()).isEqualTo(LicenceType.ASSAYER_LICENCE);
            assertThat(resultAssessment.registrationType()).isEqualTo(RegistrationType.LICENCE);
            assertThat(resultAssessment.existingRegistration()).isNull();
            assertThat(resultAssessment.blocker().getType()).isEqualTo(StartBlockerType.USER_INPUT_REQUIRED);
            final var blocker = (RequiresUserInputRule.Blocker) resultAssessment.blocker();
            assertThat(blocker.getUserQuestion().questionKey()).isEqualTo("question.has_assayer");
            assertThat(blocker.getUserQuestion().yes()).isInstanceOf(RequiresUserInputRule.ApplicationStart.class);
            final var yesOption = (RequiresUserInputRule.ApplicationStart) blocker.getUserQuestion().yes();
            assertThat(yesOption.registrationDetailType()).isEqualTo(LicenceType.ASSAYER_LICENCE);
            assertThat(blocker.getUserQuestion().no()).isInstanceOf(RequiresUserInputRule.Info.class);
            final var noOption = (RequiresUserInputRule.Info) blocker.getUserQuestion().no();
            assertThat(noOption.infoKey()).isEqualTo("question.has_assayer.no.contact_emk");
        }

        @Test
        void whenStartOptionIsAdditionalLicenceForTradingInBankingAndBpHasAssayerLicence_thenReturnStartableTrue() {
            final var startOption = ApplicationStartOption.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING;
            final var registrationReference = RegistrationReferenceGenerator.generate(r -> r.registrationDetailType(LicenceType.ASSAYER_LICENCE));

            final var resultAssessment = StartOptionRuleEngine.assess(startOption, List.of(registrationReference));

            assertThat(resultAssessment.startable()).isTrue();
            assertThat(resultAssessment.startOption()).isEqualTo(startOption);
            assertThat(resultAssessment.uniqueRegistrationDetailType()).isEqualTo(LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING);
            assertThat(resultAssessment.registrationType()).isEqualTo(RegistrationType.LICENCE);
            assertThat(resultAssessment.blocker()).isNull();
            assertThat(resultAssessment.existingRegistration()).isNull();
        }

        @Test
        void whenStartOptionIsAdditionalLicenceForTradingInBankingAndLicenceIsAlreadyRegistered_thenReturnStartableFalseWithTypeAlreadyRegistered() {
            final var startOption = ApplicationStartOption.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING;
            final var registrationReference = RegistrationReferenceGenerator.generate(r -> r.registrationDetailType(LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING));

            final var resultAssessment = StartOptionRuleEngine.assess(startOption, List.of(registrationReference));

            assertThat(resultAssessment.startable()).isFalse();
            assertThat(resultAssessment.startOption()).isEqualTo(startOption);
            assertThat(resultAssessment.uniqueRegistrationDetailType()).isEqualTo(LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING);
            assertThat(resultAssessment.registrationType()).isEqualTo(RegistrationType.LICENCE);
            assertThat(resultAssessment.blocker().getType()).isEqualTo(StartBlockerType.ALREADY_REGISTERED);
            assertThat(resultAssessment.existingRegistration()).isEqualTo(registrationReference);
        }

        @Test
        void whenStartOptionIsAdditionalLicenceForTradingInBankingAndBpHasNoLicence_thenReturnStartableFalseWithTypeUserInputRequired() {
            final var startOption = ApplicationStartOption.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING;

            final var resultAssessment = StartOptionRuleEngine.assess(startOption, List.of(RegistrationReferenceGenerator.generate(r -> r.registrationDetailType(MarkType.RESPONSIBILITY_MARK))));

            assertThat(resultAssessment.startable()).isFalse();
            assertThat(resultAssessment.startOption()).isEqualTo(startOption);
            assertThat(resultAssessment.uniqueRegistrationDetailType()).isEqualTo(LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING);
            assertThat(resultAssessment.registrationType()).isEqualTo(RegistrationType.LICENCE);
            assertThat(resultAssessment.existingRegistration()).isNull();
            assertThat(resultAssessment.blocker().getType()).isEqualTo(StartBlockerType.USER_INPUT_REQUIRED);
            final var userInputBlocker = (RequiresUserInputRule.Blocker) resultAssessment.blocker();
            assertThat(userInputBlocker.getUserQuestion().questionKey()).isEqualTo("question.part_of_group_selling");
            assertThat(((RequiresUserInputRule.ApplicationStart) userInputBlocker.getUserQuestion().yes()).registrationDetailType()).isEqualTo(LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING);
            final var resultMainNo = (RequiresUserInputRule.Question) userInputBlocker.getUserQuestion().no();
            assertThat(resultMainNo.questionKey()).isEqualTo("question.part_of_group_selling.no.question.start_assayer_licence_application");
            assertThat(resultMainNo.no()).isNull();
            assertThat(((RequiresUserInputRule.ApplicationStart) resultMainNo.yes()).registrationDetailType()).isEqualTo(LicenceType.ASSAYER_LICENCE);
        }
    }

    @Nested
    class ResolveRequiredRegistrationId {

        @ParameterizedTest(name = "when {0} with matching licence, then resolve to licence registrationId")
        @MethodSource("optionsWithRequiredRegistration")
        void whenRequiredLicenceExists_thenResolveRegistrationId(final ApplicationStartOption option, final LicenceType requiredLicence) {
            final var expectedRegistrationId = UUID.randomUUID();
            final var matchingRegistration = RegistrationReferenceGenerator.generate(r -> r
                    .registrationId(expectedRegistrationId)
                    .registrationDetailType(requiredLicence));

            final var result = StartOptionRuleEngine.resolveRequiredRegistrationId(option, List.of(matchingRegistration));

            assertThat(result).isPresent().contains(expectedRegistrationId);
        }

        @ParameterizedTest(name = "when {0} without matching licence, then return empty")
        @MethodSource("optionsWithRequiredRegistration")
        void whenRequiredLicenceDoesNotExist_thenReturnEmpty(final ApplicationStartOption option, final LicenceType requiredLicence) {
            final var unrelatedRegistration = RegistrationReferenceGenerator.generate(r -> r
                    .registrationDetailType(MarkType.RESPONSIBILITY_MARK));

            final var result = StartOptionRuleEngine.resolveRequiredRegistrationId(option, List.of(unrelatedRegistration));

            assertThat(result).isEmpty();
        }

        @ParameterizedTest(name = "when {0} has no RequiresRegistrationRule, then return empty")
        @MethodSource("optionsWithoutRequiredRegistration")
        void whenNoRequiresRegistrationRule_thenReturnEmpty(final ApplicationStartOption option) {
            final var someRegistration = RegistrationReferenceGenerator.generate();

            final var result = StartOptionRuleEngine.resolveRequiredRegistrationId(option, List.of(someRegistration));

            assertThat(result).isEmpty();
        }

        @Test
        void whenMultipleRegistrationsExist_thenResolveFirstMatchingOne() {
            final var expectedRegistrationId = UUID.randomUUID();
            final var matchingRegistration = RegistrationReferenceGenerator.generate(r -> r
                    .registrationId(expectedRegistrationId)
                    .registrationDetailType(LicenceType.MELTERS_LICENCE));
            final var unrelatedRegistration = RegistrationReferenceGenerator.generate(r -> r
                    .registrationDetailType(LicenceType.ASSAYER_LICENCE));

            final var result = StartOptionRuleEngine.resolveRequiredRegistrationId(
                    ApplicationStartOption.ADDITIONAL_MELTERS_MARK, List.of(unrelatedRegistration, matchingRegistration));

            assertThat(result).isPresent().contains(expectedRegistrationId);
        }

        static Stream<Arguments> optionsWithRequiredRegistration() {
            return Stream.of(
                    Arguments.of(ApplicationStartOption.ADDITIONAL_MELTERS_MARK, LicenceType.MELTERS_LICENCE),
                    Arguments.of(ApplicationStartOption.ADDITIONAL_INDIVIDUAL_MELTERS_MARK, LicenceType.INDIVIDUAL_MELTERS_LICENCE),
                    Arguments.of(ApplicationStartOption.ADDITIONAL_ASSAYER_MARK, LicenceType.ASSAYER_LICENCE),
                    Arguments.of(ApplicationStartOption.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING, LicenceType.ASSAYER_LICENCE)
            );
        }

        static Stream<Arguments> optionsWithoutRequiredRegistration() {
            return Stream.of(
                    Arguments.of(ApplicationStartOption.RESPONSIBILITY_MARK),
                    Arguments.of(ApplicationStartOption.COLLECTIVE_RESPONSIBILITY_MARK),
                    Arguments.of(ApplicationStartOption.MELTERS_LICENCE_AND_MARK),
                    Arguments.of(ApplicationStartOption.INDIVIDUAL_MELTERS_LICENCE_AND_MARK),
                    Arguments.of(ApplicationStartOption.ASSAYER_LICENCE_AND_MARK),
                    Arguments.of(ApplicationStartOption.PURCHASE_LICENCE_OR_REGISTRATION),
                    Arguments.of(ApplicationStartOption.AGREEMENT_TYPE_ONE),
                    Arguments.of(ApplicationStartOption.AGREEMENT_TYPE_TWO)
            );
        }
    }

}