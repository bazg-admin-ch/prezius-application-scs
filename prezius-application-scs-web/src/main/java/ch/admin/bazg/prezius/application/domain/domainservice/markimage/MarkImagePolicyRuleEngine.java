package ch.admin.bazg.prezius.application.domain.domainservice.markimage;

import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class MarkImagePolicyRuleEngine {

    public static boolean isValid(final RegistrationDetailType registrationDetailType, final MarkImageSourceType sourceType, final UUID markImageSourceRegistrationId) {
        final var rule = MarkImagePolicyRuleRegistry.ruleFor(registrationDetailType);
        return rule.isValid(sourceType, markImageSourceRegistrationId);
    }
}
