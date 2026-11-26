package ch.admin.bazg.prezius.application.application.ports.out.message;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;

import java.util.List;

public interface PublishTransactionalEventsPort {

    void publishApplicationApprovedEvent(Application application);

    void publishApplicationAcceptedEvent(Application application);

    void publishApplicationCanceledEvent(Application application, ApplicationStatus previousStatus);

    void publishApplicationCreatedEvent(Application application);

    void publishApplicationDeletedEvent(Application application);

    void publishApplicationDocumentsRejectedEvent(Application application, List<RejectedDocument> rejectedDocuments);

    void publishApplicationReadyForApprovalEvent(Application application);

    void publishDraftApplicationRequiredDocumentsChangedEvent(Application application);

    void publishApplicationSubmittedEvent(Application application);

    record RejectedDocument(DocumentType documentType, List<String> fileNames) {
    }
}
