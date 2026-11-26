package ch.admin.bazg.prezius.application.application.implementation.lifecycle.createapplication;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.CreateApplicationUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetBusinessPartnerPort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetRegistrationReferencePort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.StoreApplicationPort;
import ch.admin.bazg.prezius.application.application.services.MarkImageSourceValidationService;
import ch.admin.bazg.prezius.application.domain.domainservice.startoption.StartOptionRuleEngine;
import ch.admin.bazg.prezius.application.domain.exception.BusinessPartnerNotFoundException;
import ch.admin.bazg.prezius.application.domain.exception.RegistrationReferenceNotFoundException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption;
import ch.admin.bazg.prezius.application.domain.valueobject.BusinessActivityType;
import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;
import ch.admin.bazg.prezius.application.domain.valueobject.startoption.ApplicationStartBlocker;
import ch.admin.bazg.prezius.application.domain.valueobject.startoption.StartOptionAssessment;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Component
@Transactional
@RequiredArgsConstructor
@Slf4j
class CreateApplicationHandler implements CreateApplicationUseCase {

    private static final Set<RegistrationDetailType> NOT_RENEWABLE_REGISTRATION_DETAIL_TYPES = Set.of(
            LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING,
            MarkType.MELTERS_MARK,
            LicenceType.ASSAYER_LICENCE,
            MarkType.ASSAYERS_MARK);

    private final GetBusinessPartnerPort getBusinessPartnerPort;
    private final GetRegistrationReferencePort getRegistrationReferencePort;
    private final StoreApplicationPort storeApplicationPort;
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;
    private final MarkImageSourceValidationService markImageSourceValidationService;

    @Override
    public UUID processNewRegistration(final String businessPartnerId, final RegistrationDetailType registrationDetailType, final String businessActivity,
                                       final List<BusinessActivityType> businessActivityTypes,
                                       final UUID markImageSourceRegistrationId,
                                       final MarkImageSourceType markImageSourceType) {
        final var businessPartner = getBusinessPartnerPort.getById(businessPartnerId)
                                                          .orElseThrow(() -> new BusinessPartnerNotFoundException(businessPartnerId));

        final var activeBusinessPartnerRegistrations = getRegistrationReferencePort.getAllActiveByBusinessPartnerId(businessPartnerId);
        final var markImageSourceRegistrationReference = markImageSourceValidationService.validateAndResolve(
                registrationDetailType, markImageSourceRegistrationId, markImageSourceType, businessPartnerId, activeBusinessPartnerRegistrations);
        validateIfApplicationCanBeStarted(businessPartnerId, registrationDetailType, activeBusinessPartnerRegistrations);

        final var requiredRegistrationId = resolveRequiredRegistrationId(registrationDetailType, activeBusinessPartnerRegistrations);
        final Application newApplication = storeApplicationPort.store(
                Application.createNewRegistration(registrationDetailType, businessPartner, markImageSourceRegistrationReference,
                                                  markImageSourceType, businessActivity, businessActivityTypes, requiredRegistrationId));

        return this.publishCreatedEventAndLogSuccess(newApplication);
    }

    @Override
    public UUID processRenewal(final String businessPartnerId, final String businessActivity, final List<BusinessActivityType> businessActivityTypes,
                               final UUID subjectRegistrationId) {
        final var businessPartner = getBusinessPartnerPort.getById(businessPartnerId)
                                                          .orElseThrow(() -> new BusinessPartnerNotFoundException(businessPartnerId));

        final RegistrationReference subjectRegistration = this.validateSubjectRegistration(subjectRegistrationId, businessPartnerId);
        this.validateRenewalAllowed(subjectRegistration.getRegistrationDetailType());
        final Application newApplication = storeApplicationPort.store(
                Application.createRenewal(subjectRegistration.getRegistrationDetailType(), businessPartner, businessActivity, businessActivityTypes, subjectRegistrationId));

        return this.publishCreatedEventAndLogSuccess(newApplication);
    }

    @Override
    public UUID processDeletion(final String businessPartnerId, final UUID subjectRegistrationId) {
        final var businessPartner = getBusinessPartnerPort.getById(businessPartnerId)
                                                          .orElseThrow(() -> new BusinessPartnerNotFoundException(businessPartnerId));
        final RegistrationReference subjectRegistration = this.validateSubjectRegistration(subjectRegistrationId, businessPartnerId);
        final Application newApplication = storeApplicationPort.store(
                Application.createDeletion(subjectRegistration.getRegistrationDetailType(), businessPartner, subjectRegistrationId));

        return this.publishCreatedEventAndLogSuccess(newApplication);
    }

    private UUID publishCreatedEventAndLogSuccess(final Application newApplication) {
        publishTransactionalEventsPort.publishApplicationCreatedEvent(newApplication);
        log.info("Created {} application {} for business partner '{}' with registration detail type '{}'.",
                 newApplication.getApplicationType(), newApplication.getId(), newApplication.getBusinessPartner().getId(), newApplication.getRegistrationDetailType());
        return newApplication.getId();
    }

    private RegistrationReference validateSubjectRegistration(final UUID subjectRegistrationId, final String businessPartnerId) {
        final var subjectRegistration = getRegistrationReferencePort.getById(subjectRegistrationId)
                .orElseThrow(() -> new RegistrationReferenceNotFoundException(subjectRegistrationId));
        if (!subjectRegistration.isActive()) {
            throw new SubjectRegistrationNotActiveException(subjectRegistrationId);
        }
        if (!businessPartnerId.equals(subjectRegistration.getBusinessPartner().getId())) {
            throw new SubjectRegistrationNotOwnedByBusinessPartnerException(subjectRegistrationId, businessPartnerId);
        }
        return subjectRegistration;
    }

    private void validateRenewalAllowed(final RegistrationDetailType registrationDetailType) {
        if (NOT_RENEWABLE_REGISTRATION_DETAIL_TYPES.contains(registrationDetailType)) {
            throw new RenewalNotAllowedForRegistrationDetailTypeException(registrationDetailType);
        }
    }

    private void validateIfApplicationCanBeStarted(final String businessPartnerId, final RegistrationDetailType registrationDetailType,
                                                   final List<RegistrationReference> activeExistingRegistrations) {
        this.getBlocker(registrationDetailType, activeExistingRegistrations)
                .filter(blocker -> !blocker.getType().isOnlyForUiDisplay())
                .ifPresent(startBlocker -> {
                    throw new ApplicationCreationRequirementsNotMetException(registrationDetailType, businessPartnerId, startBlocker.getType());
                });
    }


    private UUID resolveRequiredRegistrationId(final RegistrationDetailType registrationDetailType, final List<RegistrationReference> existingRegistrations) {
        final var applicationStartOption = ApplicationStartOption.fromRegistrationDetailType(registrationDetailType);
        return StartOptionRuleEngine.resolveRequiredRegistrationId(applicationStartOption, existingRegistrations)
                .orElse(null);
    }

    private Optional<ApplicationStartBlocker> getBlocker(final RegistrationDetailType registrationDetailType, final List<RegistrationReference> activeExistingRegistrations) {
        final var applicationStartOption = ApplicationStartOption.fromRegistrationDetailType(registrationDetailType);
        final StartOptionAssessment startOptionAssessment = StartOptionRuleEngine.assess(applicationStartOption, activeExistingRegistrations);
        return Optional.ofNullable(startOptionAssessment.blocker());
    }
}
