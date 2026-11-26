package ch.admin.bazg.prezius.application.adapter.in.startup;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.SynchronizeBusinessPartnersUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Profile({"local", "dev"})
@Slf4j
@RequiredArgsConstructor
@Component
class ApplicationStartupEventAdapter {

    private final SynchronizeBusinessPartnersUseCase synchronizeBusinessPartnersUseCase;
    private final ConfigurableApplicationContext ctx;
    private final ExitHandler exitHandler;

    @Transactional
    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        log.info("ApplicationContext initialized. Starting synchronization of core data for system consistency.");
        try {
            this.synchronizeBusinessPartnersUseCase.synchronizeAll();
        } catch (final Exception e) {
            log.error("Data synchronization failed: Unable to import business partners. Application cannot proceed.", e);
            log.info("Application will be shut down to prevent data inconsistencies.");

            exitHandler.exit(SpringApplication.exit(ctx, () -> 0));
        }
    }
}

@Profile({"local", "dev"})
@Component
class ExitHandler {
    public void exit(final int status) {
        // NOSONAR
        System.exit(status);
    }
}
