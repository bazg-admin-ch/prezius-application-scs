package ch.admin.bazg.prezius.application.application.ports.in.query;

import ch.admin.bazg.prezius.application.application.ports.common.ApplicationAuthorizationServiceInput;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTracker;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Validated
public interface GetApplicationForUserQuery {

    Output get(@NotNull @Valid ApplicationAuthorizationServiceInput input);

    record Output(
            Application application,
            List<DocumentStatusTracker> requiredDocuments
    ) {
    }
}
