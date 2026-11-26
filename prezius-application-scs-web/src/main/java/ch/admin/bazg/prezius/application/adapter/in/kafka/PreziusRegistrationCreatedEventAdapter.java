package ch.admin.bazg.prezius.application.adapter.in.kafka;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.SynchronizeRegistrationReferenceUseCase;
import ch.admin.bazg.prezius.event.registration.v1.PreziusRegistrationCreatedEvent;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class PreziusRegistrationCreatedEventAdapter {

    private final SynchronizeRegistrationReferenceUseCase synchronizeRegistrationReferenceUseCase;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PreziusRegistrationCreatedEvent event) {
        final var reference = event.getReferences().getRegistrationReference();
        final String createdByApplicationIdStr = reference.getCreatedByApplicationId();
        final UUID createdByApplicationId = createdByApplicationIdStr != null ? UUID.fromString(createdByApplicationIdStr) : null;
        final var input = new SynchronizeRegistrationReferenceUseCase.Input(
                UUID.fromString(reference.getRegistrationId()),
                createdByApplicationId,
                reference.getIsPrimaryRegistration()
        );
        synchronizeRegistrationReferenceUseCase.process(input);
    }
}
