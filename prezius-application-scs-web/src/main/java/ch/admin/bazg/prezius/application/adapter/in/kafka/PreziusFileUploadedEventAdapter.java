package ch.admin.bazg.prezius.application.adapter.in.kafka;

import ch.admin.bazg.prezius.PreziusFileUploadedEvent;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.MarkDocumentsAsUploadedUseCase;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class PreziusFileUploadedEventAdapter {

    private final MarkDocumentsAsUploadedUseCase markDocumentsAsUploadedUseCase;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PreziusFileUploadedEvent event) {

        final UUID applicationId = UUID.fromString(event.getPayload().getCorrelationId());
        final UUID fileId = UUID.fromString(event.getReferences().getFileUploadedReference().getFileId());
        final String fileName = event.getReferences().getFileUploadedReference().getFileName();
        final DocumentType documentType = mapDocumentType(event.getPayload().getDocumentType());

        final MarkDocumentsAsUploadedUseCase.Input input = new MarkDocumentsAsUploadedUseCase.Input(
                applicationId,
                documentType,
                fileId,
                fileName
        );

        markDocumentsAsUploadedUseCase.process(input);
    }


    private DocumentType mapDocumentType(final String avroDocumentType) {
        return DocumentType.valueOf(avroDocumentType);
    }
}
