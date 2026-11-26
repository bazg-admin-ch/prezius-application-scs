package ch.admin.bazg.prezius.application.application.ports.out.message;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;

import java.util.List;

public interface SendNotificationPort {
    void sendApplicationAcceptedNotification(Application application);

    void sendRequestCustomerRevisionNotification(Application application, String reason, List<DocumentType> documentTypesToReupload);
}
