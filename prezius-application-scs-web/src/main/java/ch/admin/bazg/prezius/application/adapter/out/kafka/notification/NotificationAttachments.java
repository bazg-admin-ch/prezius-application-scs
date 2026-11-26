package ch.admin.bazg.prezius.application.adapter.out.kafka.notification;

import ch.admin.bazg.notification.infrastructure.kafka.event.Attachment;
import ch.admin.bazg.notification.infrastructure.kafka.event.Attachments;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
class NotificationAttachments {

    private final MessageSource messageSource;

    NotificationAttachments(final MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    List<Attachments> buildAttachmentsList(final String deepLink) {
        final List<Attachment> attachments = NotificationMessages.SUPPORTED_LANGUAGES.entrySet().stream()
                .map(entry -> Attachment.newBuilder()
                        .setLanguageCode(entry.getKey())
                        .setTitle(messageSource.getMessage("attachment.title", null, entry.getValue()))
                        .setLink(deepLink)
                        .build())
                .toList();
        return List.of(Attachments.newBuilder().setAttachment(attachments).build());
    }
}
