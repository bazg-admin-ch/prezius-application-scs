package ch.admin.bazg.prezius.application.domain.domainservice.startoption;

import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.application.domain.valueobject.startoption.ApplicationStartBlocker;
import ch.admin.bazg.prezius.application.domain.valueobject.startoption.StartBlockerType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import lombok.Getter;

import java.util.List;
import java.util.Optional;

/**
 * Rule that always requires user input by returning a {@link StartBlockerType#USER_INPUT_REQUIRED} blocker.
 * <p>
 * It carries a decision tree defined by a root {@link Question} that the UI can render.
 * The tree supports exactly three option node types:
 * - {@link ApplicationStart}: start a concrete application for a given registration detail type.
 * - {@link Info}: show an informational message (by translation key).
 * - {@link Question}: ask another yes/no question with its own branches.
 * <p>
 * Note: This rule is unconditional — it does not inspect existing registrations. If you need conditional
 * behavior (e.g., ask only when a prerequisite is missing), compose it using an orchestration rule such as
 * {@code OnBlockThenRule} with a guard rule, while keeping this rule pure and deterministic.
 */

public record RequiresUserInputRule(
        Question userQuestion) implements ApplicationStartOptionRule {

    @Override
    public Optional<ApplicationStartBlocker> check(final List<RegistrationReference> ignore) {
        return Optional.of(new Blocker(userQuestion));
    }

    @Getter
    public static class Blocker extends ApplicationStartBlocker {
        Question userQuestion;

        public Blocker(final Question userQuestion) {
            super(StartBlockerType.USER_INPUT_REQUIRED);
            this.userQuestion = userQuestion;
        }

    }

    // Sealed hierarchy to express the three allowed user option types
    public sealed interface UserOption permits ApplicationStart, Info, Question {}

    // Option that starts an application
    public record ApplicationStart(RegistrationDetailType registrationDetailType) implements UserOption {}

    // Option that just shows an information (key references translatable text)
    public record Info(String infoKey) implements UserOption {}

    // Option that requires another question with its own yes/no branches
    public record Question(String questionKey, UserOption yes, UserOption no) implements UserOption {}

}
