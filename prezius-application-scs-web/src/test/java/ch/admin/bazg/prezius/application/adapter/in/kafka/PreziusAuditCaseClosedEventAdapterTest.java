package ch.admin.bazg.prezius.application.adapter.in.kafka;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.MarkAuditAsCompletedUseCase;
import ch.admin.bazg.prezius.application.common.AvroWhitelistExtension;
import ch.admin.bazg.prezius.application.common.event.PreziusAuditCaseClosedEventGenerator;
import ch.admin.bazg.prezius.event.application.PreziusAuditCaseClosedEvent;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(AvroWhitelistExtension.class)
class PreziusAuditCaseClosedEventAdapterTest {

    private final MarkAuditAsCompletedUseCase useCase = mock(MarkAuditAsCompletedUseCase.class);
    private final PreziusAuditCaseClosedEventAdapter adapterUnderTest = new PreziusAuditCaseClosedEventAdapter(useCase);

    @Test
    void givenApplicationAudit_whenClosedEventReceived_thenApplicationIdAndCompletionTimeAreForwarded() {
        final UUID applicationId = UUID.randomUUID();
        final var event = PreziusAuditCaseClosedEventGenerator.generate(applicationId);

        adapterUnderTest.process(event);

        verify(useCase).process(new MarkAuditAsCompletedUseCase.Input(applicationId, event.getIdentity().getCreated()));
    }

    @Test
    void givenNullApplicationId_whenClosedEventReceived_thenNoUseCaseIsCalled() {
        adapterUnderTest.process(PreziusAuditCaseClosedEventGenerator.generate(null));

        verifyNoInteractions(useCase);
    }

    @Test
    void givenInvalidApplicationId_whenClosedEventReceived_thenParseErrorIsPropagated() {
        final var event = PreziusAuditCaseClosedEventGenerator.generate(UUID.randomUUID());
        event.getReferences().getAuditCaseReference().setApplicationId("not-a-uuid");

        assertThatThrownBy(() -> adapterUnderTest.process(event)).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(useCase);
    }

    @Test
    void givenEventAdapter_whenInspectingProcessingMethod_thenTransactionAndIdempotenceAreEnabled() throws Exception {
        final var method = PreziusAuditCaseClosedEventAdapter.class.getMethod("process", PreziusAuditCaseClosedEvent.class);

        assertThat(method.isAnnotationPresent(Transactional.class)).isTrue();
        assertThat(method.isAnnotationPresent(IdempotentMessageHandler.class)).isTrue();
    }
}
