package ch.admin.bazg.prezius.application.domain.domainservice.transition;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTracker;
import ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.List;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class ApplicationDocumentService {

    public static boolean hasRequiredDocumentsUploaded(final Application application, final DocumentGate documentGate) {
        return getMissingDocumentTypes(application, documentGate).isEmpty();
    }

    @NotNull
    static List<DocumentType> getMissingDocumentTypes(final Application application) {
        final var documentGate = application.getStatus().getDocumentGate();
        return getMissingDocumentTypes(application, documentGate);
    }
    @NotNull
    static List<DocumentType> getMissingDocumentTypes(final Application application, final DocumentGate documentGate) {
        final var trackers = application.getDocumentStatusTrackers();
        return trackers.stream()
                       .filter(t -> t.getDocumentGate().getOrder() <= documentGate.getOrder())
                       .filter(t -> !t.isFulfilled())
                       .map(DocumentStatusTracker::getDocumentType)
                       .toList();
    }
}
