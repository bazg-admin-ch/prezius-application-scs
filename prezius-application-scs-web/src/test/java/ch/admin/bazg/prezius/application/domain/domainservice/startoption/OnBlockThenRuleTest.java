package ch.admin.bazg.prezius.application.domain.domainservice.startoption;

import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.startoption.StartBlockerType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class OnBlockThenRuleTest {

    @Test
    void whenGuardDoesNotBlock_thenReturnEmpty() {
        final var guard = new RequiresRegistrationRule(LicenceType.ASSAYER_LICENCE);
        final List<RegistrationReference> registrations =
                List.of(RegistrationReferenceGenerator.generate(r -> r.registrationDetailType(LicenceType.ASSAYER_LICENCE)));

        final var ruleUnderTest = new OnBlockThenRule(guard, null);

        final var result = ruleUnderTest.check(registrations);

        assertThat(result).isEmpty();
    }

    @Test
    void whenGuardBlocks_thenReturnThenRuleBlocker() {
        final var guard = new RequiresRegistrationRule(LicenceType.ASSAYER_LICENCE);
        final var question = new RequiresUserInputRule.Question(
                "question.test",
                new RequiresUserInputRule.Info("yes"),
                new RequiresUserInputRule.Info("no")
        );
        final var thenRule = new RequiresUserInputRule(question);

        final var ruleUnderTest = new OnBlockThenRule(guard, thenRule);

        final var result = ruleUnderTest.check(List.of());

        assertThat(result).isPresent();
        assertThat(result.get().getType()).isEqualTo(StartBlockerType.USER_INPUT_REQUIRED);
    }

    @Test
    void whenGuardBlocks_butThenRuleReturnsEmpty_thenReturnEmpty() {
        final var guard = new RequiresRegistrationRule(LicenceType.ASSAYER_LICENCE);
        final ApplicationStartOptionRule thenRule = input -> Optional.empty();
        final var ruleUnderTest = new OnBlockThenRule(guard, thenRule);

        final var result = ruleUnderTest.check(List.of());

        assertThat(result).isEmpty();
    }


}