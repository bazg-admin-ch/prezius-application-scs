package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.SetInvoiceDocumentLinkUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetApplicationPort;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
@Slf4j
class SetInvoiceDocumentLinkHandler implements SetInvoiceDocumentLinkUseCase {

    private final GetApplicationPort getApplicationPort;

    @Override
    public void process(final Input input) {
        input.applicationIds().forEach(applicationId -> {
            final Application application = getApplicationPort.getById(applicationId)
                    .orElseThrow(() -> new ApplicationNotFoundException(applicationId));

            application.updateInvoiceDocumentLink(input.invoiceDocumentLink());

            log.info("Set invoice document link for application {}", application.getId());
        });
    }
}
