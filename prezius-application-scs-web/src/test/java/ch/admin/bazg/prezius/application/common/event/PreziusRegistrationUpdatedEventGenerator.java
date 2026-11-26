package ch.admin.bazg.prezius.application.common.event;

import ch.admin.bazg.prezius.event.registration.v1.PreziusRegistrationUpdatedEvent;
import ch.admin.bazg.prezius.event.registration.v1.PreziusRegistrationUpdatedEventReferences;
import ch.admin.bazg.prezius.event.registration.v1.RegistrationSubtype;
import ch.admin.bazg.prezius.event.registration.v1.RegistrationUpdatedReference;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventIdentity;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventPublisher;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventType;

import java.time.Instant;
import java.util.UUID;

public class PreziusRegistrationUpdatedEventGenerator {

    public PreziusRegistrationUpdatedEvent generate(final UUID registrationId) {
        return PreziusRegistrationUpdatedEvent
                .newBuilder()
                .setIdentity(AvroDomainEventIdentity
                                     .newBuilder()
                                     .setEventId("12345678")
                                     .setIdempotenceId("abcdefgh")
                                     .setCreated(Instant.now())
                                     .build())
                .setType(AvroDomainEventType
                                 .newBuilder()
                                 .setName("PreziusRegistrationUpdatedEvent")
                                 .setVersion("1.0.1")
                                 .build())
                .setPublisher(AvroDomainEventPublisher
                                      .newBuilder()
                                      .setSystem("Dazit")
                                      .setService("Prezius")
                                      .build())
                .setReferences(PreziusRegistrationUpdatedEventReferences
                                       .newBuilder()
                                       .setRegistrationReference(RegistrationUpdatedReference.newBuilder()
                                                                                             .setRegistrationId(registrationId.toString())
                                                                                             .setBusinessId("bid")
                                                                                             .setSubtype(RegistrationSubtype.ASSAYER_LICENCE)
                                                                                             .build())
                                       .build())
                .setDomainEventVersion("1.0.1")
                .build();
    }
}
