package ch.admin.bazg.prezius.application.domain.domainservice.startoption;

import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.startoption.StartBlockerType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RequiresRegistrationRuleTest {

    private static final RegistrationDetailType REQUIRED_REGISTRATION_DETAIL_TYPE = LicenceType.MELTERS_LICENCE;
    private final RequiresRegistrationRule ruleUnderTest = new RequiresRegistrationRule(REQUIRED_REGISTRATION_DETAIL_TYPE);

    @Test
    void whenBusinessPartnerHasRequiredRegistration_thenReturnEmpty() {
        final var registrationReferences = List.of(
                RegistrationReferenceGenerator.generate(r -> r.registrationDetailType(REQUIRED_REGISTRATION_DETAIL_TYPE)),
                RegistrationReferenceGenerator.generate(r -> r.registrationDetailType(LicenceType.ASSAYER_LICENCE)));

        final var result = ruleUnderTest.check(registrationReferences);

        assertThat(result).isEmpty();
    }

    @Test
    void whenBusinessPartnerDoesNotHaveRequiredRegistration_thenReturnRegistrationReference() {
        final var registrationReferences = List.of(
                RegistrationReferenceGenerator.generate(r -> r.registrationDetailType(LicenceType.ASSAYER_LICENCE)));

        final var result = ruleUnderTest.check(registrationReferences);

        assertThat(result).isPresent();
        assertThat(result.get()).isInstanceOf(RequiresRegistrationRule.Blocker.class);
        assertThat(result.get().getType()).isEqualTo(StartBlockerType.MISSING_REQUIRED_REGISTRATION);
        assertThat(result.get().getDetailTypeFilter()).isEmpty();
        final var requiresRegistrationBlocker = (RequiresRegistrationRule.Blocker) result.get();
        assertThat(requiresRegistrationBlocker.getMissingRegistrationDetailType()).isEqualTo(REQUIRED_REGISTRATION_DETAIL_TYPE);
    }

}