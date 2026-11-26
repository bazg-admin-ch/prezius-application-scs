package ch.admin.bazg.prezius.application.domain.domainservice.transition;

import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ActorTypeGuardTest {

    @Test
    void whenActorTypeMatches_thenReturnAllowed() {
        final var guardUnderTest = new ActorTypeGuard(ActorType.SYSTEM, ActorType.BUSINESS_PARTNER);

        final var result = guardUnderTest.determineDecision(null, ActorType.BUSINESS_PARTNER);

        assertThat(result.isAllowed()).isTrue();
        assertThat(result.violatedReasonType()).isNull();
        assertThat(result.missingDocuments()).isEmpty();
    }

    @Test
    void whenActorTypeDoesNotMatch_thenReturnNotAllowed() {
        final var guardUnderTest = new ActorTypeGuard(ActorType.BUSINESS_PARTNER);

        final var result = guardUnderTest.determineDecision(null, ActorType.EMPLOYEE_EMK);

        assertThat(result.isAllowed()).isFalse();
        assertThat(result.violatedReasonType()).isEqualTo(TransitionGuard.ViolatedReasonType.WRONG_ACTOR_TYPE);
        assertThat(result.missingDocuments()).isEmpty();
    }

}