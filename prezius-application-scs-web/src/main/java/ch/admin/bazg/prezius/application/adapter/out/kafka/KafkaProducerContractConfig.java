package ch.admin.bazg.prezius.application.adapter.out.kafka;

import ch.admin.bazg.notification.infrastructure.kafka.event.NotificationCreateNotificationCommand;
import ch.admin.bazg.prezius.event.application.PreziusApplicationApprovedEvent;
import ch.admin.bazg.prezius.event.application.PreziusApplicationCreatedEvent;
import ch.admin.bazg.prezius.event.application.PreziusApplicationDeletedEvent;
import ch.admin.bazg.prezius.event.application.PreziusApplicationDocumentsRejectedEvent;
import ch.admin.bazg.prezius.event.application.PreziusApplicationReadyForApprovalEvent;
import ch.admin.bazg.prezius.event.application.PreziusApplicationSubmittedEvent;
import ch.admin.bazg.prezius.event.application.accepted.v1.PreziusApplicationAcceptedEvent;
import ch.admin.bazg.prezius.event.application.canceled.v1.PreziusApplicationCanceledEvent;
import ch.admin.bazg.prezius.event.application.draftrequireddocumentschanged.v1.PreziusDraftApplicationRequiredDocumentsChangedEvent;
import ch.admin.bit.jeap.messaging.annotations.JeapMessageProducerContracts;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.context.annotation.Configuration;

@JeapMessageProducerContracts({
        NotificationCreateNotificationCommand.TypeRef.class,
        PreziusApplicationApprovedEvent.TypeRef.class,
        PreziusApplicationAcceptedEvent.TypeRef.class,
        PreziusApplicationCanceledEvent.TypeRef.class,
        PreziusApplicationCreatedEvent.TypeRef.class,
        PreziusApplicationDeletedEvent.TypeRef.class,
        PreziusApplicationDocumentsRejectedEvent.TypeRef.class,
        PreziusApplicationReadyForApprovalEvent.TypeRef.class,
        PreziusDraftApplicationRequiredDocumentsChangedEvent.TypeRef.class,
        PreziusApplicationSubmittedEvent.TypeRef.class
})
@Configuration
@NoArgsConstructor(access = AccessLevel.PACKAGE)
class KafkaProducerContractConfig {

    static final String SYSTEM_NAME = "PREZIUS";
    static final String SERVICE_NAME = "prezius-application-scs";
}
