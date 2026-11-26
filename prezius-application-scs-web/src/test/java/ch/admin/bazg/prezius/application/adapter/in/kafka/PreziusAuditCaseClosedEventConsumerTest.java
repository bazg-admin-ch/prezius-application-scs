package ch.admin.bazg.prezius.application.adapter.in.kafka;

import ch.admin.bazg.prezius.application.common.AvroWhitelistExtension;
import ch.admin.bazg.prezius.application.common.event.PreziusAuditCaseClosedEventGenerator;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.common.exceptions.MessageProcessingException;
import ch.admin.bazg.prezius.common.kafka.consumer.PreziusMessageConsumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.support.Acknowledgment;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(AvroWhitelistExtension.class)
@ExtendWith(MockitoExtension.class)
class PreziusAuditCaseClosedEventConsumerTest {

    @Mock
    private PreziusAuditCaseClosedEventAdapter auditCaseClosedEventAdapter;
    @Spy
    private PreziusMessageConsumer messageConsumer = new PreziusMessageConsumer();
    @InjectMocks
    private KafkaEventConsumer consumerUnderTest;
    private final RecordingAcknowledgment acknowledgment = new RecordingAcknowledgment();

    @Test
    void givenApplicationAudit_whenConsumed_thenAdapterIsCalledAndMessageAcknowledged() {
        final UUID applicationId = UUID.randomUUID();
        final var event = PreziusAuditCaseClosedEventGenerator.generate(applicationId);

        consumerUnderTest.consume(event, acknowledgment);

        verify(auditCaseClosedEventAdapter).process(event);
        assertThat(acknowledgment.count).isEqualTo(1);
    }

    @Test
    void givenUnknownApplication_whenConsumed_thenNotFoundCauseIsPreservedWithoutAcknowledgment() {
        final UUID applicationId = UUID.randomUUID();
        final var event = PreziusAuditCaseClosedEventGenerator.generate(applicationId);
        doThrow(new ApplicationNotFoundException(applicationId))
                .when(auditCaseClosedEventAdapter).process(event);

        assertThatThrownBy(() -> consumerUnderTest.consume(event, acknowledgment))
                .isInstanceOf(MessageProcessingException.class)
                .hasCauseInstanceOf(ApplicationNotFoundException.class);
        assertThat(acknowledgment.count).isZero();
    }

    private static final class RecordingAcknowledgment implements Acknowledgment {

        private int count;

        @Override
        public void acknowledge() {
            count++;
        }
    }
}
