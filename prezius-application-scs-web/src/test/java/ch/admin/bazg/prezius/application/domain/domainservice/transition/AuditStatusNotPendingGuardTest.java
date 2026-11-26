package ch.admin.bazg.prezius.application.domain.domainservice.transition;

import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.AuditStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class AuditStatusNotPendingGuardTest {

    private final AuditStatusNotPendingGuard guardUnderTest = new AuditStatusNotPendingGuard();

    @ParameterizedTest
    @EnumSource(value = AuditStatus.class, names = "PENDING", mode = EnumSource.Mode.EXCLUDE)
    void givenNonPendingAuditStatus_whenDecisionDetermined_thenTransitionIsAllowed(final AuditStatus auditStatus) {
        final var application = ApplicationGenerator.generate(builder -> builder.auditStatus(auditStatus));

        final var result = guardUnderTest.determineDecision(application, null);

        assertThat(result.isAllowed()).isTrue();
        assertThat(result.violatedReasonType()).isNull();
    }

    @Test
    void givenPendingAuditStatus_whenDecisionDetermined_thenTransitionIsDenied() {
        final var application = ApplicationGenerator.generate(builder -> builder.auditStatus(AuditStatus.PENDING));

        final var result = guardUnderTest.determineDecision(application, null);

        assertThat(result.isAllowed()).isFalse();
        assertThat(result.violatedReasonType()).isEqualTo(TransitionGuard.ViolatedReasonType.AUDIT_PENDING);
        assertThat(result.missingDocuments()).isEmpty();
    }
}
