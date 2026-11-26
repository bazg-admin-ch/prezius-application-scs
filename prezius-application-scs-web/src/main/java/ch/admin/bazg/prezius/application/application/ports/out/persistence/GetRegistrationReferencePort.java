package ch.admin.bazg.prezius.application.application.ports.out.persistence;

import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GetRegistrationReferencePort {

    Optional<RegistrationReference> getById(UUID registrationId);

    List<RegistrationReference> getAllByBusinessPartnerId(String businessPartnerId);

    List<RegistrationReference> getAllActiveByBusinessPartnerId(String businessPartnerId);

    List<RegistrationReference> getAllActiveByBusinessPartnerIdAndRegistrationDetailTypes(String businessPartnerId, RegistrationDetailType registrationDetailType);
}
