package ch.admin.bazg.prezius.application.adapter.out.kafka;

import ch.admin.bazg.prezius.application.common.AvroWhitelistExtension;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.event.application.draftrequireddocumentschanged.v1.PreziusDraftApplicationRequiredDocumentsChangedEvent;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(AvroWhitelistExtension.class)
class PreziusDraftApplicationRequiredDocumentsChangedEventBuilderTest {

    @Test
    void givenApplicationWithSubmissionDocuments_whenBuild_thenPayloadContainsSubmissionDocumentTypes() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var application = Application.createNewRegistration(MarkType.RESPONSIBILITY_MARK, businessPartner, null, MarkImageSourceType.UPLOAD, "Juwelier", null, null);

        final PreziusDraftApplicationRequiredDocumentsChangedEvent event = PreziusDraftApplicationRequiredDocumentsChangedEventBuilder
                .create()
                .application(application)
                .idempotenceId("test-id")
                .build();

        assertThat(event.getReferences().getApplicationReference().getApplicationId()).isEqualTo(application.getId().toString());
        assertThat(event.getReferences().getBusinessPartnerReference().getBusinessPartnerId()).isEqualTo(businessPartner.getId());
        assertThat(event.getPayload().getRequiredSubmissionDocumentTypes()).containsExactlyInAnyOrder("EXTRACT_OF_COMMERCIAL_REGISTER", "MARK_IMAGE");
    }

    @Test
    void givenApplicationIsNull_whenBuild_thenThrowException() {
        final var builder = PreziusDraftApplicationRequiredDocumentsChangedEventBuilder
                .create()
                .idempotenceId("123");

        assertThrows(AvroMessageBuilderException.class, builder::build);
    }
}
