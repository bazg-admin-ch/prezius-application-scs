package ch.admin.bazg.prezius.application.application.ports.in.query;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDate;
import java.util.UUID;

@Validated
public interface GetApplicationForPublicQuery {

    Output getApplication(@NotNull UUID applicationId);

    record Output(Application application, LocalDate subjectRegistrationExpiresOn) {
    }
}
