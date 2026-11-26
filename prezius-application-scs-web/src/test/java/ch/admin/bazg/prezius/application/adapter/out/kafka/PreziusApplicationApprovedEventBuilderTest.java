package ch.admin.bazg.prezius.application.adapter.out.kafka;

import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.common.AvroWhitelistExtension;
import ch.admin.bazg.prezius.event.application.PreziusApplicationApprovedEvent;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(AvroWhitelistExtension.class)
class PreziusApplicationApprovedEventBuilderTest {

    @Test
    void build_whenValidApplication_thenSetParameters() {
        final var application = ApplicationGenerator.generateWithApplicationType(ApplicationType.NEW_REGISTRATION);
        final PreziusApplicationApprovedEvent event = PreziusApplicationApprovedEventBuilder
                .create()
                .application(application.getId())
                .applicationType(ch.admin.bazg.prezius.event.application.ApplicationType.valueOf(application.getApplicationType().name()))
                .idempotenceId(application.getId().toString())
                .build();

        assertThat(event.getReferences().getApplicationApprovedReference().getApplicationId()).isEqualTo(application.getId().toString());
        assertThat(event.getReferences().getApplicationApprovedReference().getApplicationType())
                .isEqualTo(ch.admin.bazg.prezius.event.application.ApplicationType.NEW_REGISTRATION);
        assertThat(event.getIdentity().getIdempotenceId()).isEqualTo(application.getId().toString());
    }

    @Test
    void build_whenApplicationIsNull_thenThrowException() {
        final var builder = PreziusApplicationApprovedEventBuilder
                .create()
                .application(null)
                .idempotenceId("123");
        assertThrows(AvroMessageBuilderException.class, builder::build);
    }
}
