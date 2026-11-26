package ch.admin.bazg.prezius.application.domain.domainservice.markimage;

import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MarkImagePolicyRuleEngineTest {

    @ParameterizedTest
    @CsvSource(value = {
            "RESPONSIBILITY_MARK, UPLOAD, null, true",
            "RESPONSIBILITY_MARK, UPLOAD, f31327c0-0da3-482c-a181-05a7de4b1ac1, false",
            "RESPONSIBILITY_MARK, FROM_EXISTING_REGISTRATION, null, false",
            "RESPONSIBILITY_MARK, FROM_EXISTING_REGISTRATION, f31327c0-0da3-482c-a181-05a7de4b1ac1, false",
            "RESPONSIBILITY_MARK, null, f31327c0-0da3-482c-a181-05a7de4b1ac1, false",

            "INDIVIDUAL_MELTERS_LICENCE, UPLOAD, null, true",
            "INDIVIDUAL_MELTERS_LICENCE, UPLOAD, f31327c0-0da3-482c-a181-05a7de4b1ac1, false",
            "INDIVIDUAL_MELTERS_LICENCE, FROM_EXISTING_REGISTRATION, null, false",
            "INDIVIDUAL_MELTERS_LICENCE, FROM_EXISTING_REGISTRATION, f31327c0-0da3-482c-a181-05a7de4b1ac1, true",
            "INDIVIDUAL_MELTERS_LICENCE, null, f31327c0-0da3-482c-a181-05a7de4b1ac1, false",

            "INDIVIDUAL_MELTERS_MARK, UPLOAD, null, true",
            "INDIVIDUAL_MELTERS_MARK, UPLOAD, f31327c0-0da3-482c-a181-05a7de4b1ac1, false",
            "INDIVIDUAL_MELTERS_MARK, FROM_EXISTING_REGISTRATION, null, false",
            "INDIVIDUAL_MELTERS_MARK, FROM_EXISTING_REGISTRATION, f31327c0-0da3-482c-a181-05a7de4b1ac1, true",
            "INDIVIDUAL_MELTERS_MARK, null, f31327c0-0da3-482c-a181-05a7de4b1ac1, false",

            "AGREEMENT_TYPE_ONE, null, null, true",
            "AGREEMENT_TYPE_ONE, UPLOAD, null, false",
            "AGREEMENT_TYPE_ONE, null, f31327c0-0da3-482c-a181-05a7de4b1ac1, false",
            "PURCHASE_REGISTRATION, null, null, true",
            "PURCHASE_REGISTRATION, UPLOAD, null, false",
            "PURCHASE_REGISTRATION, null, f31327c0-0da3-482c-a181-05a7de4b1ac1, false",
    }, nullValues = "null")
    void whenCalled_returnIfItIsValid(
            final RegistrationDetailType registrationDetailType,
            final MarkImageSourceType sourceType,
            final UUID markImageSourceRegistrationId,
            final boolean expectedIsValid) {
        final var result = MarkImagePolicyRuleEngine.isValid(registrationDetailType, sourceType, markImageSourceRegistrationId);

        assertThat(result).isEqualTo(expectedIsValid);
    }
}