package ch.admin.bazg.prezius.application.domain.domainservice.startoption;

import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.startoption.StartBlockerType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class UniqueRegistrationRuleTest {

    private static final List<RegistrationDetailType> UNIQUE_REGISTRATION_DETAIL_TYPES = List.of(LicenceType.PURCHASE_REGISTRATION, LicenceType.PURCHASE_LICENCE);
    private final UniqueRegistrationRule ruleUnderTest = new UniqueRegistrationRule(UNIQUE_REGISTRATION_DETAIL_TYPES);

    @Test
    void whenBusinessPartnerNotAlreadyRegisteredUniqueType_thenReturnEmpty() {
        final var registrationReferences = List.of(
                RegistrationReferenceGenerator.generate(r -> r.registrationDetailType(LicenceType.ASSAYER_LICENCE)));

        final var result = ruleUnderTest.check(registrationReferences);

        assertThat(result).isEmpty();
    }

    @Test
    void whenBusinessPartnerAlreadyRegisteredUniqueType_thenReturnBlocker() {
        final var registrationReferences = List.of(
                RegistrationReferenceGenerator.generate(r -> r.registrationDetailType(LicenceType.PURCHASE_REGISTRATION)),
                RegistrationReferenceGenerator.generate(r -> r.registrationDetailType(LicenceType.ASSAYER_LICENCE)));

        final var result = ruleUnderTest.check(registrationReferences);

        assertThat(result).isPresent();
        assertThat(result.get()).isInstanceOf(UniqueRegistrationRule.Blocker.class);
        assertThat(result.get().getType()).isEqualTo(StartBlockerType.ALREADY_REGISTERED);
        assertThat(result.get().getDetailTypeFilter()).containsExactly(LicenceType.PURCHASE_REGISTRATION, LicenceType.PURCHASE_LICENCE);
    }

}