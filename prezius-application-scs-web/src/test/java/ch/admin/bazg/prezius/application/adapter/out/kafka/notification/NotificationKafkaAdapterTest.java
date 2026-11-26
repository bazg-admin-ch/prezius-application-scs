package ch.admin.bazg.prezius.application.adapter.out.kafka.notification;

import ch.admin.bazg.notification.infrastructure.kafka.event.Message;
import ch.admin.bazg.notification.infrastructure.kafka.event.NotificationCreateNotificationCommand;
import ch.admin.bazg.prezius.application.common.AvroWhitelistExtension;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(AvroWhitelistExtension.class)
@ExtendWith(MockitoExtension.class)
class NotificationKafkaAdapterTest {

    @Mock
    private TransactionalOutbox outbox;
    @Mock
    private NotificationProperties notificationProperties;

    private NotificationKafkaAdapter adapterUnderTest;

    private static final Integer APPLICATION_ID = 1;
    private static final String BUSINESS_PARTNER_ROLE = "businessPartnerRole";
    private static final String APPLICATION_DETAIL_URL = "https://example.com/application/detail";

    @BeforeEach
    void setUp() {
        final var messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("messages");
        messageSource.setDefaultEncoding("UTF-8");
        final var notificationMessages = new NotificationMessages(messageSource);
        final var notificationAttachments = new NotificationAttachments(messageSource);
        adapterUnderTest = new NotificationKafkaAdapter(outbox, notificationProperties, notificationMessages, notificationAttachments);
    }

    @Test
    void sendApplicationAcceptedNotification_whenCalled_thenCallTransactionalOutbox() {
        when(notificationProperties.applicationId()).thenReturn(APPLICATION_ID);
        when(notificationProperties.businessPartnerRole()).thenReturn(BUSINESS_PARTNER_ROLE);
        when(notificationProperties.applicationDetailUrl()).thenReturn(APPLICATION_DETAIL_URL);
        final var application = ApplicationGenerator.generate();

        adapterUnderTest.sendApplicationAcceptedNotification(application);

        final var argumentCaptor = ArgumentCaptor.forClass(NotificationCreateNotificationCommand.class);
        verify(outbox).sendMessage(argumentCaptor.capture(), eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
        final var payload = argumentCaptor.getValue().getPayload();
        assertThat(payload).isNotNull();
        assertThat(payload.getNotificationTypeUUID()).isNotBlank();
        assertThat(payload.getApplicationID()).isEqualTo(APPLICATION_ID);
        assertThat(payload.getMessages()).hasSize(4);
        assertThat(payload.getMessages()).extracting(Message::getLanguageCode)
                .containsExactly("DE", "FR", "IT", "EN");
        assertThat(payload.getMessages().getFirst().getSubject()).isEqualTo("Ihr Gesuch wurde akzeptiert");
        assertThat(payload.getMessages().getFirst().getBody())
                .startsWith("<p>Guten Tag</p>")
                .contains("Verantwortlichkeitsmarke", application.getBusinessId());
        assertThat(payload.getMessages().get(1).getBody()).contains("Poinçon de maître", application.getBusinessId());
        assertThat(payload.getMessages().get(2).getBody()).contains("Marchio d'artefice", application.getBusinessId());
        assertThat(payload.getMessages().get(3).getBody()).contains("Responsibility mark", application.getBusinessId());
        assertThat(payload.getTarget().getBusinessPartnerForeignIDs()).isEqualTo(List.of(application.getBusinessPartner().getId()));
        assertThat(payload.getTarget().getProfileGroupForeignIDs()).isEqualTo(List.of(BUSINESS_PARTNER_ROLE));
        assertThat(payload.getAttachments()).hasSize(1);
        assertThat(payload.getAttachments().getFirst().getAttachment()).hasSize(4);
        assertThat(payload.getAttachments().getFirst().getAttachment().getFirst().getLink()).isEqualTo(APPLICATION_DETAIL_URL);
    }

    @Test
    void sendRequestCustomerRevisionNotification_whenCalled_thenSendNotificationCommandWithDynamicMessages() {
        final var application = ApplicationGenerator.generate();
        final var reason = "Please upload updated documents";
        final var documentTypesToReupload = List.of(DocumentType.MARK_IMAGE, DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER);
        when(notificationProperties.applicationId()).thenReturn(81);
        when(notificationProperties.businessPartnerRole()).thenReturn("ZKH16");
        when(notificationProperties.applicationDetailUrl()).thenReturn("http://localhost:4297");

        adapterUnderTest.sendRequestCustomerRevisionNotification(application, reason, documentTypesToReupload);

        final var argumentCaptor = ArgumentCaptor.forClass(NotificationCreateNotificationCommand.class);
        verify(outbox).sendMessage(argumentCaptor.capture(), eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));

        final var command = argumentCaptor.getValue();
        final var payload = command.getPayload();
        final var expectedNotificationLink = "http://localhost:4297/views/application/%s".formatted(application.getId());

        assertThat(payload.getApplicationID()).isEqualTo(81);
        assertThat(payload.getTarget().getBusinessPartnerForeignIDs()).containsExactly(application.getBusinessPartner().getId());
        assertThat(payload.getTarget().getProfileGroupForeignIDs()).containsExactly("ZKH16");
        assertThat(payload.getAttachments()).singleElement().satisfies(attachments ->
                assertThat(attachments.getAttachment())
                        .hasSize(4)
                        .allSatisfy(attachment -> assertThat(attachment.getLink()).isEqualTo(expectedNotificationLink)));
        assertThat(payload.getMessages())
                .hasSize(4)
                .extracting(Message::getLanguageCode)
                .containsExactly("DE", "FR", "IT", "EN");
        assertThat(payload.getMessages())
                .allSatisfy(message -> assertThat(message.getBody()).contains(application.getBusinessId(), reason));
        assertThat(payload.getMessages()).satisfies(messages -> {
            assertThat(messages.get(0).getBody()).contains("Markenbild", "Auszug aus dem Handelsregister");
            assertThat(messages.get(1).getBody()).contains("Image de la marque", "Extrait du registre du commerce");
            assertThat(messages.get(2).getBody()).contains("Immagine del marchio", "Estratto dal registro di commercio");
            assertThat(messages.get(3).getBody()).contains("Image of the mark", "Extract from the commercial register");
        });
    }
}
