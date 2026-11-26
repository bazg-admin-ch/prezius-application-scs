package ch.admin.bazg.prezius.application.adapter.out.jpa;

import ch.admin.bazg.prezius.application.application.ports.out.persistence.StoreApplicationStatusHistoryPort;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationStatusHistory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
class ApplicationStatusHistoryJpaAdapter implements StoreApplicationStatusHistoryPort {

    private final ApplicationStatusHistoryJpaRepository applicationStatusHistoryJpaRepository;

    @Override
    public ApplicationStatusHistory store(ApplicationStatusHistory history) {
        return applicationStatusHistoryJpaRepository.save(history);
    }
}
