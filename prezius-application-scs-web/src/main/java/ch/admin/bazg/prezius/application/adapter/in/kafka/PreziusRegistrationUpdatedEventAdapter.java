package ch.admin.bazg.prezius.application.adapter.in.kafka;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.SynchronizeRegistrationReferenceUseCase;
import ch.admin.bazg.prezius.event.registration.v1.PreziusRegistrationUpdatedEvent;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class PreziusRegistrationUpdatedEventAdapter {

    private final SynchronizeRegistrationReferenceUseCase synchronizeRegistrationReferenceUseCase;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PreziusRegistrationUpdatedEvent event) {
        final var input = new SynchronizeRegistrationReferenceUseCase.Input(
                UUID.fromString(event.getReferences().getRegistrationReference().getRegistrationId()),
                null,
                false
        );
        synchronizeRegistrationReferenceUseCase.process(input);
    }
}
