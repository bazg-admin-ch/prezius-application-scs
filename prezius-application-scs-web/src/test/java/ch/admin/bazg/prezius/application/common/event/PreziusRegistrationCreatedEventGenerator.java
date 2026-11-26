package ch.admin.bazg.prezius.application.common.event;

import ch.admin.bazg.prezius.event.registration.v1.PreziusRegistrationCreatedEvent;
import ch.admin.bazg.prezius.event.registration.v1.PreziusRegistrationCreatedEventReferences;
import ch.admin.bazg.prezius.event.registration.v1.RegistrationCreatedReference;
import ch.admin.bazg.prezius.event.registration.v1.RegistrationSubtype;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventIdentity;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventPublisher;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventType;

import java.time.Instant;
import java.util.UUID;

public class PreziusRegistrationCreatedEventGenerator {

    public PreziusRegistrationCreatedEvent generate(final UUID registrationId) {
        return generate(registrationId, null, false);
    }

    public PreziusRegistrationCreatedEvent generate(final UUID registrationId, final UUID createdByApplicationId, final boolean isPrimaryRegistration) {
        return PreziusRegistrationCreatedEvent
                .newBuilder()
                .setIdentity(AvroDomainEventIdentity
                                     .newBuilder()
                                     .setEventId("12345678")
                                     .setIdempotenceId("abcdefgh")
                                     .setCreated(Instant.now())
                                     .build())
                .setType(AvroDomainEventType
                                 .newBuilder()
                                 .setName("PreziusRegistrationCreatedEvent")
                                 .setVersion("1.1.1")
                                 .build())
                .setPublisher(AvroDomainEventPublisher
                                      .newBuilder()
                                      .setSystem("Dazit")
                                      .setService("Prezius")
                                      .build())
                .setReferences(PreziusRegistrationCreatedEventReferences
                                       .newBuilder()
                                       .setRegistrationReference(RegistrationCreatedReference.newBuilder()
                                                                                             .setRegistrationId(registrationId.toString())
                                                                                             .setBusinessId("bid")
                                                                                             .setSubtype(RegistrationSubtype.ASSAYER_LICENCE)
                                                                                             .setCreatedByApplicationId(createdByApplicationId != null ? createdByApplicationId.toString() : null)
                                                                                             .setIsPrimaryRegistration(isPrimaryRegistration)
                                                                                             .build())
                                       .build())
                .setDomainEventVersion("1.1.1")
                .build();
    }
}
