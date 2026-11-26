package ch.admin.bazg.prezius.application.application.implementation.uiinfo;

import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption;
import ch.admin.bazg.prezius.application.domain.valueobject.startoption.StartBlockerType;
import ch.admin.bazg.prezius.application.domain.valueobject.startoption.StartOptionAssessment;
import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption.ADDITIONAL_ASSAYER_MARK;
import static ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption.ADDITIONAL_INDIVIDUAL_MELTERS_MARK;
import static ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING;
import static ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption.ADDITIONAL_MELTERS_MARK;
import static ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption.AGREEMENT_TYPE_ONE;
import static ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption.AGREEMENT_TYPE_TWO;
import static ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption.ASSAYER_LICENCE_AND_MARK;
import static ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption.COLLECTIVE_RESPONSIBILITY_MARK;
import static ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption.INDIVIDUAL_MELTERS_LICENCE_AND_MARK;
import static ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption.MELTERS_LICENCE_AND_MARK;
import static ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption.PURCHASE_LICENCE_OR_REGISTRATION;
import static ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption.RESPONSIBILITY_MARK;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class DetermineStartOptionsHandlerIT extends ITBase {

    private final DetermineStartOptionsHandler handlerUnderTest;

    @Test
    void whenBpHasAllLicences_thenReturnListOfAssessments() {
        final var businessPartnerId = "21304539408";
        final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId)));
        storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(storedBusinessPartner).registrationDetailType(LicenceType.ASSAYER_LICENCE)));
        storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(storedBusinessPartner).registrationDetailType(LicenceType.MELTERS_LICENCE)));
        storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(storedBusinessPartner).registrationDetailType(LicenceType.INDIVIDUAL_MELTERS_LICENCE)));
        storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(storedBusinessPartner).registrationDetailType(AgreementType.AGREEMENT_TYPE_ONE)));
        storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(storedBusinessPartner).registrationDetailType(AgreementType.AGREEMENT_TYPE_TWO)));
        storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(storedBusinessPartner).registrationDetailType(LicenceType.PURCHASE_LICENCE)));

        final var resultList = handlerUnderTest.process(businessPartnerId);

        assertThat(resultList)
                .hasSize(12)
                .anyMatch(a -> this.isStartable(a, RESPONSIBILITY_MARK))
                .anyMatch(a -> this.isStartable(a, COLLECTIVE_RESPONSIBILITY_MARK))
                .anyMatch(a -> this.hasAlreadyRegisteredBlocker(a, MELTERS_LICENCE_AND_MARK, LicenceType.MELTERS_LICENCE))
                .anyMatch(a -> this.isStartable(a, ADDITIONAL_MELTERS_MARK))
                .anyMatch(a -> this.hasAlreadyRegisteredBlocker(a, INDIVIDUAL_MELTERS_LICENCE_AND_MARK, LicenceType.INDIVIDUAL_MELTERS_LICENCE))
                .anyMatch(a -> this.isStartable(a, ADDITIONAL_INDIVIDUAL_MELTERS_MARK))
                .anyMatch(a -> this.hasAlreadyRegisteredBlocker(a, ASSAYER_LICENCE_AND_MARK, LicenceType.ASSAYER_LICENCE))
                .anyMatch(a -> this.isStartable(a, ADDITIONAL_ASSAYER_MARK))
                .anyMatch(a -> this.hasAlreadyRegisteredBlocker(a, PURCHASE_LICENCE_OR_REGISTRATION, LicenceType.PURCHASE_LICENCE))
                .anyMatch(a -> this.isStartable(a, ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING))
                .anyMatch(a -> this.hasAlreadyRegisteredBlocker(a, AGREEMENT_TYPE_ONE, AgreementType.AGREEMENT_TYPE_ONE))
                .anyMatch(a -> this.hasAlreadyRegisteredBlocker(a, AGREEMENT_TYPE_TWO, AgreementType.AGREEMENT_TYPE_TWO))
        ;
    }

    @Test
    void whenBpHasNoLicences_thenReturnListOfAssessments() {
        final var businessPartnerId = "21304539976";
        final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId)));
        storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(storedBusinessPartner).registrationDetailType(MarkType.RESPONSIBILITY_MARK)));

        final var resultList = handlerUnderTest.process(businessPartnerId);

        assertThat(resultList)
                .hasSize(12)
                .anyMatch(a -> this.isStartable(a, RESPONSIBILITY_MARK))
                .anyMatch(a -> this.isStartable(a, COLLECTIVE_RESPONSIBILITY_MARK))
                .anyMatch(a -> this.isStartable(a, MELTERS_LICENCE_AND_MARK))
                .anyMatch(a -> this.hasBlocker(a, ADDITIONAL_MELTERS_MARK, StartBlockerType.MISSING_REQUIRED_REGISTRATION))
                .anyMatch(a -> this.isStartable(a, INDIVIDUAL_MELTERS_LICENCE_AND_MARK))
                .anyMatch(a -> this.hasBlocker(a, ADDITIONAL_INDIVIDUAL_MELTERS_MARK, StartBlockerType.MISSING_REQUIRED_REGISTRATION))
                .anyMatch(a -> this.hasBlocker(a, ASSAYER_LICENCE_AND_MARK, StartBlockerType.USER_INPUT_REQUIRED))
                .anyMatch(a -> this.hasBlocker(a, ADDITIONAL_ASSAYER_MARK, StartBlockerType.MISSING_REQUIRED_REGISTRATION))
                .anyMatch(a -> this.hasBlocker(a, PURCHASE_LICENCE_OR_REGISTRATION, StartBlockerType.USER_INPUT_REQUIRED))
                .anyMatch(a -> this.hasBlocker(a, ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING, StartBlockerType.USER_INPUT_REQUIRED))
                .anyMatch(a -> this.isStartable(a, AGREEMENT_TYPE_ONE))
                .anyMatch(a -> this.isStartable(a, AGREEMENT_TYPE_TWO))
        ;
    }

    @Test
    void whenBpHasOnlyInactiveMeltersLicence_thenReturnStartableAssessmentForMeltersLicenceAndMark() {
        final var businessPartnerId = "21304540123";
        final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId)));
        storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(storedBusinessPartner)
                .registrationDetailType(LicenceType.MELTERS_LICENCE)
                .active(false)));

        final var resultList = handlerUnderTest.process(businessPartnerId);

        assertThat(resultList)
                .hasSize(12)
                .anyMatch(a -> this.isStartable(a, MELTERS_LICENCE_AND_MARK));
    }


    @Test
    void whenInputBpIdIsNull_thenThrowException() {
        assertThrows(ConstraintViolationException.class, () -> handlerUnderTest.process(null));
    }

    @Test
    void whenInputBpIdIsEmpty_thenThrowException() {
        assertThrows(ConstraintViolationException.class, () -> handlerUnderTest.process(""));
    }

    private boolean isStartable(final StartOptionAssessment assessment, final ApplicationStartOption startOption) {
        return assessment.startOption() == startOption && assessment.startable() && assessment.blocker() == null && assessment.existingRegistration() == null;
    }

    private boolean hasBlocker(final StartOptionAssessment assessment, final ApplicationStartOption startOption, final StartBlockerType blockerType) {
        return assessment.startOption() == startOption
                && !assessment.startable()
                && assessment.blocker().getType() == blockerType
                && assessment.existingRegistration() == null;
    }

    private boolean hasAlreadyRegisteredBlocker(
            final StartOptionAssessment assessment,
            final ApplicationStartOption startOption,
            final RegistrationDetailType existingRegistrationDetailType) {
        return assessment.startOption() == startOption
                && !assessment.startable()
                && assessment.blocker().getType() == StartBlockerType.ALREADY_REGISTERED
                && assessment.existingRegistration() != null
                && assessment.existingRegistration().getRegistrationDetailType() == existingRegistrationDetailType;
    }


}