package ch.admin.bazg.prezius.application.adapter.out.jpa;

import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetAllBusinessPartnersPort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetBusinessPartnerPort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.StoreBusinessPartnersPort;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@Transactional
class BusinessPartnersJpaAdapter implements GetBusinessPartnerPort, StoreBusinessPartnersPort, GetAllBusinessPartnersPort {
    private final BusinessPartnerRepository businessPartnerRepository;

    @Override
    @TransactionalReadReplica
    public Optional<BusinessPartner> getById(final String businessPartnerId) {
        return businessPartnerRepository.findById(businessPartnerId);
    }

    @Override
    @TransactionalReadReplica
    public List<BusinessPartner> getAll() { return businessPartnerRepository.findAll(); }

    @Override
    public BusinessPartner store(final BusinessPartner businessPartner) {
        return businessPartnerRepository.save(businessPartner);
    }

    @Override
    public void storeAll(final List<BusinessPartner> businessPartners) {
        businessPartnerRepository.saveAll(businessPartners);
    }
}
