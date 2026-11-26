package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.RequestCustomerRevisionUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.application.ports.out.message.SendNotificationPort;
import ch.admin.bazg.prezius.application.application.services.ApplicationAuthorizationService;
import ch.admin.bazg.prezius.application.application.services.ApplicationStatusTransitionService;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTracker;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
class RequestCustomerRevisionHandler implements RequestCustomerRevisionUseCase {

    private final ApplicationAuthorizationService applicationAuthorizationService;
    private final ApplicationStatusTransitionService applicationStatusTransitionService;
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;
    private final SendNotificationPort sendNotificationPort;

    @Override
    @Transactional
    public void requestRevision(final Input input) {
        final var application = applicationAuthorizationService.getApplicationAsEmployee(input.applicationId(), input.allowedTypes());

        final var targetStatus = application.getStatus() == ApplicationStatus.SUBMITTED ? ApplicationStatus.CUSTOMER_REVIEW_REQUESTED : ApplicationStatus.FINAL_REWORK_REQUESTED;

        applicationStatusTransitionService.performAndRecordTransition(application, targetStatus, ActorType.EMPLOYEE_EMK, input.reason());

        final List<DocumentType> documentTypesToReupload = requestUploadAndPublishEvent(application, input);

        sendNotificationPort.sendRequestCustomerRevisionNotification(application, input.reason(), documentTypesToReupload);
    }

    private List<DocumentType> requestUploadAndPublishEvent(final Application application, final Input input) {
        final Map<UUID, RejectedDocument> rejectedDocumentsByDocumentId = input.documentsToReupload()
                                                                               .stream()
                                                                               .collect(Collectors.toMap(RejectedDocument::documentId, rejectedDocument -> rejectedDocument));

        final List<DocumentStatusTracker> trackersToReupload = application.getDocumentStatusTrackers()
                                                                          .stream()
                                                                          .filter(tracker -> rejectedDocumentsByDocumentId.containsKey(tracker.getId()))
                                                                          .toList();

        final List<PublishTransactionalEventsPort.RejectedDocument> rejectedDocuments = trackersToReupload
                .stream()
                .map(tracker -> new PublishTransactionalEventsPort.RejectedDocument(
                        tracker.getDocumentType(),
                        rejectedDocumentsByDocumentId.get(tracker.getId()).fileNames()
                ))
                .toList();

        final List<DocumentType> documentTypesToReupload = trackersToReupload
                .stream()
                .map(DocumentStatusTracker::getDocumentType)
                .toList();

        trackersToReupload.forEach(tracker -> tracker.requestReupload(rejectedDocumentsByDocumentId.get(tracker.getId()).fileNames()));
        publishTransactionalEventsPort.publishApplicationDocumentsRejectedEvent(application, rejectedDocuments);
        return documentTypesToReupload;
    }
}
