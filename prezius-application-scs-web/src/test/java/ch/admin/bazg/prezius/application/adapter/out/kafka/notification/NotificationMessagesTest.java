package ch.admin.bazg.prezius.application.adapter.out.kafka.notification;

import ch.admin.bazg.notification.infrastructure.kafka.event.Message;
import ch.admin.bazg.prezius.application.common.AvroWhitelistExtension;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(AvroWhitelistExtension.class)
class NotificationMessagesTest {

    private NotificationMessages notificationMessages;

    @BeforeEach
    void setUp() {
        final var messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("messages");
        messageSource.setDefaultEncoding("UTF-8");
        notificationMessages = new NotificationMessages(messageSource);
    }

    @Test
    void getApplicationAcceptedMessages_returnsMessagesInAllLanguages() {
        final List<Message> messages = notificationMessages.getApplicationAcceptedMessages(
                MarkType.RESPONSIBILITY_MARK, "APP-001");

        assertThat(messages).hasSize(4);
        assertThat(messages).extracting(m -> m.getLanguageCode().toString())
                .containsExactly("DE", "FR", "IT", "EN");
    }

    @Test
    void getApplicationAcceptedMessages_germanMessage_containsCorrectContent() {
        final List<Message> messages = notificationMessages.getApplicationAcceptedMessages(
                MarkType.RESPONSIBILITY_MARK, "APP-001");

        final Message de = messages.get(0);
        assertThat(de.getSubject().toString()).isEqualTo("Ihr Gesuch wurde akzeptiert");
        assertThat(de.getBody().toString()).contains("APP-001", "Verantwortlichkeitsmarke");
        assertThat(de.getBody().toString()).startsWith("<p>Guten Tag</p");
    }

    @Test
    void getApplicationAcceptedMessages_frenchMessage_containsCorrectContent() {
        final List<Message> messages = notificationMessages.getApplicationAcceptedMessages(
                MarkType.RESPONSIBILITY_MARK, "APP-001");

        final Message fr = messages.get(1);
        assertThat(fr.getSubject().toString()).isEqualTo("Votre demande a été acceptée");
        assertThat(fr.getBody().toString()).contains("APP-001", "Poinçon de maître");
        assertThat(fr.getBody().toString()).startsWith("<p>Bonjour</p>");
    }

    @Test
    void getApplicationAcceptedMessages_resolvesDetailTypePlaceholder() {
        final List<Message> messages = notificationMessages.getApplicationAcceptedMessages(
                MarkType.MELTERS_MARK, "APP-002");

        assertThat(messages.get(0).getBody().toString()).contains("Schmelzerzeichen");
        assertThat(messages.get(1).getBody().toString()).contains("Poinçon de fondeur");
        assertThat(messages.get(2).getBody().toString()).contains("Marchio di fonditore");
        assertThat(messages.get(3).getBody().toString()).contains("Melter's mark");
    }

    @Test
    void getRequestRevisionMessages_returnsMessagesInAllLanguages() {
        final List<Message> messages = notificationMessages.getRequestRevisionMessages(
                "APP-003", "Documents need updating",
                List.of(DocumentType.MARK_IMAGE, DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER));

        assertThat(messages).hasSize(4);
        assertThat(messages).extracting(m -> m.getLanguageCode().toString())
                .containsExactly("DE", "FR", "IT", "EN");
    }

    @Test
    void getRequestRevisionMessages_containsApplicationNumberAndReason() {
        final List<Message> messages = notificationMessages.getRequestRevisionMessages(
                "APP-003", "Documents need updating",
                List.of(DocumentType.MARK_IMAGE));

        assertThat(messages).isNotEmpty();
        assertThat(messages).allSatisfy(message -> {
            assertThat(message.getBody().toString()).contains("APP-003");
            assertThat(message.getBody().toString()).contains("Documents need updating");
        });
    }

    @Test
    void getRequestRevisionMessages_containsTranslatedDocumentLabels() {
        final List<Message> messages = notificationMessages.getRequestRevisionMessages(
                "APP-003", "Reason",
                List.of(DocumentType.MARK_IMAGE, DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER));

        assertThat(messages.get(0).getBody().toString()).contains("Markenbild", "Auszug aus dem Handelsregister");
        assertThat(messages.get(1).getBody().toString()).contains("Image de la marque", "Extrait du registre du commerce");
        assertThat(messages.get(2).getBody().toString()).contains("Immagine del marchio", "Estratto dal registro di commercio");
        assertThat(messages.get(3).getBody().toString()).contains("Image of the mark", "Extract from the commercial register");
    }
}
