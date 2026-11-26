package ch.admin.bazg.prezius.application.application.ports.out.persistence;

import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTracker;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;

import java.util.Optional;
import java.util.UUID;

public interface GetDocumentStatusTrackerPort {

    Optional<DocumentStatusTracker> getByApplicationAndDocumentType(UUID applicationId, DocumentType documentType);
}

