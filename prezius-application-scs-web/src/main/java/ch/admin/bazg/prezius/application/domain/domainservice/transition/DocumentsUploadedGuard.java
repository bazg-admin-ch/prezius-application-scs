package ch.admin.bazg.prezius.application.domain.domainservice.transition;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
class DocumentsUploadedGuard implements TransitionGuard {

    @Override
    public Decision determineDecision(final Application application, final ActorType ignore) {
        final var missingDocumentTypes = ApplicationDocumentService.getMissingDocumentTypes(application);
        if (missingDocumentTypes.isEmpty()) {
            return Decision.allowed();
        }
        return Decision.denied(ViolatedReasonType.MISSING_DOCUMENTS, missingDocumentTypes);
    }

}