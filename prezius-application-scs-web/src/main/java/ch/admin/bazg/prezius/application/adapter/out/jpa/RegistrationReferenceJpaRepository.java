package ch.admin.bazg.prezius.application.adapter.out.jpa;

import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RegistrationReferenceJpaRepository extends JpaRepository<RegistrationReference, UUID> {

    List<RegistrationReference> findByBusinessPartner_id(String businessPartnerId);

    List<RegistrationReference> findByActiveTrueAndBusinessPartnerId(String businessPartnerId);

    List<RegistrationReference> findByActiveTrueAndBusinessPartnerIdAndRegistrationDetailType(String businessPartner_id, RegistrationDetailType registrationDetailType);
}
