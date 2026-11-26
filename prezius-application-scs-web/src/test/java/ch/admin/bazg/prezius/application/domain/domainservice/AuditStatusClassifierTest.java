package ch.admin.bazg.prezius.application.domain.domainservice;

import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AuditStatusClassifierTest {

    @Test
    void givenMeltersLicenceNewRegistration_whenClassify_thenReturnPending() {
        final var result = AuditStatusClassifier.classify(ApplicationType.NEW_REGISTRATION, LicenceType.MELTERS_LICENCE);

        assertThat(result).isEqualTo(AuditStatus.PENDING);
    }

    @Test
    void givenAssayerLicenceNewRegistration_whenClassify_thenReturnPending() {
        final var result = AuditStatusClassifier.classify(ApplicationType.NEW_REGISTRATION, LicenceType.ASSAYER_LICENCE);

        assertThat(result).isEqualTo(AuditStatus.PENDING);
    }

    @Test
    void givenMeltersMarkNewRegistration_whenClassify_thenReturnNotNeeded() {
        final var result = AuditStatusClassifier.classify(ApplicationType.NEW_REGISTRATION, MarkType.MELTERS_MARK);

        assertThat(result).isEqualTo(AuditStatus.NOT_NEEDED);
    }

    @Test
    void givenAssayersMarkNewRegistration_whenClassify_thenReturnNotNeeded() {
        final var result = AuditStatusClassifier.classify(ApplicationType.NEW_REGISTRATION, MarkType.ASSAYERS_MARK);

        assertThat(result).isEqualTo(AuditStatus.NOT_NEEDED);
    }

    @Test
    void givenMeltersLicenceRenewal_whenClassify_thenReturnPending() {
        final var result = AuditStatusClassifier.classify(ApplicationType.RENEWAL, LicenceType.MELTERS_LICENCE);

        assertThat(result).isEqualTo(AuditStatus.PENDING);
    }

    @Test
    void givenAssayerLicenceRenewal_whenClassify_thenReturnNotNeeded() {
        final var result = AuditStatusClassifier.classify(ApplicationType.RENEWAL, LicenceType.ASSAYER_LICENCE);

        assertThat(result).isEqualTo(AuditStatus.NOT_NEEDED);
    }

    @Test
    void givenMeltersMarkRenewal_whenClassify_thenReturnNotNeeded() {
        final var result = AuditStatusClassifier.classify(ApplicationType.RENEWAL, MarkType.MELTERS_MARK);

        assertThat(result).isEqualTo(AuditStatus.NOT_NEEDED);
    }

    @Test
    void givenMeltersLicenceDeletion_whenClassify_thenReturnNotNeeded() {
        final var result = AuditStatusClassifier.classify(ApplicationType.DELETION, LicenceType.MELTERS_LICENCE);

        assertThat(result).isEqualTo(AuditStatus.NOT_NEEDED);
    }

    @Test
    void givenAssayerLicenceDeletion_whenClassify_thenReturnNotNeeded() {
        final var result = AuditStatusClassifier.classify(ApplicationType.DELETION, LicenceType.ASSAYER_LICENCE);

        assertThat(result).isEqualTo(AuditStatus.NOT_NEEDED);
    }
}
