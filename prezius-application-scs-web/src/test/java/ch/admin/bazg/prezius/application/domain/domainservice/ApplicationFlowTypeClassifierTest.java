package ch.admin.bazg.prezius.application.domain.domainservice;

import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationFlowType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ApplicationFlowTypeClassifierTest {

    @Test
    void givenPurchaseRegistrationNewRegistration_whenClassify_thenReturnShortFlow() {
        final var result = ApplicationFlowTypeClassifier.classify(ApplicationType.NEW_REGISTRATION, LicenceType.PURCHASE_REGISTRATION);

        assertThat(result).isEqualTo(ApplicationFlowType.SHORT);
    }

    @Test
    void givenResponsibilityMarkNewRegistration_whenClassify_thenReturnFullFlow() {
        final var result = ApplicationFlowTypeClassifier.classify(ApplicationType.NEW_REGISTRATION, MarkType.RESPONSIBILITY_MARK);

        assertThat(result).isEqualTo(ApplicationFlowType.FULL);
    }

    @Test
    void givenPurchaseLicenceNewRegistration_whenClassify_thenReturnShortFlow() {
        final var result = ApplicationFlowTypeClassifier.classify(ApplicationType.NEW_REGISTRATION, LicenceType.PURCHASE_LICENCE);

        assertThat(result).isEqualTo(ApplicationFlowType.SHORT);
    }

    @Test
    void givenAdditionalLicenceForTradingInBankingNewRegistration_whenClassify_thenReturnShortFlow() {
        final var result = ApplicationFlowTypeClassifier.classify(ApplicationType.NEW_REGISTRATION, LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING);

        assertThat(result).isEqualTo(ApplicationFlowType.SHORT);
    }

    @Test
    void givenRenewal_whenClassify_thenReturnShortFlow() {
        final var result = ApplicationFlowTypeClassifier.classify(ApplicationType.RENEWAL, MarkType.RESPONSIBILITY_MARK);

        assertThat(result).isEqualTo(ApplicationFlowType.SHORT);
    }

    @Test
    void givenDeletion_whenClassify_thenReturnDeletionFlow() {
        final var result = ApplicationFlowTypeClassifier.classify(ApplicationType.DELETION, MarkType.RESPONSIBILITY_MARK);

        assertThat(result).isEqualTo(ApplicationFlowType.DELETION);
    }
}
