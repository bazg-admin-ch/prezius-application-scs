package ch.admin.bazg.prezius.application.adapter.out.kafka;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bazg.prezius.event.application.draftrequireddocumentschanged.v1.ApplicationRequiredDocumentsChangedReference;
import ch.admin.bazg.prezius.event.application.draftrequireddocumentschanged.v1.BusinessPartnerReference;
import ch.admin.bazg.prezius.event.application.draftrequireddocumentschanged.v1.PreziusDraftApplicationRequiredDocumentsChangedEvent;
import ch.admin.bazg.prezius.event.application.draftrequireddocumentschanged.v1.PreziusDraftApplicationRequiredDocumentsChangedEventReferences;
import ch.admin.bazg.prezius.event.application.draftrequireddocumentschanged.v1.PreziusDraftApplicationRequiredDocumentsChangedPayload;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventBuilder;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;

class PreziusDraftApplicationRequiredDocumentsChangedEventBuilder
        extends AvroDomainEventBuilder<PreziusDraftApplicationRequiredDocumentsChangedEventBuilder, PreziusDraftApplicationRequiredDocumentsChangedEvent> {

    private Application application;

    private PreziusDraftApplicationRequiredDocumentsChangedEventBuilder() {
        super(PreziusDraftApplicationRequiredDocumentsChangedEvent::new);
    }

    public static PreziusDraftApplicationRequiredDocumentsChangedEventBuilder create() {
        return new PreziusDraftApplicationRequiredDocumentsChangedEventBuilder();
    }

    public PreziusDraftApplicationRequiredDocumentsChangedEventBuilder application(final Application application) {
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
    protected PreziusDraftApplicationRequiredDocumentsChangedEventBuilder self() {
        return this;
    }

    @Override
    public PreziusDraftApplicationRequiredDocumentsChangedEvent build() {
        if (this.application == null) {
            throw AvroMessageBuilderException.propertyNull("PreziusDraftApplicationRequiredDocumentsChangedEvent.application");
        }

        final ApplicationRequiredDocumentsChangedReference applicationReference = ApplicationRequiredDocumentsChangedReference.newBuilder()
                .setType(application.getRegistrationDetailType().getType().name())
                .setApplicationId(application.getId().toString())
                .setApplicationBusinessId(application.getBusinessId())
                .build();

        final BusinessPartnerReference businessPartnerReference = BusinessPartnerReference.newBuilder()
                .setBusinessPartnerId(application.getBusinessPartner().getId())
                .build();

        final PreziusDraftApplicationRequiredDocumentsChangedEventReferences references = PreziusDraftApplicationRequiredDocumentsChangedEventReferences.newBuilder()
                .setApplicationReference(applicationReference)
                .setBusinessPartnerReference(businessPartnerReference)
                .build();

        final PreziusDraftApplicationRequiredDocumentsChangedPayload payload = PreziusDraftApplicationRequiredDocumentsChangedPayload.newBuilder()
                .setRequiredSubmissionDocumentTypes(application.getRequiredDocumentTypes(DocumentGate.SUBMISSION).stream().map(DocumentType::name).toList())
                .build();

        setReferences(references);
        setPayload(payload);

        return super.build();
    }
}
