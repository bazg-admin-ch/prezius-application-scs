package ch.admin.bazg.prezius.application.adapter.in.kafka;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.MarkDocumentsAsUploadedUseCase;
import ch.admin.bazg.prezius.application.common.AvroWhitelistExtension;
import ch.admin.bazg.prezius.application.common.event.PreziusFileUploadedEventGenerator;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(AvroWhitelistExtension.class)
@ExtendWith(MockitoExtension.class)
class PreziusFileUploadedEventAdapterTest {

    @Mock
    private MarkDocumentsAsUploadedUseCase markDocumentsAsUploadedUseCase;
    @InjectMocks
    private PreziusFileUploadedEventAdapter adapterUnderTest;

    @Test
    void given_fileUploadedEventWithRecognizedDocumentType_when_process_then_callUseCase() {
        final var correlationId = UUID.randomUUID();
        final var fileId = UUID.randomUUID();
        final var documentType = DocumentType.MARK_IMAGE;
        final var event = PreziusFileUploadedEventGenerator.generate(correlationId, documentType, fileId);

        assertThat(event.getPayload().getPublishForBusinessPartner()).isFalse();
        assertThat(event.getPayload().getDocumentSource()).isEqualTo("PREZIUS");

        adapterUnderTest.process(event);

        verify(markDocumentsAsUploadedUseCase).process(new MarkDocumentsAsUploadedUseCase.Input(correlationId, documentType, fileId, "testFileName.pdf"));
    }
}