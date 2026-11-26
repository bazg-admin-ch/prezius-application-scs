package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.DeleteDraftApplicationUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.DeleteApplicationPort;
import ch.admin.bazg.prezius.application.application.services.ApplicationAuthorizationService;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationCannotBeDeletedException;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional
@RequiredArgsConstructor
@Slf4j
class DeleteApplicationHandler implements DeleteDraftApplicationUseCase {

    private final ApplicationAuthorizationService applicationAuthorizationService;
    private final DeleteApplicationPort deleteApplicationPort;
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Override
    public void process(final Input input) {
        final var application = applicationAuthorizationService.getApplicationAsBusinessPartner(input.applicationId(), input.allowedBusinessPartnerId());

        if (application.getStatus() != ApplicationStatus.DRAFT) {
            throw new ApplicationCannotBeDeletedException(application.getId());
        }

        deleteApplicationPort.deleteById(application.getId());
        log.info("Deleted draft application {}", application.getId());
        publishTransactionalEventsPort.publishApplicationDeletedEvent(application);
    }
}
