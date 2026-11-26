package ch.admin.bazg.prezius.application.domain.domainservice.transition;

import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class InvoiceNotPaidGuardTest {

    private final InvoiceNotPaidGuard guardUnderTest = new InvoiceNotPaidGuard();

    @Test
    void whenApplicationIsNotPaid_thenReturnAllowed() {
        final var notPaidApplication = ApplicationGenerator.generate(a -> a.paidAt(null));

        final var result = guardUnderTest.determineDecision(notPaidApplication, null);

        assertThat(result.isAllowed()).isTrue();
        assertThat(result.violatedReasonType()).isNull();
        assertThat(result.missingDocuments()).isEmpty();
    }

    @Test
    void whenApplicationIsPaid_thenReturnNotAllowed() {
        final var paidApplication = ApplicationGenerator.generate(a -> a.paidAt(Instant.now()));

        final var result = guardUnderTest.determineDecision(paidApplication, null);

        assertThat(result.isAllowed()).isFalse();
        assertThat(result.violatedReasonType()).isEqualTo(TransitionGuard.ViolatedReasonType.INVOICE_ALREADY_PAID);
        assertThat(result.missingDocuments()).isEmpty();
    }
}