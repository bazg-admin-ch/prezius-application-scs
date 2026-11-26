package ch.admin.bazg.prezius.application.adapter.in.kafka;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.CancelApplicationUseCase;
import ch.admin.bazg.prezius.application.common.AvroWhitelistExtension;
import ch.admin.bazg.prezius.application.common.event.PreziusInvoiceExpiredEventGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(AvroWhitelistExtension.class)
@ExtendWith(MockitoExtension.class)
class PreziusInvoiceExpiredEventAdapterTest {

    @Mock
    private CancelApplicationUseCase cancelApplicationUseCase;
    @InjectMocks
    private PreziusInvoiceExpiredEventAdapter adapterUnderTest;

    @Test
    void whenReceiveInvoiceExpiredEvent_thenCallCancelApplicationUseCase() {
        final var applicationId = UUID.randomUUID();
        final var event = PreziusInvoiceExpiredEventGenerator.generate(applicationId);

        adapterUnderTest.process(event);

        final ArgumentCaptor<CancelApplicationUseCase.Input> captor = ArgumentCaptor.forClass(CancelApplicationUseCase.Input.class);
        verify(cancelApplicationUseCase).cancel(captor.capture());
        assertThat(captor.getValue().applicationId()).isEqualTo(applicationId);
        assertThat(captor.getValue().expired()).isTrue();
        assertThat(captor.getValue().cancelReason()).isEqualTo("Invoice expired");
        assertThat(captor.getValue().throwErrorIfApplicationNotFound()).isTrue();
    }
}
