package ch.admin.bazg.prezius.application.adapter.out.kafka.notification;

import ch.admin.bazg.notification.infrastructure.kafka.event.Message;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Component
class NotificationMessages {

    static final Map<String, Locale> SUPPORTED_LANGUAGES;

    static {
        SUPPORTED_LANGUAGES = new LinkedHashMap<>();
        SUPPORTED_LANGUAGES.put("DE", Locale.GERMAN);
        SUPPORTED_LANGUAGES.put("FR", Locale.FRENCH);
        SUPPORTED_LANGUAGES.put("IT", Locale.ITALIAN);
        SUPPORTED_LANGUAGES.put("EN", Locale.ENGLISH);
    }

    private final MessageSource messageSource;

    NotificationMessages(final MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    List<Message> getApplicationAcceptedMessages(final RegistrationDetailType registrationDetailType, final String applicationNumber) {
        return SUPPORTED_LANGUAGES.entrySet().stream()
                .map(entry -> {
                    final String langCode = entry.getKey();
                    final Locale locale = entry.getValue();
                    final String detailTypeName = messageSource.getMessage(
                            "detail-type." + registrationDetailType.getName(), null, locale);
                    return Message.newBuilder()
                            .setLanguageCode(langCode)
                            .setSubject(messageSource.getMessage("application-accepted.subject", null, locale))
                            .setBody(messageSource.getMessage("application-accepted.body",
                                    new Object[]{applicationNumber, detailTypeName}, locale))
                            .build();
                })
                .toList();
    }

    List<Message> getRequestRevisionMessages(final String applicationNumber, final String reason,
                                             final List<DocumentType> documentTypes) {
        return SUPPORTED_LANGUAGES.entrySet().stream()
                .map(entry -> {
                    final String langCode = entry.getKey();
                    final Locale locale = entry.getValue();
                    final String formattedDocTypes = formatDocumentTypes(documentTypes, locale);
                    return Message.newBuilder()
                            .setLanguageCode(langCode)
                            .setSubject(messageSource.getMessage("request-revision.subject", null, locale))
                            .setBody(messageSource.getMessage("request-revision.body",
                                    new Object[]{applicationNumber, reason, formattedDocTypes}, locale))
                            .build();
                })
                .toList();
    }

    private String formatDocumentTypes(final List<DocumentType> documentTypes, final Locale locale) {
        return documentTypes.stream()
                .map(dt -> {
                    final String key = "document-label." + dt.name();
                    return messageSource.getMessage(key, null, dt.name(), locale);
                })
                .collect(Collectors.joining(System.lineSeparator()));
    }
}
