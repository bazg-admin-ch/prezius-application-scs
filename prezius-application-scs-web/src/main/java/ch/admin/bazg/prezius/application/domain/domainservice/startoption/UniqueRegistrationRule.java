package ch.admin.bazg.prezius.application.domain.domainservice.startoption;

import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.application.domain.valueobject.startoption.ApplicationStartBlocker;
import ch.admin.bazg.prezius.application.domain.valueobject.startoption.StartBlockerType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import lombok.Getter;

import java.util.List;
import java.util.Optional;

/**
 * Rule that blocks starting an application if the business partner already holds any registration
 * from the provided list of unique registration detail types.
 * <p>
 * Behavior:
 * - If at least one of {@code uniqueRegistrationDetailTypes} is present among the existing registrations,
 *   this rule returns a blocker with {@link StartBlockerType#ALREADY_REGISTERED}.
 * - If none are present, this rule returns {@code Optional.empty()} (no block).
 *
 * Typical usage: prevent starting an application that would duplicate a mutually exclusive or
 * already-completed registration.
 *
 * @param uniqueRegistrationDetailTypes the set/list of registration detail types considered mutually exclusive/unique
 */

public record UniqueRegistrationRule(List<RegistrationDetailType> uniqueRegistrationDetailTypes) implements ApplicationStartOptionRule {

    @Override
    public Optional<ApplicationStartBlocker> check(final List<RegistrationReference> businessPartnerRegistrations) {
        final var hasUniqueRegistration = businessPartnerRegistrations
                                               .stream()
                                               .anyMatch(registration -> uniqueRegistrationDetailTypes.contains(registration.getRegistrationDetailType()));
        return hasUniqueRegistration
                ? Optional.of(new Blocker(uniqueRegistrationDetailTypes))
                : Optional.empty();
    }

    @Getter
    public static class Blocker extends ApplicationStartBlocker {

        public Blocker(final List<RegistrationDetailType> detailTypeFilter) {
            super(StartBlockerType.ALREADY_REGISTERED, detailTypeFilter);
        }

    }
}
