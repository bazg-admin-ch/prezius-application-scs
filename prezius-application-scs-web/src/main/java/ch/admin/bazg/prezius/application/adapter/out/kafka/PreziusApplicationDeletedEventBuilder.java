package ch.admin.bazg.prezius.application.adapter.out.kafka;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.event.application.ApplicationDeletedReference;
import ch.admin.bazg.prezius.event.application.BusinessPartnerReference;
import ch.admin.bazg.prezius.event.application.PreziusApplicationDeletedEvent;
import ch.admin.bazg.prezius.event.application.PreziusApplicationDeletedEventReferences;
import ch.admin.bazg.prezius.event.application.RegistrationDetailType;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventBuilder;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;

class PreziusApplicationDeletedEventBuilder extends AvroDomainEventBuilder<PreziusApplicationDeletedEventBuilder, PreziusApplicationDeletedEvent> {

    private Application application;

    private PreziusApplicationDeletedEventBuilder() {
        super(PreziusApplicationDeletedEvent::new);
    }

    public static PreziusApplicationDeletedEventBuilder create() {
        return new PreziusApplicationDeletedEventBuilder();
    }

    public PreziusApplicationDeletedEventBuilder application(final Application application) {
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
    protected PreziusApplicationDeletedEventBuilder self() {
        return this;
    }

    @Override
    public PreziusApplicationDeletedEvent build() {
        if (this.application == null) {
            throw AvroMessageBuilderException.propertyNull("PreziusApplicationDeletedEvent.application");
        }

        final ApplicationDeletedReference applicationReference = ApplicationDeletedReference.newBuilder()
                .setApplicationId(application.getId().toString())
                .setApplicationBusinessId(application.getBusinessId())
                .setRegistrationDetailType(RegistrationDetailType.valueOf(application.getRegistrationDetailType().getName()))
                .build();

        final BusinessPartnerReference businessPartnerReference = BusinessPartnerReference.newBuilder()
                .setBusinessPartnerId(application.getBusinessPartner().getId())
                .build();

        final PreziusApplicationDeletedEventReferences references = PreziusApplicationDeletedEventReferences.newBuilder()
                .setApplicationReference(applicationReference)
                .setBusinessPartnerReference(businessPartnerReference)
                .build();

        setReferences(references);

        return super.build();
    }
}
