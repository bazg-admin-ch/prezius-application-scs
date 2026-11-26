package ch.admin.bazg.prezius.application.domain.domainservice.startoption;

import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption;
import ch.admin.bazg.prezius.application.domain.valueobject.startoption.StartOptionAssessment;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class StartOptionRuleEngine {

    public static StartOptionAssessment assess(final ApplicationStartOption option, final List<RegistrationReference> existingRegistrations) {
        return StartOptionRuleRegistry.rulesFor(option).stream()
                .map(rule -> rule.check(existingRegistrations))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .findFirst()
                .map(blocker -> StartOptionAssessment.blocked(option, option.registrationType(), blocker, existingRegistrations))
                .orElseGet(() -> StartOptionAssessment.ok(option));
    }

    public static Optional<UUID> resolveRequiredRegistrationId(final ApplicationStartOption option, final List<RegistrationReference> existingRegistrations) {
        return StartOptionRuleRegistry.rulesFor(option).stream()
                .map(StartOptionRuleEngine::findRequiresRegistrationRule)
                .flatMap(Optional::stream)
                .findFirst()
                .flatMap(rule -> existingRegistrations.stream()
                        .filter(reg -> reg.getRegistrationDetailType().equals(rule.requiredDetailType()))
                        .map(RegistrationReference::getRegistrationId)
                        .findFirst());
    }

    private static Optional<RequiresRegistrationRule> findRequiresRegistrationRule(final ApplicationStartOptionRule rule) {
        return switch (rule) {
            case RequiresRegistrationRule requiresRegistrationRule -> Optional.of(requiresRegistrationRule);
            case OnBlockThenRule onBlockThenRule -> findRequiresRegistrationRule(onBlockThenRule.guard());
            default -> Optional.empty();
        };
    }
}