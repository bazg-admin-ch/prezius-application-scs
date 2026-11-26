package ch.admin.bazg.prezius.application.adapter.out.mock.notification;

import ch.admin.bazg.prezius.application.application.ports.out.message.SendNotificationPort;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.List;

@Profile("notification-mock")
@Service
@NoArgsConstructor
@Slf4j
class NotificationMockAdapter implements SendNotificationPort {

    @Override
    public void sendApplicationAcceptedNotification(final Application application) {
        log.info("Sending application accepted notification for BP {}", application.getBusinessPartner().getId());
    }

    @Override
    public void sendRequestCustomerRevisionNotification(final Application application, final String reason,
                                                        final List<DocumentType> documentTypesToReupload) {
        log.info("Mock: Sending request customer revision notification for application {}, reason: {}, document types: {}",
                application.getId(), reason, documentTypesToReupload);
    }
}
