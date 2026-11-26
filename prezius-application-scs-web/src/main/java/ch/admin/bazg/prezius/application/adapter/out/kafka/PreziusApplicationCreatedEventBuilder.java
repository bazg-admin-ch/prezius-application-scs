package ch.admin.bazg.prezius.application.adapter.out.kafka;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bazg.prezius.event.application.ApplicationCreatedReference;
import ch.admin.bazg.prezius.event.application.ApplicationFlowType;
import ch.admin.bazg.prezius.event.application.ApplicationType;
import ch.admin.bazg.prezius.event.application.BusinessPartnerReference;
import ch.admin.bazg.prezius.event.application.PreziusApplicationCreatedEvent;
import ch.admin.bazg.prezius.event.application.PreziusApplicationCreatedEventReferences;
import ch.admin.bazg.prezius.event.application.PreziusApplicationCreatedPayload;
import ch.admin.bazg.prezius.event.application.RegistrationDetailType;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventBuilder;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;

class PreziusApplicationCreatedEventBuilder extends AvroDomainEventBuilder<PreziusApplicationCreatedEventBuilder, PreziusApplicationCreatedEvent> {

    private Application application;

    private PreziusApplicationCreatedEventBuilder() {
        super(PreziusApplicationCreatedEvent::new);
    }

    public static PreziusApplicationCreatedEventBuilder create() {
        return new PreziusApplicationCreatedEventBuilder();
    }

    public PreziusApplicationCreatedEventBuilder application(final Application application) {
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
    protected PreziusApplicationCreatedEventBuilder self() {
        return this;
    }

    @Override
    public PreziusApplicationCreatedEvent build() {
        if (this.application == null) {
            throw AvroMessageBuilderException.propertyNull("PreziusApplicationCreatedEvent.application");
        }

        final ApplicationCreatedReference applicationReference = ApplicationCreatedReference.newBuilder()
                .setApplicationId(application.getId().toString())
                .setApplicationBusinessId(application.getBusinessId())
                .setRegistrationDetailType(RegistrationDetailType.valueOf(application.getRegistrationDetailType().getName()))
                .setApplicationType(ApplicationType.valueOf(application.getApplicationType().name()))
                .setApplicationFlowType(ApplicationFlowType.valueOf(application.getApplicationFlowType().name()))
                .build();

        final BusinessPartnerReference businessPartnerReference = BusinessPartnerReference.newBuilder()
                .setBusinessPartnerId(application.getBusinessPartner().getId())
                .build();

        final PreziusApplicationCreatedEventReferences references = PreziusApplicationCreatedEventReferences.newBuilder()
                .setApplicationReference(applicationReference)
                .setBusinessPartnerReference(businessPartnerReference)
                .build();

        final PreziusApplicationCreatedPayload payload = PreziusApplicationCreatedPayload.newBuilder()
                .setRequiredDocumentTypes(application.getRequiredDocumentTypes(DocumentGate.SUBMISSION).stream().map(DocumentType::name).toList())
                .build();

        setReferences(references);
        setPayload(payload);

        return super.build();
    }
}
