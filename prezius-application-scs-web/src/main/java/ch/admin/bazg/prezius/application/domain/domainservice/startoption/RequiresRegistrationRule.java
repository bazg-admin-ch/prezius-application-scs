package ch.admin.bazg.prezius.application.domain.domainservice.startoption;

import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.application.domain.valueobject.startoption.ApplicationStartBlocker;
import ch.admin.bazg.prezius.application.domain.valueobject.startoption.StartBlockerType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import lombok.Getter;

import java.util.List;
import java.util.Optional;

/**
 * Rule that enforces the presence of a specific registration detail type for a business partner.
 * <p>
 * Behavior:
 * - If the business partner has the required registration detail type, this rule does not block (returns Optional.empty()).
 * - If it is missing, this rule blocks with StartBlockerType.MISSING_REQUIRED_REGISTRATION and
 *   exposes the missing type via {@link RequiresRegistrationRule.Blocker#getMissingRegistrationDetailType()}.
 */

public record RequiresRegistrationRule(RegistrationDetailType requiredDetailType) implements ApplicationStartOptionRule {

    @Override
    public Optional<ApplicationStartBlocker> check(final List<RegistrationReference> businessPartnerRegistrations) {
        final var hasRequiredRegistration = businessPartnerRegistrations
                                                 .stream().anyMatch(registration -> registration.getRegistrationDetailType().equals(requiredDetailType));
        return hasRequiredRegistration
                ? Optional.empty()
                : Optional.of(new Blocker(requiredDetailType));
    }

    @Getter
    public static class Blocker extends ApplicationStartBlocker {

        private final RegistrationDetailType missingRegistrationDetailType;

        public Blocker(final RegistrationDetailType missingRegistrationDetailType) {
            super(StartBlockerType.MISSING_REQUIRED_REGISTRATION);
            this.missingRegistrationDetailType = missingRegistrationDetailType;
        }

    }
}
