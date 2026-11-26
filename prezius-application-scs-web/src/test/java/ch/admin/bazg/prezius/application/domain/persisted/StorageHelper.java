package ch.admin.bazg.prezius.application.domain.persisted;

import ch.admin.bazg.prezius.application.adapter.out.jpa.ApplicationJpaRepository;
import ch.admin.bazg.prezius.application.adapter.out.jpa.ApplicationStatusHistoryJpaRepository;
import ch.admin.bazg.prezius.application.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.application.adapter.out.jpa.DocumentStatusTrackerJpaRepository;
import ch.admin.bazg.prezius.application.adapter.out.jpa.RegistrationReferenceJpaRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
@Component
@Transactional
public class StorageHelper {

    private final BusinessPartnerRepository businessPartnerRepository;
    private final ApplicationJpaRepository applicationRepository;
    private final ApplicationStatusHistoryJpaRepository applicationStatusHistoryRepository;
    private final RegistrationReferenceJpaRepository registrationReferenceRepository;
    private final DocumentStatusTrackerJpaRepository documentStatusTrackerRepository;
    private final EntityManager entityManager;

    public RegistrationReference store(final RegistrationReference registrationReference) {
        if (registrationReference.getBusinessPartner() != null) {
            final var storedBusinessPartner = this.store(registrationReference.getBusinessPartner());
            registrationReference.setBusinessPartner(storedBusinessPartner);
        }

        return registrationReferenceRepository.save(registrationReference);
    }

    public Application store(final Application application) {
        if (application.getBusinessPartner() != null) {
            final var storedBusinessPartner = this.store(application.getBusinessPartner());
            application.setBusinessPartner(storedBusinessPartner);
        }

        final var historyEntries = List.copyOf(application.getApplicationStatusHistory());
        application.setApplicationStatusHistory(new ArrayList<>());

        final var storedApplication = applicationRepository.saveAndFlush(application);

        if (!historyEntries.isEmpty()) {
            historyEntries.stream()
                    .map(history -> history.toBuilder().application(storedApplication).build())
                    .forEach(applicationStatusHistoryRepository::save);
            entityManager.flush();
        }

        return storedApplication;
    }

    public DocumentStatusTracker store(final DocumentStatusTracker documentStatusTracker) {
        if (documentStatusTracker.getApplication() != null) {
            final var storedApplication = this.store(documentStatusTracker.getApplication());
            documentStatusTracker.setApplication(storedApplication);
        }
        return documentStatusTrackerRepository.save(documentStatusTracker);
    }

    public BusinessPartner store(final BusinessPartner businessPartner) {
        return businessPartnerRepository.save(businessPartner);
    }

}
