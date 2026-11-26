package ch.admin.bazg.prezius.application.domain.domainservice.startoption;

import ch.admin.bazg.prezius.application.domain.valueobject.startoption.StartBlockerType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RequiresUserInputRuleTest {

    @Test
    void whenNestedYesNoOptions_thenReturnCorrectBlockers() {
        final var mainYesOption = new RequiresUserInputRule.Info("question.main.yes");
        final var subNoOption = new RequiresUserInputRule.ApplicationStart(LicenceType.MELTERS_LICENCE);
        final var mainNoOption = new RequiresUserInputRule.Question("question.main.no.question", null, subNoOption);
        final var mainQuestionObject = new RequiresUserInputRule.Question("question.main", mainYesOption, mainNoOption);
        final RequiresUserInputRule ruleUnderTest = new RequiresUserInputRule(mainQuestionObject);

        final var result = ruleUnderTest.check(List.of());

        assertThat(result).isNotEmpty();
        assertThat(result.get().getType()).isEqualTo(StartBlockerType.USER_INPUT_REQUIRED);
        assertThat(result.get().getDetailTypeFilter()).isEmpty();
        final var userInputBlocker = (RequiresUserInputRule.Blocker) result.get();
        assertThat(userInputBlocker.getUserQuestion().questionKey()).isEqualTo("question.main");
        assertThat(((RequiresUserInputRule.Info) userInputBlocker.getUserQuestion().yes()).infoKey()).isEqualTo("question.main.yes");
        final var resultMainNo = (RequiresUserInputRule.Question) userInputBlocker.getUserQuestion().no();
        assertThat(resultMainNo.questionKey()).isEqualTo("question.main.no.question");
        assertThat(resultMainNo.yes()).isNull();
        assertThat(((RequiresUserInputRule.ApplicationStart) resultMainNo.no()).registrationDetailType()).isEqualTo(LicenceType.MELTERS_LICENCE);
    }

}