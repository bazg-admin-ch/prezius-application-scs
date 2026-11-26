package ch.admin.bazg.prezius.application.domain.valueobject;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserTypeTest {

    @Test
    // needed for test coverage, when enums are used, this can be deleted
    void valueOf_whenCalledWithEachEnumName_returnsSameConstant() {
        for (final var option : UserType.values()) {
            final var byName = UserType.valueOf(option.name());
            assertThat(byName).isSameAs(option);
        }
    }
}