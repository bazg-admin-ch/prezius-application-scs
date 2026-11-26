package ch.admin.bazg.prezius.application.adapter.out.kafka;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bazg.prezius.event.application.accepted.v1.ApplicationAcceptedReference;
import ch.admin.bazg.prezius.event.application.accepted.v1.ApplicationType;
import ch.admin.bazg.prezius.event.application.accepted.v1.BusinessPartnerReference;
import ch.admin.bazg.prezius.event.application.accepted.v1.PreziusApplicationAcceptedEvent;
import ch.admin.bazg.prezius.event.application.accepted.v1.PreziusApplicationAcceptedEventReferences;
import ch.admin.bazg.prezius.event.application.accepted.v1.PreziusApplicationAcceptedPayload;
import ch.admin.bazg.prezius.event.application.accepted.v1.RegistrationDetailType;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventBuilder;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;

class PreziusApplicationAcceptedEventBuilder extends AvroDomainEventBuilder<PreziusApplicationAcceptedEventBuilder, PreziusApplicationAcceptedEvent> {

    private Application application;

    private PreziusApplicationAcceptedEventBuilder() {
        super(PreziusApplicationAcceptedEvent::new);
    }

    public static PreziusApplicationAcceptedEventBuilder create() {
        return new PreziusApplicationAcceptedEventBuilder();
    }

    public PreziusApplicationAcceptedEventBuilder application(final Application application) {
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
    protected PreziusApplicationAcceptedEventBuilder self() {
        return this;
    }

    @Override
    public PreziusApplicationAcceptedEvent build() {
        if (this.application == null) {
            throw AvroMessageBuilderException.propertyNull("PreziusApplicationAcceptedEvent.application");
        }

        final String type = application.getRegistrationDetailType().getType().name();

        final ApplicationAcceptedReference applicationReference = ApplicationAcceptedReference.newBuilder()
                .setType(type)
                .setApplicationId(application.getId().toString())
                .setApplicationBusinessId(application.getBusinessId())
                .setRegistrationDetailType(mapRegistrationDetailType(application.getRegistrationDetailType()))
                .setApplicationType(mapApplicationType(application.getApplicationType()))
                .build();

        final BusinessPartnerReference businessPartnerReference = BusinessPartnerReference.newBuilder()
                .setBusinessPartnerId(application.getBusinessPartner().getId())
                .build();

        final PreziusApplicationAcceptedEventReferences references = PreziusApplicationAcceptedEventReferences.newBuilder()
                .setApplicationReference(applicationReference)
                .setBusinessPartnerReference(businessPartnerReference)
                .build();

        final PreziusApplicationAcceptedPayload payload = PreziusApplicationAcceptedPayload.newBuilder()
                .setRequiredApprovalDocumentTypes(application.getRequiredDocumentTypes(DocumentGate.APPROVAL).stream().map(DocumentType::name).toList())
                .build();

        setReferences(references);
        setPayload(payload);

        return super.build();
    }

    private RegistrationDetailType mapRegistrationDetailType(final ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType detailType) {
        return RegistrationDetailType.valueOf(detailType.getName());
    }

    private ApplicationType mapApplicationType(final ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType applicationType) {
        return ApplicationType.valueOf(applicationType.name());
    }
}
