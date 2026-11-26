package ch.admin.bazg.prezius.application.domain.domainservice.markimage;

import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Set;

import static ch.admin.bazg.prezius.common.domain.register.AgreementType.AGREEMENT_TYPE_ONE;
import static ch.admin.bazg.prezius.common.domain.register.AgreementType.AGREEMENT_TYPE_TWO;
import static ch.admin.bazg.prezius.common.domain.register.LicenceType.INDIVIDUAL_MELTERS_LICENCE;
import static ch.admin.bazg.prezius.common.domain.register.LicenceType.PURCHASE_REGISTRATION;
import static ch.admin.bazg.prezius.common.domain.register.MarkType.INDIVIDUAL_MELTERS_MARK;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class MarkImagePolicyRuleRegistry {

    public static MarkImagePolicyRule ruleFor(final RegistrationDetailType registrationDetailType) {
        return switch (registrationDetailType) {
            case INDIVIDUAL_MELTERS_LICENCE, INDIVIDUAL_MELTERS_MARK -> MarkImagePolicyRule.applicable(Set.of(MarkImageSourceType.UPLOAD, MarkImageSourceType.FROM_EXISTING_REGISTRATION));
            case AGREEMENT_TYPE_ONE, AGREEMENT_TYPE_TWO, PURCHASE_REGISTRATION -> MarkImagePolicyRule.notApplicable();
            default -> MarkImagePolicyRule.applicable(Set.of(MarkImageSourceType.UPLOAD));
        };
    }
}
