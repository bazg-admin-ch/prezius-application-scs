package ch.admin.bazg.prezius.application.adapter.out.kafka.notification;

import ch.admin.bazg.notification.infrastructure.kafka.event.NotificationCreateNotificationCommand;
import ch.admin.bazg.prezius.application.application.ports.out.message.SendNotificationPort;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Profile("!notification-mock")
@RequiredArgsConstructor
@Slf4j
class NotificationKafkaAdapter implements SendNotificationPort {

    private static final String LOG_MESSAGE = "Sent %s: {}.".formatted(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC);

    private final TransactionalOutbox outbox;
    private final NotificationProperties notificationProperties;
    private final NotificationMessages notificationMessages;
    private final NotificationAttachments notificationAttachments;

    @Override
    public void sendApplicationAcceptedNotification(final Application application) {
        final var command = NotificationCreateNotificationCommandBuilder.create()
                .businessPartnerId(application.getBusinessPartner().getId())
                .businessPartnerRole(notificationProperties.businessPartnerRole())
                .applicationId(notificationProperties.applicationId())
                .notificationLink(notificationProperties.applicationDetailUrl())
                .messages(notificationMessages.getApplicationAcceptedMessages(
                        application.getRegistrationDetailType(), application.getBusinessId()))
                .attachments(notificationAttachments.buildAttachmentsList(
                        notificationProperties.applicationDetailUrl()))
                .build();
        outbox.sendMessage(command, NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC);

        log.info(LOG_MESSAGE, application.getBusinessPartner().getId());
    }

    @Override
    public void sendRequestCustomerRevisionNotification(final Application application, final String reason,
                                                        final List<DocumentType> documentTypesToReupload) {
        final String applicationNumber = application.getBusinessId();
        final String notificationLink = generateApplicationDetailLink(application);
        final var command = NotificationCreateNotificationCommandBuilder.create()
                .businessPartnerId(application.getBusinessPartner().getId())
                .businessPartnerRole(notificationProperties.businessPartnerRole())
                .applicationId(notificationProperties.applicationId())
                .notificationLink(notificationLink)
                .messages(notificationMessages.getRequestRevisionMessages(
                        applicationNumber, reason, documentTypesToReupload))
                .attachments(notificationAttachments.buildAttachmentsList(notificationLink))
                .build();
        outbox.sendMessage(command, NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC);

        log.info(LOG_MESSAGE, application.getBusinessPartner().getId());
    }

    private String generateApplicationDetailLink(final Application application) {
        return "%s/views/application/%s".formatted(notificationProperties.applicationDetailUrl(), application.getId());
    }
}
