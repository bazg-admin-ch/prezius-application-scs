package ch.admin.bazg.prezius.application.adapter.out.kafka;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.event.application.ApplicationDocumentsRejectedReference;
import ch.admin.bazg.prezius.event.application.BusinessPartnerReference;
import ch.admin.bazg.prezius.event.application.PreziusApplicationDocumentsRejectedEvent;
import ch.admin.bazg.prezius.event.application.PreziusApplicationDocumentsRejectedEventReferences;
import ch.admin.bazg.prezius.event.application.PreziusApplicationDocumentsRejectedPayload;
import ch.admin.bazg.prezius.event.application.RegistrationDetailType;
import ch.admin.bazg.prezius.event.application.RejectedDocument;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventBuilder;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;

import java.util.List;

class PreziusApplicationDocumentsRejectedEventBuilder extends AvroDomainEventBuilder<PreziusApplicationDocumentsRejectedEventBuilder, PreziusApplicationDocumentsRejectedEvent> {

    private Application application;
    private List<RejectedDocument> rejectedDocuments;

    private PreziusApplicationDocumentsRejectedEventBuilder() {
        super(PreziusApplicationDocumentsRejectedEvent::new);
    }

    public static PreziusApplicationDocumentsRejectedEventBuilder create() {
        return new PreziusApplicationDocumentsRejectedEventBuilder();
    }

    public PreziusApplicationDocumentsRejectedEventBuilder application(final Application application) {
        this.application = application;

        return this;
    }

    public PreziusApplicationDocumentsRejectedEventBuilder rejectedDocuments(final List<RejectedDocument> rejectedDocuments) {
        this.rejectedDocuments = rejectedDocuments;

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
    protected PreziusApplicationDocumentsRejectedEventBuilder self() {
        return this;
    }

    @Override
    public PreziusApplicationDocumentsRejectedEvent build() {
        if (this.application == null) {
            throw AvroMessageBuilderException.propertyNull("PreziusApplicationDocumentsRejectedEvent.application");
        }

        final ApplicationDocumentsRejectedReference applicationReference = ApplicationDocumentsRejectedReference.newBuilder()
                .setApplicationId(application.getId().toString())
                .setApplicationBusinessId(application.getBusinessId())
                .setRegistrationDetailType(RegistrationDetailType.valueOf(application.getRegistrationDetailType().getName()))
                .build();

        final BusinessPartnerReference businessPartnerReference = BusinessPartnerReference.newBuilder()
                .setBusinessPartnerId(application.getBusinessPartner().getId())
                .build();

        final PreziusApplicationDocumentsRejectedEventReferences references = PreziusApplicationDocumentsRejectedEventReferences.newBuilder()
                .setApplicationReference(applicationReference)
                .setBusinessPartnerReference(businessPartnerReference)
                .build();

        final PreziusApplicationDocumentsRejectedPayload payload = PreziusApplicationDocumentsRejectedPayload.newBuilder()
                .setRejectedDocuments(rejectedDocuments == null ? List.of() : rejectedDocuments)
                .build();

        setReferences(references);
        setPayload(payload);

        return super.build();
    }
}
