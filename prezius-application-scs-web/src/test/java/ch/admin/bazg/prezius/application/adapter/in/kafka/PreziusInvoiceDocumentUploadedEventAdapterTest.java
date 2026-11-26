package ch.admin.bazg.prezius.application.adapter.in.kafka;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.SetInvoiceDocumentLinkUseCase;
import ch.admin.bazg.prezius.application.common.AvroWhitelistExtension;
import ch.admin.bazg.prezius.application.common.event.PreziusInvoiceDocumentUploadedEventGenerator;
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
class PreziusInvoiceDocumentUploadedEventAdapterTest {

    @Mock
    private SetInvoiceDocumentLinkUseCase setInvoiceDocumentLinkUseCase;
    @InjectMocks
    private PreziusInvoiceDocumentUploadedEventAdapter adapterUnderTest;

    @Test
    void whenReceiveInvoiceDocumentUploadedEvent_thenCallSetInvoiceDocumentLinkUseCase() {
        final var applicationId = UUID.randomUUID();
        final var documentLink = "https://example.com/invoice.pdf";
        final var event = PreziusInvoiceDocumentUploadedEventGenerator.generate(applicationId, documentLink);

        adapterUnderTest.process(event);

        final ArgumentCaptor<SetInvoiceDocumentLinkUseCase.Input> captor = ArgumentCaptor.forClass(SetInvoiceDocumentLinkUseCase.Input.class);
        verify(setInvoiceDocumentLinkUseCase).process(captor.capture());
        assertThat(captor.getValue().applicationIds()).hasSize(1);
        assertThat(captor.getValue().applicationIds().getFirst()).isEqualTo(applicationId);
        assertThat(captor.getValue().invoiceDocumentLink()).isEqualTo(documentLink);
    }
}
