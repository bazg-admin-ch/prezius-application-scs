package ch.admin.bazg.prezius.application.adapter.out.kafka;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.event.application.ApplicationSubmittedReference;
import ch.admin.bazg.prezius.event.application.BusinessPartnerReference;
import ch.admin.bazg.prezius.event.application.PreziusApplicationSubmittedEvent;
import ch.admin.bazg.prezius.event.application.PreziusApplicationSubmittedEventReferences;
import ch.admin.bazg.prezius.event.application.RegistrationDetailType;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventBuilder;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;

class PreziusApplicationSubmittedEventBuilder extends AvroDomainEventBuilder<PreziusApplicationSubmittedEventBuilder, PreziusApplicationSubmittedEvent> {

    private Application application;

    private PreziusApplicationSubmittedEventBuilder() {
        super(PreziusApplicationSubmittedEvent::new);
    }

    public static PreziusApplicationSubmittedEventBuilder create() {
        return new PreziusApplicationSubmittedEventBuilder();
    }

    public PreziusApplicationSubmittedEventBuilder application(final Application application) {
        this.application = application;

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
    protected PreziusApplicationSubmittedEventBuilder self() {
        return this;
    }

    @Override
    public PreziusApplicationSubmittedEvent build() {
        if (this.application == null) {
            throw AvroMessageBuilderException.propertyNull("PreziusApplicationSubmittedEvent.application");
        }

        final ApplicationSubmittedReference applicationReference = ApplicationSubmittedReference.newBuilder()
                .setApplicationId(application.getId().toString())
                .setApplicationBusinessId(application.getBusinessId())
                .setRegistrationDetailType(RegistrationDetailType.valueOf(application.getRegistrationDetailType().getName()))
                .build();

        final BusinessPartnerReference businessPartnerReference = BusinessPartnerReference.newBuilder()
                .setBusinessPartnerId(application.getBusinessPartner().getId())
                .build();

        final PreziusApplicationSubmittedEventReferences references = PreziusApplicationSubmittedEventReferences.newBuilder()
                .setApplicationReference(applicationReference)
                .setBusinessPartnerReference(businessPartnerReference)
                .build();

        setReferences(references);

        return super.build();
    }
}
