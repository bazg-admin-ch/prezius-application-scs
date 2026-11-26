package ch.admin.bazg.prezius.application.domain.domainservice.startoption;

import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.application.domain.valueobject.startoption.ApplicationStartBlocker;

import java.util.List;
import java.util.Optional;

/**
 * Runs 'thenRule' only if 'guard' produces a blocker; otherwise returns empty.
 */
record OnBlockThenRule(
        ApplicationStartOptionRule guard,
        ApplicationStartOptionRule thenRule

) implements ApplicationStartOptionRule {

    @Override
    public Optional<ApplicationStartBlocker> check(final List<RegistrationReference> businessPartnerRegistrations) {
        final var guardResult = guard.check(businessPartnerRegistrations);
        if (guardResult.isPresent()) {
            return thenRule.check(businessPartnerRegistrations);
        }
        return Optional.empty();

    }

}
