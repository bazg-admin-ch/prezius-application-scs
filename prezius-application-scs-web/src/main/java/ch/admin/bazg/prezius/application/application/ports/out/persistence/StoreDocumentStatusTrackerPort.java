package ch.admin.bazg.prezius.application.application.ports.out.persistence;

import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTracker;

public interface StoreDocumentStatusTrackerPort {
    DocumentStatusTracker store(DocumentStatusTracker tracker);
}

