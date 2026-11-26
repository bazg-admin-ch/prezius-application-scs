package ch.admin.bazg.prezius.application.application.ports.out.persistence;

import ch.admin.bazg.prezius.application.domain.persisted.ApplicationStatusHistory;

public interface StoreApplicationStatusHistoryPort {
    ApplicationStatusHistory store(ApplicationStatusHistory history);
}

