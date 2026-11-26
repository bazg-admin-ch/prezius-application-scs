package ch.admin.bazg.prezius.application.adapter.out.kafka.notification;

import ch.admin.bazg.notification.infrastructure.kafka.event.Attachment;
import ch.admin.bazg.notification.infrastructure.kafka.event.Attachments;
import ch.admin.bazg.notification.infrastructure.kafka.event.Message;
import ch.admin.bazg.notification.infrastructure.kafka.event.NotificationCreateNotificationCommand;
import ch.admin.bazg.prezius.application.common.AvroWhitelistExtension;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(AvroWhitelistExtension.class)
class NotificationCreateNotificationCommandBuilderTest {

    private static final String BUSINESS_PARTNER_ID = "business-partner-id";
    private static final Integer APPLICATION_ID = 81;
    private static final String BUSINESS_PARTNER_ROLE = "ZKH16";
    private static final String NOTIFICATION_LINK = "http://localhost:4297/applications/application-id";
    private static final String DEFAULT_NOTIFICATION_TYPE = "f33d3ebd-2c86-4850-9e72-55f6f15049b8";

    @Test
    void build_whenAllRequiredFieldsAreProvided_thenPopulateCommandPayload() {
        final List<Message> messages = validMessages();
        final List<Attachments> attachments = validAttachments();

        final NotificationCreateNotificationCommand command = validBuilder()
                .messages(messages)
                .attachments(attachments)
                .build();

        assertThat(command.getIdentity().getIdempotenceId()).isNotBlank();
        assertThat(command.getPayload().getNotificationTypeUUID()).isEqualTo(DEFAULT_NOTIFICATION_TYPE);
        assertThat(command.getPayload().getApplicationID()).isEqualTo(APPLICATION_ID);
        assertThat(command.getPayload().getValidFrom()).isEqualTo(LocalDate.now().toString());
        assertThat(command.getPayload().getValidTo()).isEqualTo(LocalDate.now().plusYears(1).toString());
        assertThat(command.getPayload().getMessages()).containsExactlyElementsOf(messages);
        assertThat(command.getPayload().getTarget().getBusinessPartnerForeignIDs()).containsExactly(BUSINESS_PARTNER_ID);
        assertThat(command.getPayload().getTarget().getProfileGroupForeignIDs()).containsExactly(BUSINESS_PARTNER_ROLE);
        assertThat(command.getPayload().getAttachments()).isEqualTo(attachments);
    }

    @Test
    void build_whenBusinessPartnerIdIsMissing_thenThrowException() {
        assertThatThrownBy(() -> NotificationCreateNotificationCommandBuilder.create()
                .applicationId(APPLICATION_ID)
                .businessPartnerRole(BUSINESS_PARTNER_ROLE)
                .notificationLink(NOTIFICATION_LINK)
                .messages(validMessages())
                .attachments(validAttachments())
                .build()).isInstanceOf(AvroMessageBuilderException.class);
    }

    @Test
    void build_whenApplicationIdIsMissing_thenThrowException() {
        assertThatThrownBy(() -> NotificationCreateNotificationCommandBuilder.create()
                .businessPartnerId(BUSINESS_PARTNER_ID)
                .businessPartnerRole(BUSINESS_PARTNER_ROLE)
                .notificationLink(NOTIFICATION_LINK)
                .messages(validMessages())
                .attachments(validAttachments())
                .build()).isInstanceOf(AvroMessageBuilderException.class);
    }

    @Test
    void build_whenBusinessPartnerRoleIsMissing_thenThrowException() {
        assertThatThrownBy(() -> NotificationCreateNotificationCommandBuilder.create()
                .businessPartnerId(BUSINESS_PARTNER_ID)
                .applicationId(APPLICATION_ID)
                .notificationLink(NOTIFICATION_LINK)
                .messages(validMessages())
                .attachments(validAttachments())
                .build()).isInstanceOf(AvroMessageBuilderException.class);
    }

    @Test
    void build_whenNotificationLinkIsMissing_thenThrowException() {
        assertThatThrownBy(() -> NotificationCreateNotificationCommandBuilder.create()
                .businessPartnerId(BUSINESS_PARTNER_ID)
                .applicationId(APPLICATION_ID)
                .businessPartnerRole(BUSINESS_PARTNER_ROLE)
                .messages(validMessages())
                .attachments(validAttachments())
                .build()).isInstanceOf(AvroMessageBuilderException.class);
    }

    @Test
    void build_whenMessagesAreMissing_thenThrowException() {
        assertThatThrownBy(() -> validBuilder()
                .attachments(validAttachments())
                .build()).isInstanceOf(AvroMessageBuilderException.class);
    }

    @Test
    void build_whenMessagesCountIsInvalid_thenThrowException() {
        assertThatThrownBy(() -> validBuilder()
                .messages(validMessages().subList(0, 3))
                .attachments(validAttachments())
                .build()).isInstanceOf(AvroMessageBuilderException.class);
    }

    @Test
    void build_whenAttachmentsAreMissing_thenThrowException() {
        assertThatThrownBy(() -> validBuilder()
                .messages(validMessages())
                .build()).isInstanceOf(AvroMessageBuilderException.class);
    }

    private static NotificationCreateNotificationCommandBuilder validBuilder() {
        return NotificationCreateNotificationCommandBuilder.create()
                .businessPartnerId(BUSINESS_PARTNER_ID)
                .applicationId(APPLICATION_ID)
                .businessPartnerRole(BUSINESS_PARTNER_ROLE)
                .notificationLink(NOTIFICATION_LINK);
    }

    private static List<Message> validMessages() {
        return List.of(
                message("DE"),
                message("FR"),
                message("IT"),
                message("EN")
        );
    }

    private static Message message(final String languageCode) {
        return Message.newBuilder()
                .setLanguageCode(languageCode)
                .setSubject("subject-" + languageCode)
                .setBody("body-" + languageCode)
                .build();
    }

    private static List<Attachments> validAttachments() {
        return List.of(Attachments.newBuilder()
                .setAttachment(List.of(
                        Attachment.newBuilder().setLanguageCode("DE").setTitle("title").setLink(NOTIFICATION_LINK).build(),
                        Attachment.newBuilder().setLanguageCode("FR").setTitle("title").setLink(NOTIFICATION_LINK).build(),
                        Attachment.newBuilder().setLanguageCode("IT").setTitle("title").setLink(NOTIFICATION_LINK).build(),
                        Attachment.newBuilder().setLanguageCode("EN").setTitle("title").setLink(NOTIFICATION_LINK).build()
                ))
                .build());
    }
}
