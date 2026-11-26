package ch.admin.bazg.prezius.application.adapter.out.kafka;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.event.application.canceled.v1.ApplicationCanceledReferences;
import ch.admin.bazg.prezius.event.application.canceled.v1.ApplicationReference;
import ch.admin.bazg.prezius.event.application.canceled.v1.PreziusApplicationCanceledEvent;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventBuilder;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;

class PreziusApplicationCanceledEventBuilder extends AvroDomainEventBuilder<PreziusApplicationCanceledEventBuilder, PreziusApplicationCanceledEvent> {

    private Application application;
    private ApplicationStatus previousStatus;

    private PreziusApplicationCanceledEventBuilder() {
        super(PreziusApplicationCanceledEvent::new);
    }

    public static PreziusApplicationCanceledEventBuilder create() {
        return new PreziusApplicationCanceledEventBuilder();
    }

    public PreziusApplicationCanceledEventBuilder application(final Application application) {
        this.application = application;
        return this;
    }

    public PreziusApplicationCanceledEventBuilder previousStatus(final ApplicationStatus previousStatus) {
        this.previousStatus = previousStatus;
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
    protected PreziusApplicationCanceledEventBuilder self() {
        return this;
    }

    @Override
    public PreziusApplicationCanceledEvent build() {
        if (this.application == null) {
            throw AvroMessageBuilderException.propertyNull("PreziusApplicationCanceledEvent.application");
        }
        if (this.previousStatus == null) {
            throw AvroMessageBuilderException.propertyNull("PreziusApplicationCanceledEvent.previousStatus");
        }

        // The 'accepted' field is true if the application has previously been accepted by an employee
        // This is the case when the previous status phase is greater than the phase of SUBMITTED status
        final boolean accepted = previousStatus.getPhase() > ApplicationStatus.SUBMITTED.getPhase();

        final ApplicationReference applicationReference = ApplicationReference.newBuilder()
                .setApplicationId(application.getId().toString())
                .setApplicationBusinessId(application.getBusinessId())
                .setAccepted(accepted)
                .build();

        final ApplicationCanceledReferences references = ApplicationCanceledReferences.newBuilder()
                .setApplicationReference(applicationReference)
                .build();

        setReferences(references);

        return super.build();
    }
}
