package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.MarkDocumentsAsUploadedUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetDocumentStatusTrackerPort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.StoreDocumentStatusTrackerPort;
import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTracker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
@Slf4j
class MarkDocumentsAsUploadedHandler implements MarkDocumentsAsUploadedUseCase {

    private final GetDocumentStatusTrackerPort getDocumentStatusTrackerPort;
    private final StoreDocumentStatusTrackerPort storeDocumentStatusTrackerPort;

    @Override
    public void process(final Input input) {
        getDocumentStatusTrackerPort.getByApplicationAndDocumentType(input.applicationId(), input.documentType())
                                    .ifPresent(foundTracker -> markDocumentsAsUploaded(input, foundTracker));
    }

    private void markDocumentsAsUploaded(final Input input, final DocumentStatusTracker documentStatusTracker) {
        documentStatusTracker.trackNewUpload(input.fileId(), input.fileName());
        storeDocumentStatusTrackerPort.store(documentStatusTracker);

        log.info("Uploaded version {} of documentType {} with fileId {} for applicationId: {}",
                 documentStatusTracker.getUploadedVersion(),
                 input.documentType(), input.fileId(), input.applicationId());
    }
}
