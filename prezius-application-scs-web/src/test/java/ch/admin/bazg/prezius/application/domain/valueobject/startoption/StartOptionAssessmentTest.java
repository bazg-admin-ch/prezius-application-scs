package ch.admin.bazg.prezius.application.domain.valueobject.startoption;

import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class StartOptionAssessmentTest {

    @Test
    void ok_whenCalled_returnNewStartableAssessment() {
        final var startOption = ApplicationStartOption.ASSAYER_LICENCE_AND_MARK;

        final var result = StartOptionAssessment.ok(startOption);

        assertThat(result.startable()).isTrue();
        assertThat(result.startOption()).isEqualTo(startOption);
        assertThat(result.uniqueRegistrationDetailType()).isEqualTo(LicenceType.ASSAYER_LICENCE);
        assertThat(result.registrationType()).isEqualTo(RegistrationType.LICENCE);
        assertThat(result.blocker()).isNull();
        assertThat(result.existingRegistration()).isNull();
    }

    @Test
    void blocked_whenCalledWithNonUniqueRegistrationDetailTypeAndDetailTypeFilter_returnNewStartableAssessmentWithFilteredExistingRegistrations() {
        final var startOption = ApplicationStartOption.PURCHASE_LICENCE_OR_REGISTRATION;
        final var registrationPurchaseLicence = RegistrationReferenceGenerator.generate(r -> r.registrationDetailType(LicenceType.PURCHASE_LICENCE));
        final var registrationPurchaseRegistration = RegistrationReferenceGenerator.generate(r -> r.registrationDetailType(LicenceType.PURCHASE_REGISTRATION));
        final var registrationRespMark = RegistrationReferenceGenerator.generate(r -> r.registrationDetailType(MarkType.RESPONSIBILITY_MARK));
        final var blocker = new TestBocker(LicenceType.PURCHASE_LICENCE);

        final var result = StartOptionAssessment.blocked(
                startOption,
                RegistrationType.LICENCE,
                blocker,
                List.of(registrationPurchaseRegistration, registrationPurchaseLicence, registrationRespMark));

        assertThat(result.startable()).isFalse();
        assertThat(result.startOption()).isEqualTo(startOption);
        assertThat(result.uniqueRegistrationDetailType()).isNull();
        assertThat(result.registrationType()).isEqualTo(RegistrationType.LICENCE);
        assertThat(result.blocker()).isEqualTo(blocker);
        assertThat(result.existingRegistration()).isEqualTo(registrationPurchaseLicence);
    }

    @Test
    void blocked_whenCalledWithUniqueRegistrationDetailType_returnNewStartableAssessment() {
        final var startOption = ApplicationStartOption.ADDITIONAL_MELTERS_MARK;
        final var blocker = new TestBocker();

        final var result = StartOptionAssessment.blocked(startOption, RegistrationType.MARK, blocker, List.of(RegistrationReferenceGenerator.generate()));

        assertThat(result.startable()).isFalse();
        assertThat(result.startOption()).isEqualTo(startOption);
        assertThat(result.uniqueRegistrationDetailType()).isEqualTo(MarkType.MELTERS_MARK);
        assertThat(result.registrationType()).isEqualTo(RegistrationType.MARK);
        assertThat(result.blocker()).isEqualTo(blocker);
        assertThat(result.existingRegistration()).isNull();
    }

    static class TestBocker extends ApplicationStartBlocker {
        public TestBocker(final RegistrationDetailType detailTypeFilter) {
            super(StartBlockerType.ALREADY_REGISTERED, List.of(detailTypeFilter));
        }
        public TestBocker() {
            super(StartBlockerType.ALREADY_REGISTERED, List.of());
        }
    }

}