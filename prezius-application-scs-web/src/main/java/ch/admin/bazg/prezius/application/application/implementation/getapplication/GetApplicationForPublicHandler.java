package ch.admin.bazg.prezius.application.application.implementation.getapplication;

import ch.admin.bazg.prezius.application.application.ports.in.query.GetApplicationForPublicQuery;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetApplicationPort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetRegistrationReferencePort;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.UUID;

@Component
@RequiredArgsConstructor
class GetApplicationForPublicHandler implements GetApplicationForPublicQuery {

    private final GetApplicationPort getApplicationPort;
    private final GetRegistrationReferencePort getRegistrationReferencePort;

    @Override
    @TransactionalReadReplica
    public Output getApplication(@NotNull final UUID applicationId) {
        final Application application = getApplicationPort.getById(applicationId)
                                                           .orElseThrow(() -> new ApplicationNotFoundException(applicationId));
        final var subjectRegistrationExpiresOn = getSubjectRegistrationExpiresOn(application);
        return new Output(application, subjectRegistrationExpiresOn);
    }

    private LocalDate getSubjectRegistrationExpiresOn(final Application application) {
        if (application.getSubjectRegistrationId() == null) {
            return null;
        }
        return getRegistrationReferencePort.getById(application.getSubjectRegistrationId())
                                           .map(RegistrationReference::getExpiresOn)
                                           .orElse(null);
    }
}
