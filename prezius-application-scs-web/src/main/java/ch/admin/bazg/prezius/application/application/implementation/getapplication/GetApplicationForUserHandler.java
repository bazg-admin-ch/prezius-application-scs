package ch.admin.bazg.prezius.application.application.implementation.getapplication;

import ch.admin.bazg.prezius.application.application.ports.common.ApplicationAuthorizationServiceInput;
import ch.admin.bazg.prezius.application.application.ports.in.query.GetApplicationForUserQuery;
import ch.admin.bazg.prezius.application.application.services.ApplicationAuthorizationService;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class GetApplicationForUserHandler implements GetApplicationForUserQuery {

    private final ApplicationAuthorizationService applicationAuthorizationService;

    @Override
    @TransactionalReadReplica
    public Output get(@NotNull final ApplicationAuthorizationServiceInput input) {
        final var application = applicationAuthorizationService.getApplication(input);

        final var currentGate = application.getStatus().getDocumentGate();
        final var requiredDocuments = application.getDocumentStatusTrackers()
                                                 .stream()
                                                 .filter(tracker -> tracker.getDocumentGate() == currentGate)
                                                 .toList();

        return new Output(application, requiredDocuments);
    }
}
