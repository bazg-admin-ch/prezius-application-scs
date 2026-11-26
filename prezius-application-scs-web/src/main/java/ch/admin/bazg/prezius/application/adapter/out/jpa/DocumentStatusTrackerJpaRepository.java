package ch.admin.bazg.prezius.application.adapter.out.jpa;

import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTracker;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface DocumentStatusTrackerJpaRepository extends JpaRepository<DocumentStatusTracker, UUID> {

    Optional<DocumentStatusTracker> findByApplicationIdAndDocumentType(UUID applicationId, DocumentType documentType);
}

