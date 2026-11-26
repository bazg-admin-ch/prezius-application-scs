package ch.admin.bazg.prezius.application.adapter.out.kafka;

import ch.admin.bazg.prezius.event.application.ApplicationApprovedReference;
import ch.admin.bazg.prezius.event.application.ApplicationType;
import ch.admin.bazg.prezius.event.application.PreziusApplicationApprovedEvent;
import ch.admin.bazg.prezius.event.application.PreziusApplicationApprovedReferences;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventBuilder;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;

import java.util.UUID;

class PreziusApplicationApprovedEventBuilder extends AvroDomainEventBuilder<PreziusApplicationApprovedEventBuilder, PreziusApplicationApprovedEvent> {

    private UUID applicationId;
    private ApplicationType applicationType;

    private PreziusApplicationApprovedEventBuilder() {
        super(PreziusApplicationApprovedEvent::new);
    }

    public static PreziusApplicationApprovedEventBuilder create() {
        return new PreziusApplicationApprovedEventBuilder();
    }

    public PreziusApplicationApprovedEventBuilder application(final UUID applicationId) {
        this.applicationId = applicationId;

        return this;
    }

    public PreziusApplicationApprovedEventBuilder applicationType(final ApplicationType applicationType) {
        this.applicationType = applicationType;

        return this;
    }

    @Override
    protected String getServiceName() {
        return KafkaProducerContractConfig.SERVICE_NAME;
    }

    @Override
    protected String getSystemName() {
        return KafkaProducerContractConfig.SYSTEM_NAME;
    }

    @Override
    protected PreziusApplicationApprovedEventBuilder self() {
        return this;
    }

    @Override
    public PreziusApplicationApprovedEvent build() {
        if (this.applicationId == null) {
            throw AvroMessageBuilderException.propertyNull("PreziusApplicationApprovedEvent.application");
        }

        final ApplicationApprovedReference reference = ApplicationApprovedReference.newBuilder()
                .setApplicationId(applicationId.toString())
                .setApplicationType(applicationType)
                .build();

        final PreziusApplicationApprovedReferences references = PreziusApplicationApprovedReferences.newBuilder()
                .setApplicationApprovedReference(reference)
                .build();

        setReferences(references);

        return super.build();
    }
}
