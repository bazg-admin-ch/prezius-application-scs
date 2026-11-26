package ch.admin.bazg.prezius.application.domain.valueobject.startoption;

import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;

import java.util.List;

public record StartOptionAssessment(
        ApplicationStartOption startOption,
        // states if there is a clear startable registration detail type. If it depends on the user input this field is null
        RegistrationDetailType uniqueRegistrationDetailType,
        // needed in case there is no clear registrationDetailType
        RegistrationType registrationType,
        boolean startable,
        ApplicationStartBlocker blocker,
        RegistrationReference existingRegistration
) {

    public static StartOptionAssessment ok(final ApplicationStartOption startOption) {
        // for startable options there is always a unique registrationDetailType
        final var uniqueRegistrationDetailType = startOption.getUniqueRegistrationDetailType().orElseThrow();
        return new StartOptionAssessment(
                startOption, uniqueRegistrationDetailType, startOption.registrationType(),
                true, null,
                null
        );
    }

    public static StartOptionAssessment blocked(
            final ApplicationStartOption startOption,
            final RegistrationType registrationType,
            final ApplicationStartBlocker blocker,
            final List<RegistrationReference> existingRegistrations) {
        final var uniqueRegistrationDetailType = startOption.getUniqueRegistrationDetailType().orElse(null);
        final var filteredRegistration = existingRegistrations.stream()
                .filter(registration -> blocker.getDetailTypeFilter().contains(registration.getRegistrationDetailType()))
                .findFirst()
                .orElse(null);
        return new StartOptionAssessment(
                startOption, uniqueRegistrationDetailType, registrationType,
                false, blocker,
                filteredRegistration
        );
    }
}
