package ch.admin.bazg.prezius.application.application.implementation.lifecycle.updateapplication;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.UpdateApplicationDraftDetailsUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetRegistrationReferencePort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.StoreApplicationPort;
import ch.admin.bazg.prezius.application.application.services.ApplicationAuthorizationService;
import ch.admin.bazg.prezius.application.application.services.MarkImageSourceValidationService;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional
@RequiredArgsConstructor
class UpdateApplicationDraftDetailsHandler implements UpdateApplicationDraftDetailsUseCase {

    private final ApplicationAuthorizationService applicationAuthorizationService;
    private final GetRegistrationReferencePort getRegistrationReferencePort;
    private final StoreApplicationPort storeApplicationPort;
    private final MarkImageSourceValidationService markImageSourceValidationService;
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Override
    public void process(final Input input) {
        final var application = applicationAuthorizationService.getApplicationAsBusinessPartner(input.applicationId(), input.allowedBusinessPartnerId());

        if (application.getStatus() != ApplicationStatus.DRAFT) {
            throw new ApplicationDraftDetailsCannotBeUpdatedException(application.getId());
        }

        final var businessPartnerRegistrations = getRegistrationReferencePort.getAllByBusinessPartnerId(input.allowedBusinessPartnerId());
        final var markImageSourceRegistration = markImageSourceValidationService.validateAndResolve(
                application.getRegistrationDetailType(), input.markImageSourceRegistrationId(),
                input.markImageSourceType(), input.allowedBusinessPartnerId(), businessPartnerRegistrations);

        final var previousRequiredDocumentTypes = application.getRequiredDocumentTypes(DocumentGate.SUBMISSION);
        application.changeDraftDetails(markImageSourceRegistration, input.markImageSourceType(), input.businessActivity(), input.businessActivityTypes());
        storeApplicationPort.store(application);

        if (!previousRequiredDocumentTypes.equals(application.getRequiredDocumentTypes(DocumentGate.SUBMISSION))) {
            publishTransactionalEventsPort.publishDraftApplicationRequiredDocumentsChangedEvent(application);
        }
    }
}
