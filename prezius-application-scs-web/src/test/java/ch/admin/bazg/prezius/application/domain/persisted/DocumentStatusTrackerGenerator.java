package ch.admin.bazg.prezius.application.domain.persisted;

import ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;

import java.util.function.UnaryOperator;

public class DocumentStatusTrackerGenerator {

    public static DocumentStatusTracker generate(final Application application,
                                                 final UnaryOperator<DocumentStatusTracker.DocumentStatusTrackerBuilder> decorator) {
        final DocumentStatusTracker documentStatusTracker = DocumentStatusTracker.createNew(
                application,
                DocumentType.MARK_IMAGE,
                DocumentGate.SUBMISSION
        );

        if (decorator != null) {
            return decorator.apply(documentStatusTracker.toBuilder()).build();
        }
        return documentStatusTracker;
    }
}
