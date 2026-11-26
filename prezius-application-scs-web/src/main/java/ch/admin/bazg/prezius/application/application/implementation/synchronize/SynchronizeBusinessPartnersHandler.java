package ch.admin.bazg.prezius.application.application.implementation.synchronize;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.SynchronizeBusinessPartnersUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.external.GetBusinessPartnersRemotePort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.StoreBusinessPartnersPort;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
@Transactional
class SynchronizeBusinessPartnersHandler implements SynchronizeBusinessPartnersUseCase {

    private final GetBusinessPartnersRemotePort getBusinessPartnersRemotePort;
    private final StoreBusinessPartnersPort storeBusinessPartnersPort;

    @Override
    public void synchronizeOne(final String businessPartnerId) {
        getBusinessPartnersRemotePort.getById(businessPartnerId).ifPresentOrElse(
                storeBusinessPartnersPort::store,
                () -> log.warn("Synchronization failed: Business partner with ID '{}' not found in remote data hub.", businessPartnerId));
    }

    @Override
    public void synchronizeAll() {
        final List<BusinessPartner> businessPartners = getBusinessPartnersRemotePort.getAll();
        storeBusinessPartnersPort.storeAll(businessPartners);
    }
}
