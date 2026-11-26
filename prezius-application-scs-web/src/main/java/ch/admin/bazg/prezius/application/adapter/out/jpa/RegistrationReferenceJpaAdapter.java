package ch.admin.bazg.prezius.application.adapter.out.jpa;

import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetRegistrationReferencePort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.StoreRegistrationReferencePort;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Transactional
class RegistrationReferenceJpaAdapter implements GetRegistrationReferencePort, StoreRegistrationReferencePort {

    private final RegistrationReferenceJpaRepository registrationReferenceJpaRepository;

    @Override
    @TransactionalReadReplica
    public Optional<RegistrationReference> getById(final UUID registrationId) {
        return registrationReferenceJpaRepository.findById(registrationId);
    }

    @Override
    @TransactionalReadReplica
    public List<RegistrationReference> getAllByBusinessPartnerId(final String businessPartnerId) {
        return registrationReferenceJpaRepository.findByBusinessPartner_id(businessPartnerId);
    }

    @Override
    @TransactionalReadReplica
    public List<RegistrationReference> getAllActiveByBusinessPartnerId(final String businessPartnerId) {
        return registrationReferenceJpaRepository.findByActiveTrueAndBusinessPartnerId(businessPartnerId);
    }

    @Override
    @TransactionalReadReplica
    public List<RegistrationReference> getAllActiveByBusinessPartnerIdAndRegistrationDetailTypes(final String businessPartnerId, final RegistrationDetailType registrationDetailType) {
        return registrationReferenceJpaRepository.findByActiveTrueAndBusinessPartnerIdAndRegistrationDetailType(businessPartnerId, registrationDetailType);
    }

    @Override
    public RegistrationReference store(final RegistrationReference registrationReference) {
        return registrationReferenceJpaRepository.save(registrationReference);
    }
}
