package ch.admin.bazg.prezius.application.application.implementation.synchronize;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.SynchronizeRegistrationReferenceUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.external.GetExternalRegistrationReferencePort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetApplicationPort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetBusinessPartnerPort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetRegistrationReferencePort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.StoreApplicationPort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.StoreRegistrationReferencePort;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
@Transactional
class SynchronizeRegistrationReferenceHandler implements SynchronizeRegistrationReferenceUseCase {

    private final GetExternalRegistrationReferencePort getExternalRegistrationReferencePort;
    private final GetRegistrationReferencePort getRegistrationReferencePort;
    private final GetBusinessPartnerPort getBusinessPartnerPort;
    private final StoreRegistrationReferencePort storeRegistrationReferencePort;
    private final GetApplicationPort getApplicationPort;
    private final StoreApplicationPort storeApplicationPort;

    @Override
    public void process(final Input input) {
        final UUID registrationId = input.registrationId();
        final var externalRegistrationReferenceOutput = getExternalRegistrationReferencePort.getById(registrationId);
        getRegistrationReferencePort.getById(registrationId).ifPresentOrElse(
                existingRegistrationReference -> updateRegistrationReference(existingRegistrationReference, externalRegistrationReferenceOutput),
                () -> createNewRegistrationReference(externalRegistrationReferenceOutput, input.createdByApplicationId(), input.isPrimaryRegistration()));

        log.info("Synchronized registrationReference with id {}.", registrationId);
    }

    private void createNewRegistrationReference(final GetExternalRegistrationReferencePort.Output externalRegistrationReferenceOutput,
                                                final UUID createdByApplicationId,
                                                final boolean isPrimaryRegistration) {
        final var businessPartnerId = externalRegistrationReferenceOutput.businessPartnerId();
        final var registrationId = externalRegistrationReferenceOutput.registrationId();
        if (businessPartnerId == null) {
            log.warn("RegistrationReference %s could not be synchronized because it is not linked with any onboarded businessPartner");
            return;
        }
        final var businessPartner = getBusinessPartnerPort.getById(businessPartnerId)
                                                          .orElseThrow(() -> new BusinessPartnerNotFoundForRegistrationException(businessPartnerId, registrationId));
        final var newRegistrationReference = RegistrationReference.createNew(
                registrationId, externalRegistrationReferenceOutput.businessId(),
                externalRegistrationReferenceOutput.registrationDetailType(), externalRegistrationReferenceOutput.appliedOn(),
                externalRegistrationReferenceOutput.registeredOn(), externalRegistrationReferenceOutput.expiresOn(),
                externalRegistrationReferenceOutput.active(),
                businessPartner, getMarkImageSourceRegistration(externalRegistrationReferenceOutput));
        storeRegistrationReferencePort.store(newRegistrationReference);
        this.linkExistingApplicationToCreatedRegistrationIfPrimary(createdByApplicationId, isPrimaryRegistration, registrationId);
    }

    private void linkExistingApplicationToCreatedRegistrationIfPrimary(final UUID createdByApplicationId, final boolean isPrimaryRegistration, final UUID registrationId) {
        if (createdByApplicationId == null || !isPrimaryRegistration) {
            return;
        }
        getApplicationPort.getById(createdByApplicationId)
                          .ifPresent(application -> {
                              application.linkToCreatedRegistration(registrationId);
                              storeApplicationPort.store(application);
                          });
    }

    private void updateRegistrationReference(final RegistrationReference existingRegistrationReference,
                                             final GetExternalRegistrationReferencePort.Output externalRegistrationReferenceOutput) {
        existingRegistrationReference.update(
                externalRegistrationReferenceOutput.expiresOn(),
                externalRegistrationReferenceOutput.active(),
                getMarkImageSourceRegistration(externalRegistrationReferenceOutput));
        storeRegistrationReferencePort.store(existingRegistrationReference);
    }

    private RegistrationReference getMarkImageSourceRegistration(final GetExternalRegistrationReferencePort.Output externalRegistrationReferenceOutput) {
        if(externalRegistrationReferenceOutput.markImageSourceRegistrationId() == null) {
            return null;
        }

        return getRegistrationReferencePort.getById(externalRegistrationReferenceOutput.markImageSourceRegistrationId())
                .orElse(null);
    }
}
