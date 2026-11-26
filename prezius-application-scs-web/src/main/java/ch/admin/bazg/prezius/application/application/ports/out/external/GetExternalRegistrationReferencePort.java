package ch.admin.bazg.prezius.application.application.ports.out.external;

import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;

import java.time.LocalDate;
import java.util.UUID;

public interface GetExternalRegistrationReferencePort {

    Output getById(UUID registrationId);

    record Output(
            UUID registrationId,
            String businessId,
            String businessPartnerId,
            RegistrationDetailType registrationDetailType,
            boolean active,
            LocalDate appliedOn,
            LocalDate registeredOn,
            LocalDate expiresOn,
            UUID markImageSourceRegistrationId
    ) {
    }
}
