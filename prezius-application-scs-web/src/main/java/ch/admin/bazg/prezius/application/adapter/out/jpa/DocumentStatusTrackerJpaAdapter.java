package ch.admin.bazg.prezius.application.adapter.out.jpa;

import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetDocumentStatusTrackerPort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.StoreDocumentStatusTrackerPort;
import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTracker;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Transactional
class DocumentStatusTrackerJpaAdapter implements StoreDocumentStatusTrackerPort, GetDocumentStatusTrackerPort {

    private final DocumentStatusTrackerJpaRepository documentStatusTrackerJpaRepository;

    @Override
    @TransactionalReadReplica
    public Optional<DocumentStatusTracker> getByApplicationAndDocumentType(final UUID applicationId, final DocumentType documentType) {
        return documentStatusTrackerJpaRepository.findByApplicationIdAndDocumentType(applicationId, documentType);
    }

    @Override
    public DocumentStatusTracker store(final DocumentStatusTracker tracker) {
        return documentStatusTrackerJpaRepository.save(tracker);
    }
}

