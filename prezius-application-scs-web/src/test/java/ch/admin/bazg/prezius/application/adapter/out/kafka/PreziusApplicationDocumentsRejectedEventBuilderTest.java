package ch.admin.bazg.prezius.application.adapter.out.kafka;

import ch.admin.bazg.prezius.application.api.ui.model.RegistrationType;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.common.AvroWhitelistExtension;
import ch.admin.bazg.prezius.event.application.PreziusApplicationDocumentsRejectedEvent;
import ch.admin.bazg.prezius.event.application.RegistrationDetailType;
import ch.admin.bazg.prezius.event.application.RejectedDocument;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(AvroWhitelistExtension.class)
class PreziusApplicationDocumentsRejectedEventBuilderTest {

    @Test
    void build_whenValidApplication_thenSetParameters() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var application = ApplicationGenerator.generate(a -> a.businessPartner(businessPartner));
        final var rejectedDocuments = List.of(RejectedDocument.newBuilder()
                                                       .setDocumentType("TYPE1")
                                                       .setFileNames(List.of("file1.pdf"))
                                                       .build());
        final PreziusApplicationDocumentsRejectedEvent event = PreziusApplicationDocumentsRejectedEventBuilder
                .create()
                .application(application)
                .rejectedDocuments(rejectedDocuments)
                .idempotenceId(application.getId().toString())
                .build();

        assertThat(event.getReferences().getApplicationReference().getApplicationId()).isEqualTo(application.getId().toString());
        assertThat(event.getReferences().getApplicationReference().getApplicationBusinessId()).isEqualTo(application.getBusinessId());
        assertThat(event.getReferences().getApplicationReference().getRegistrationDetailType()).isEqualTo(RegistrationDetailType.valueOf(application.getRegistrationDetailType().getName()));
        assertThat(event.getReferences().getApplicationReference().getType()).isEqualTo(RegistrationType.LICENCE.name());
        assertThat(event.getReferences().getBusinessPartnerReference().getBusinessPartnerId()).isEqualTo(businessPartner.getId());
        assertThat(event.getPayload().getRejectedDocuments()).isEqualTo(rejectedDocuments);
        assertThat(event.getIdentity().getIdempotenceId()).isEqualTo(application.getId().toString());
    }

    @Test
    void build_whenRejectedDocumentsNotSet_thenDefaultsToEmptyList() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var application = ApplicationGenerator.generate(a -> a.businessPartner(businessPartner));

        final PreziusApplicationDocumentsRejectedEvent event = PreziusApplicationDocumentsRejectedEventBuilder
                .create()
                .application(application)
                .idempotenceId(application.getId().toString())
                .build();

        assertThat(event.getPayload().getRejectedDocuments()).isEmpty();
    }

    @Test
    void build_whenApplicationIsNull_thenThrowException() {
        assertThrows(AvroMessageBuilderException.class, () -> PreziusApplicationDocumentsRejectedEventBuilder
                .create()
                .application(null)
                .idempotenceId("123")
                .build());
    }
}
