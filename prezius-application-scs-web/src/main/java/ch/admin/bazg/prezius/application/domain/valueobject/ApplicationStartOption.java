package ch.admin.bazg.prezius.application.domain.valueobject;

import ch.admin.bazg.prezius.application.domain.exception.NotValidApplicationStartOptionException;
import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import lombok.Getter;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Getter
public enum ApplicationStartOption {

    RESPONSIBILITY_MARK(MarkType.RESPONSIBILITY_MARK),
    COLLECTIVE_RESPONSIBILITY_MARK(MarkType.COLLECTIVE_RESPONSIBILITY_MARK),
    MELTERS_LICENCE_AND_MARK(LicenceType.MELTERS_LICENCE),
    ADDITIONAL_MELTERS_MARK(MarkType.MELTERS_MARK),
    INDIVIDUAL_MELTERS_LICENCE_AND_MARK(LicenceType.INDIVIDUAL_MELTERS_LICENCE),
    ADDITIONAL_INDIVIDUAL_MELTERS_MARK(MarkType.INDIVIDUAL_MELTERS_MARK),
    ASSAYER_LICENCE_AND_MARK(LicenceType.ASSAYER_LICENCE),
    ADDITIONAL_ASSAYER_MARK(MarkType.ASSAYERS_MARK),
    PURCHASE_LICENCE_OR_REGISTRATION(LicenceType.PURCHASE_LICENCE, LicenceType.PURCHASE_REGISTRATION),
    ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING(LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING),
    AGREEMENT_TYPE_ONE(AgreementType.AGREEMENT_TYPE_ONE),
    AGREEMENT_TYPE_TWO(AgreementType.AGREEMENT_TYPE_TWO);

    ApplicationStartOption(final RegistrationDetailType... registrationDetailTypes) {
        this.registrationDetailTypes = List.of(registrationDetailTypes);
    }

    private final List<RegistrationDetailType> registrationDetailTypes;

    public static ApplicationStartOption fromRegistrationDetailType(final RegistrationDetailType registrationDetailType) {
        return Stream.of(values())
                     .filter(option -> option.registrationDetailTypes.contains(registrationDetailType))
                     .findFirst()
                     .orElseThrow(() -> new NotValidApplicationStartOptionException(registrationDetailType));
    }

    public Optional<RegistrationDetailType> getUniqueRegistrationDetailType() {
        return registrationDetailTypes.size() == 1 ? Optional.of(registrationDetailTypes.getFirst()) : Optional.empty();
    }

    public RegistrationType registrationType() {
        return registrationDetailTypes.stream()
                .map(RegistrationDetailType::getType)
                .findFirst()
                .orElseThrow();
    }
}
