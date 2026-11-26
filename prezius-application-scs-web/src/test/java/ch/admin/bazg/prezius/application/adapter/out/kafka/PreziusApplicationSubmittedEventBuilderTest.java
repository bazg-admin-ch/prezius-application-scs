package ch.admin.bazg.prezius.application.adapter.out.kafka;

import ch.admin.bazg.prezius.application.api.ui.model.RegistrationType;
import ch.admin.bazg.prezius.application.common.AvroWhitelistExtension;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.event.application.PreziusApplicationSubmittedEvent;
import ch.admin.bazg.prezius.event.application.RegistrationDetailType;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(AvroWhitelistExtension.class)
class PreziusApplicationSubmittedEventBuilderTest {

    @Test
    void build_whenValidApplication_thenSetParameters() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var application = ApplicationGenerator.generate(a -> a.businessPartner(businessPartner));
        final PreziusApplicationSubmittedEvent event = PreziusApplicationSubmittedEventBuilder
                .create()
                .application(application)
                .idempotenceId(application.getId().toString())
                .build();

        assertThat(event.getReferences().getApplicationReference().getApplicationId()).isEqualTo(application.getId().toString());
        assertThat(event.getReferences().getApplicationReference().getApplicationBusinessId()).isEqualTo(application.getBusinessId());
        assertThat(event.getReferences().getApplicationReference().getRegistrationDetailType()).isEqualTo(RegistrationDetailType.valueOf(application.getRegistrationDetailType().getName()));
        assertThat(event.getReferences().getApplicationReference().getType()).isEqualTo(RegistrationType.LICENCE.name());
        assertThat(event.getReferences().getBusinessPartnerReference().getBusinessPartnerId()).isEqualTo(businessPartner.getId());
        assertThat(event.getIdentity().getIdempotenceId()).isEqualTo(application.getId().toString());
    }

    @Test
    void build_whenApplicationIsNull_thenThrowException() {
        assertThrows(AvroMessageBuilderException.class, () -> PreziusApplicationSubmittedEventBuilder
                .create()
                .application(null)
                .idempotenceId("123")
                .build());
    }
}
