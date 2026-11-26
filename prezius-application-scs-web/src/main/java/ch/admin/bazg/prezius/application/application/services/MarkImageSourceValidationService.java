package ch.admin.bazg.prezius.application.application.services;

import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetRegistrationReferencePort;
import ch.admin.bazg.prezius.application.domain.domainservice.AvailableMarkImageSourceRegistrationChecker;
import ch.admin.bazg.prezius.application.domain.domainservice.markimage.MarkImagePolicyRuleEngine;
import ch.admin.bazg.prezius.application.domain.exception.InvalidMarkImageSourceException;
import ch.admin.bazg.prezius.application.domain.exception.RegistrationReferenceNotFoundException;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MarkImageSourceValidationService {

    private final GetRegistrationReferencePort getRegistrationReferencePort;

    public RegistrationReference validateAndResolve(
            final RegistrationDetailType registrationDetailType,
            final UUID markImageSourceRegistrationId,
            final MarkImageSourceType markImageSourceType,
            final String businessPartnerId,
            final List<RegistrationReference> businessPartnerRegistrations) {
        if (!MarkImagePolicyRuleEngine.isValid(registrationDetailType, markImageSourceType, markImageSourceRegistrationId)) {
            throw new InvalidMarkImageSourceException(markImageSourceType, markImageSourceRegistrationId, registrationDetailType);
        }
        if (markImageSourceRegistrationId == null) {
            return null;
        }

        final var registrationReference = getRegistrationReferencePort.getById(markImageSourceRegistrationId)
                .orElseThrow(() -> new RegistrationReferenceNotFoundException(markImageSourceRegistrationId));

        if (markImageSourceType == MarkImageSourceType.FROM_EXISTING_REGISTRATION
                && !isAvailableAsMarkImageSource(registrationReference, businessPartnerId, registrationDetailType, businessPartnerRegistrations)) {
            throw new InvalidMarkImageSourceException(markImageSourceType, markImageSourceRegistrationId, registrationDetailType);
        }

        return registrationReference;
    }

    private boolean isAvailableAsMarkImageSource(final RegistrationReference registrationReference,
                                                 final String businessPartnerId,
                                                 final RegistrationDetailType registrationDetailType,
                                                 final List<RegistrationReference> businessPartnerRegistrations) {
        final var usedMarkImageSourceIds = AvailableMarkImageSourceRegistrationChecker
                .getUsedMarkImageSourceRegistrationIds(businessPartnerRegistrations);
        return AvailableMarkImageSourceRegistrationChecker
                .isRegistrationAvailableAsMarkImageSource(registrationReference, usedMarkImageSourceIds, businessPartnerId, registrationDetailType);
    }
}

