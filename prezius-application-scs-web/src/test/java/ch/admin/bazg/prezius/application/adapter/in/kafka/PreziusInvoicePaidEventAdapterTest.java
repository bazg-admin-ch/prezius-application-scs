package ch.admin.bazg.prezius.application.adapter.in.kafka;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.MarkApplicationsAsPaidUseCase;
import ch.admin.bazg.prezius.application.common.AvroWhitelistExtension;
import ch.admin.bazg.prezius.application.common.event.PreziusInvoicePaidEventGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(AvroWhitelistExtension.class)
@ExtendWith(MockitoExtension.class)
class PreziusInvoicePaidEventAdapterTest {

    @Mock
    private MarkApplicationsAsPaidUseCase markApplicationsAsPaidUseCase;
    @InjectMocks
    private PreziusInvoicePaidEventAdapter adapterUnderTest;

    @Test
    void whenReceiveInvoicePaidEvent_thenCallMarkAsPaidUseCase() {
        final var applicationId = UUID.randomUUID();
        final var paidAt = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        final var event = PreziusInvoicePaidEventGenerator.generate(applicationId, paidAt);

        adapterUnderTest.process(event);

        final ArgumentCaptor<MarkApplicationsAsPaidUseCase.Input> captor = ArgumentCaptor.forClass(MarkApplicationsAsPaidUseCase.Input.class);
        verify(markApplicationsAsPaidUseCase).process(captor.capture());
        assertThat(captor.getValue().paidApplications()).hasSize(1);
        assertThat(captor.getValue().paidApplications().getFirst().applicationId()).isEqualTo(applicationId);
        assertThat(captor.getValue().paidApplications().getFirst().paidAt()).isEqualTo(paidAt);
    }
}
