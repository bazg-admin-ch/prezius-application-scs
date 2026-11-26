package ch.admin.bazg.prezius.application.domain.domainservice.startoption;


import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption;
import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
class StartOptionRuleRegistry {

    private static final String QUESTION_HAS_ASSAYER = "question.has_assayer";
    private static final String INFO_NO_ASSAYER_CONTACT_EMK = "question.has_assayer.no.contact_emk";
    private static final String QUESTION_HAS_COMMERCIAL_REGISTER = "question.has_commercial_register";
    private static final String QUESTION_PART_OF_GROUP_SELLING = "question.part_of_group_selling";
    private static final String QUESTION_START_LICENCE_APPLICATION = "question.part_of_group_selling.no.question.start_assayer_licence_application";

    static List<ApplicationStartOptionRule> rulesFor(final ApplicationStartOption option) {
        return switch (option) {
            case RESPONSIBILITY_MARK, COLLECTIVE_RESPONSIBILITY_MARK -> List.of();
            case MELTERS_LICENCE_AND_MARK -> List.of(new UniqueRegistrationRule(List.of(LicenceType.MELTERS_LICENCE)));
            case ADDITIONAL_MELTERS_MARK -> List.of(new RequiresRegistrationRule(LicenceType.MELTERS_LICENCE));
            case INDIVIDUAL_MELTERS_LICENCE_AND_MARK -> List.of(new UniqueRegistrationRule(List.of(LicenceType.INDIVIDUAL_MELTERS_LICENCE)));
            case ADDITIONAL_INDIVIDUAL_MELTERS_MARK -> List.of(new RequiresRegistrationRule(LicenceType.INDIVIDUAL_MELTERS_LICENCE));
            case ASSAYER_LICENCE_AND_MARK -> List.of(
                    new UniqueRegistrationRule(List.of(LicenceType.ASSAYER_LICENCE)),
                    new RequiresUserInputRule(userQuestionForAssayerLicenceAndMark()));
            case ADDITIONAL_ASSAYER_MARK -> List.of(new RequiresRegistrationRule(LicenceType.ASSAYER_LICENCE));
            case PURCHASE_LICENCE_OR_REGISTRATION -> List.of(
                    new UniqueRegistrationRule(List.of(LicenceType.PURCHASE_LICENCE, LicenceType.PURCHASE_REGISTRATION)),
                    new RequiresUserInputRule(userQuestionForPurchaseLicenceOrRegistration()));
            case ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING -> List.of(
                    new UniqueRegistrationRule(List.of(LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING)),
                    new OnBlockThenRule(
                            new RequiresRegistrationRule(LicenceType.ASSAYER_LICENCE),
                            new RequiresUserInputRule(userQuestionForAdditionalLicenceForTradingInBanking())
                    ));
            case AGREEMENT_TYPE_ONE -> List.of(new UniqueRegistrationRule(List.of(AgreementType.AGREEMENT_TYPE_ONE)));
            case AGREEMENT_TYPE_TWO -> List.of(new UniqueRegistrationRule(List.of(AgreementType.AGREEMENT_TYPE_TWO)));

        };
    }

    private static RequiresUserInputRule.Question userQuestionForAssayerLicenceAndMark() {
        return new RequiresUserInputRule.Question(QUESTION_HAS_ASSAYER,
                new RequiresUserInputRule.ApplicationStart(LicenceType.ASSAYER_LICENCE),
                new RequiresUserInputRule.Info(INFO_NO_ASSAYER_CONTACT_EMK));
    }

    private static RequiresUserInputRule.Question userQuestionForPurchaseLicenceOrRegistration() {
        return new RequiresUserInputRule.Question(QUESTION_HAS_COMMERCIAL_REGISTER,
                                                      new RequiresUserInputRule.ApplicationStart(LicenceType.PURCHASE_REGISTRATION),
                                                      new RequiresUserInputRule.ApplicationStart(LicenceType.PURCHASE_LICENCE));
    }

    private static RequiresUserInputRule.Question userQuestionForAdditionalLicenceForTradingInBanking() {
        final var noOptionQuestion = new RequiresUserInputRule.Question(
                QUESTION_START_LICENCE_APPLICATION,
                new RequiresUserInputRule.ApplicationStart(LicenceType.ASSAYER_LICENCE),
                null
        );
        return new RequiresUserInputRule.Question(QUESTION_PART_OF_GROUP_SELLING,
                                                      new RequiresUserInputRule.ApplicationStart(LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING),
                                                      noOptionQuestion);
    }


}