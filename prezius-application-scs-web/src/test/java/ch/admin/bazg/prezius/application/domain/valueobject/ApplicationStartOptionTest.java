package ch.admin.bazg.prezius.application.domain.valueobject;

import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class ApplicationStartOptionTest {

    @Test
    void getUniqueRegistrationDetailType_whenUnique_thenReturnIt() {
        final var result = ApplicationStartOption.COLLECTIVE_RESPONSIBILITY_MARK.getUniqueRegistrationDetailType();

        assertThat(result)
                .isNotEmpty()
                .contains(MarkType.COLLECTIVE_RESPONSIBILITY_MARK);
    }

    @Test
    void getUniqueRegistrationDetailType_whenNotUnique_thenReturnEmpty() {
        final var result = ApplicationStartOption.PURCHASE_LICENCE_OR_REGISTRATION.getUniqueRegistrationDetailType();

        assertThat(result).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
            "RESPONSIBILITY_MARK, MARK",
            "COLLECTIVE_RESPONSIBILITY_MARK, MARK",
            "MELTERS_LICENCE_AND_MARK, LICENCE",
            "ADDITIONAL_MELTERS_MARK, MARK",
            "INDIVIDUAL_MELTERS_LICENCE_AND_MARK, LICENCE",
            "ADDITIONAL_INDIVIDUAL_MELTERS_MARK, MARK",
            "ASSAYER_LICENCE_AND_MARK, LICENCE",
            "ADDITIONAL_ASSAYER_MARK, MARK",
            "PURCHASE_LICENCE_OR_REGISTRATION, LICENCE",
            "ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING, LICENCE",
            "AGREEMENT_TYPE_ONE, AGREEMENT",
            "AGREEMENT_TYPE_TWO, AGREEMENT"
    })
    void registrationType_whenCalled_thenReturnCorrectType(final ApplicationStartOption startOption, final RegistrationType expectedRegistrationType) {
        assertThat(startOption.registrationType()).isEqualTo(expectedRegistrationType);
    }

    @ParameterizedTest(name = "when detailType={0}, then return option={1}")
    @MethodSource("fromRegistrationDetailTypeArguments")
    void fromRegistrationDetailType_returnsOwningOption(
            final RegistrationDetailType detailType,
            final ApplicationStartOption expectedOption
                                                       ) {
        assertThat(ApplicationStartOption.fromRegistrationDetailType(detailType))
                .isEqualTo(expectedOption);
    }

    private static Stream<Arguments> fromRegistrationDetailTypeArguments() {
        return Stream.of(ApplicationStartOption.values())
                     .flatMap(option -> option.getRegistrationDetailTypes()
                                              .stream()
                                              .map(detailType -> Arguments.of(detailType, option)));
    }
}