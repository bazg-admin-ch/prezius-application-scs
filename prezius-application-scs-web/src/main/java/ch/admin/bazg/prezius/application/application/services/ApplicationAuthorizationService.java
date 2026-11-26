package ch.admin.bazg.prezius.application.application.services;

import ch.admin.bazg.prezius.application.application.ports.common.ApplicationAuthorizationServiceInput;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetApplicationPort;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.application.domain.exception.EmployeeNotAuthorizedForApplicationCategoryException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ApplicationAuthorizationService {

    private final GetApplicationPort getApplicationPort;

    public Application getApplicationAsBusinessPartner(final UUID applicationId, final String allowedBusinessPartnerId) {
        final var application = getApplicationPort.getById(applicationId)
                                                  .orElseThrow(() -> new ApplicationNotFoundException(applicationId));

        if (!application.getBusinessPartner().getId().equals(allowedBusinessPartnerId)) {
            throw new ApplicationNotOwnedByBusinessPartnerException(application, allowedBusinessPartnerId);
        }
        return application;
    }

    public Application getApplicationAsEmployee(final UUID applicationId, final Collection<RegistrationType> allowedTypes) {
        final var application = getApplicationPort.getById(applicationId)
                                                  .orElseThrow(() -> new ApplicationNotFoundException(applicationId));
        if (allowedTypes == null || !allowedTypes.contains(application.getRegistrationDetailType().getType())) {
            throw new EmployeeNotAuthorizedForApplicationCategoryException(application);
        }
        return application;
    }

    public Application getApplication(@NotNull final ApplicationAuthorizationServiceInput input) {
        switch (input.authenticatedActorType()) {
            case BUSINESS_PARTNER -> {
                return getApplicationAsBusinessPartner(input.applicationId(), input.allowedBusinessPartnerId());
            }
            case EMPLOYEE_EMK -> {
                return getApplicationAsEmployee(input.applicationId(), input.allowedTypes());
            }
            default -> throw new ApplicationNotFoundException(input.applicationId());
        }
    }
}
