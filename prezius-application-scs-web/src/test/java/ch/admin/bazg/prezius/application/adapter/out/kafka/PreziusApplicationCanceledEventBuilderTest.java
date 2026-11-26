package ch.admin.bazg.prezius.application.adapter.out.kafka;

import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.common.AvroWhitelistExtension;
import ch.admin.bazg.prezius.event.application.canceled.v1.PreziusApplicationCanceledEvent;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(AvroWhitelistExtension.class)
class PreziusApplicationCanceledEventBuilderTest {

    @Test
    void whenApplicationIsNull_thenThrowException() {
        final var eventBuilder = PreziusApplicationCanceledEventBuilder
                .create()
                .idempotenceId("test-id")
                .previousStatus(ApplicationStatus.SUBMITTED);
        assertThatThrownBy(eventBuilder::build)
                .isInstanceOf(AvroMessageBuilderException.class)
                .hasMessageContaining("PreziusApplicationCanceledEvent.application");
    }

    @Test
    void whenPreviousStatusIsNull_thenThrowException() {
        final var application = ApplicationGenerator.generate();
        final var eventBuilder = PreziusApplicationCanceledEventBuilder
                .create()
                .idempotenceId("test-id")
                .application(application);
        assertThatThrownBy(eventBuilder::build)
                .isInstanceOf(AvroMessageBuilderException.class)
                .hasMessageContaining("PreziusApplicationCanceledEvent.previousStatus");
    }

    @Test
    void whenApplicationAndPreviousStatusAreValid_thenBuildEvent() {
        final var application = ApplicationGenerator.generate();
        final String idempotenceId = application.getId().toString() + "-canceled";

        final PreziusApplicationCanceledEvent event = PreziusApplicationCanceledEventBuilder
                .create()
                .idempotenceId(idempotenceId)
                .application(application)
                .previousStatus(ApplicationStatus.SUBMITTED)
                .build();

        assertThat(event).isNotNull();
        assertThat(event.getIdentity().getIdempotenceId()).isEqualTo(idempotenceId);
        assertThat(event.getReferences().getApplicationReference().getApplicationId()).isEqualTo(application.getId().toString());
        assertThat(event.getReferences().getApplicationReference().getApplicationBusinessId()).isEqualTo(application.getBusinessId());
    }

    @Test
    void whenPreviousStatusIsSubmitted_thenAcceptedIsFalse() {
        final var application = ApplicationGenerator.generateWithStatus(ApplicationStatus.CANCELLED);
        final String idempotenceId = application.getId().toString() + "-canceled";

        final PreziusApplicationCanceledEvent event = PreziusApplicationCanceledEventBuilder
                .create()
                .idempotenceId(idempotenceId)
                .application(application)
                .previousStatus(ApplicationStatus.SUBMITTED)
                .build();

        assertThat(event.getReferences().getApplicationReference().getAccepted()).isFalse();
    }

    @Test
    void whenPreviousStatusIsAwaitingCustomerAction_thenAcceptedIsTrue() {
        final var application = ApplicationGenerator.generateWithStatus(ApplicationStatus.CANCELLED);
        final String idempotenceId = application.getId().toString() + "-canceled";

        final PreziusApplicationCanceledEvent event = PreziusApplicationCanceledEventBuilder
                .create()
                .idempotenceId(idempotenceId)
                .application(application)
                .previousStatus(ApplicationStatus.AWAITING_CUSTOMER_ACTION)
                .build();

        assertThat(event.getReferences().getApplicationReference().getAccepted()).isTrue();
    }

    @Test
    void whenPreviousStatusIsAwaitingPayment_thenAcceptedIsTrue() {
        final var application = ApplicationGenerator.generateWithStatus(ApplicationStatus.CANCELLED);
        final String idempotenceId = application.getId().toString() + "-canceled";

        final PreziusApplicationCanceledEvent event = PreziusApplicationCanceledEventBuilder
                .create()
                .idempotenceId(idempotenceId)
                .application(application)
                .previousStatus(ApplicationStatus.AWAITING_PAYMENT)
                .build();

        assertThat(event.getReferences().getApplicationReference().getAccepted()).isTrue();
    }

    @Test
    void whenPreviousStatusIsDraft_thenAcceptedIsFalse() {
        final var application = ApplicationGenerator.generateWithStatus(ApplicationStatus.CANCELLED);
        final String idempotenceId = application.getId().toString() + "-canceled";

        final PreziusApplicationCanceledEvent event = PreziusApplicationCanceledEventBuilder
                .create()
                .idempotenceId(idempotenceId)
                .application(application)
                .previousStatus(ApplicationStatus.DRAFT)
                .build();

        assertThat(event.getReferences().getApplicationReference().getAccepted()).isFalse();
    }

    @Test
    void whenPreviousStatusIsCustomerReviewRequested_thenAcceptedIsFalse() {
        final var application = ApplicationGenerator.generateWithStatus(ApplicationStatus.CANCELLED);
        final String idempotenceId = application.getId().toString() + "-canceled";

        final PreziusApplicationCanceledEvent event = PreziusApplicationCanceledEventBuilder
                .create()
                .idempotenceId(idempotenceId)
                .application(application)
                .previousStatus(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED)
                .build();

        assertThat(event.getReferences().getApplicationReference().getAccepted()).isFalse();
    }

    @Test
    void whenPreviousStatusIsReadyForApproval_thenAcceptedIsTrue() {
        final var application = ApplicationGenerator.generateWithStatus(ApplicationStatus.CANCELLED);
        final String idempotenceId = application.getId().toString() + "-canceled";

        final PreziusApplicationCanceledEvent event = PreziusApplicationCanceledEventBuilder
                .create()
                .idempotenceId(idempotenceId)
                .application(application)
                .previousStatus(ApplicationStatus.READY_FOR_APPROVAL)
                .build();

        assertThat(event.getReferences().getApplicationReference().getAccepted()).isTrue();
    }


}
