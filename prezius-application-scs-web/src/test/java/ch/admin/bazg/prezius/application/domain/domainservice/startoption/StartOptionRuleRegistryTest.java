package ch.admin.bazg.prezius.application.domain.domainservice.startoption;

import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StartOptionRuleRegistryTest {

    @Test
    void rulesFor_whenWithAdditionalAssayerMark_thenReturnOneRule() {

        final var rules = StartOptionRuleRegistry.rulesFor(ApplicationStartOption.ADDITIONAL_ASSAYER_MARK);

        assertThat(rules).hasSize(1);
        assertThat(rules.getFirst()).isInstanceOf(RequiresRegistrationRule.class);
        assertThat(((RequiresRegistrationRule) rules.getFirst()).requiredDetailType()).isEqualTo(LicenceType.ASSAYER_LICENCE);
    }

    @Test
    void rulesFor_whenWithResponsibilityMark_thenReturnNoRule() {

        final var rules = StartOptionRuleRegistry.rulesFor(ApplicationStartOption.RESPONSIBILITY_MARK);

        assertThat(rules).isEmpty();
    }

}