package ch.admin.bazg.prezius.application.adapter.out.kafka;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.event.application.ApplicationReadyForApprovalReference;
import ch.admin.bazg.prezius.event.application.BusinessPartnerReference;
import ch.admin.bazg.prezius.event.application.PreziusApplicationReadyForApprovalEvent;
import ch.admin.bazg.prezius.event.application.PreziusApplicationReadyForApprovalEventReferences;
import ch.admin.bazg.prezius.event.application.RegistrationDetailType;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventBuilder;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;

class PreziusApplicationReadyForApprovalEventBuilder extends AvroDomainEventBuilder<PreziusApplicationReadyForApprovalEventBuilder, PreziusApplicationReadyForApprovalEvent> {

    private Application application;

    private PreziusApplicationReadyForApprovalEventBuilder() {
        super(PreziusApplicationReadyForApprovalEvent::new);
    }

    public static PreziusApplicationReadyForApprovalEventBuilder create() {
        return new PreziusApplicationReadyForApprovalEventBuilder();
    }

    public PreziusApplicationReadyForApprovalEventBuilder application(final Application application) {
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
    protected PreziusApplicationReadyForApprovalEventBuilder self() {
        return this;
    }

    @Override
    public PreziusApplicationReadyForApprovalEvent build() {
        if (this.application == null) {
            throw AvroMessageBuilderException.propertyNull("PreziusApplicationReadyForApprovalEvent.application");
        }

        final ApplicationReadyForApprovalReference applicationReference = ApplicationReadyForApprovalReference.newBuilder()
                .setApplicationId(application.getId().toString())
                .setApplicationBusinessId(application.getBusinessId())
                .setRegistrationDetailType(RegistrationDetailType.valueOf(application.getRegistrationDetailType().getName()))
                .build();

        final BusinessPartnerReference businessPartnerReference = BusinessPartnerReference.newBuilder()
                .setBusinessPartnerId(application.getBusinessPartner().getId())
                .build();

        final PreziusApplicationReadyForApprovalEventReferences references = PreziusApplicationReadyForApprovalEventReferences.newBuilder()
                .setApplicationReference(applicationReference)
                .setBusinessPartnerReference(businessPartnerReference)
                .build();

        setReferences(references);

        return super.build();
    }
}
