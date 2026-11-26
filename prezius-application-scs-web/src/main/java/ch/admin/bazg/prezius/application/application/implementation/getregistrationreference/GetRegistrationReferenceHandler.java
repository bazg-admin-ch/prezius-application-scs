package ch.admin.bazg.prezius.application.application.implementation.getregistrationreference;

import ch.admin.bazg.prezius.application.application.ports.in.query.GetRegistrationReferenceQuery;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetRegistrationReferencePort;
import ch.admin.bazg.prezius.application.domain.exception.RegistrationReferenceNotFoundException;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class GetRegistrationReferenceHandler implements GetRegistrationReferenceQuery {

    private final GetRegistrationReferencePort getRegistrationReferencePort;

    @Override
    @TransactionalReadReplica
    public RegistrationReference getById(final UUID registrationId) {
        return getRegistrationReferencePort.getById(registrationId)
                .orElseThrow(() -> new RegistrationReferenceNotFoundException(registrationId));
    }
}
