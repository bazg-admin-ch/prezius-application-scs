package ch.admin.bazg.prezius.application.application.implementation.uiinfo.progress;

import ch.admin.bazg.prezius.application.application.ports.common.ApplicationAuthorizationServiceInput;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineProgressUseCase;
import ch.admin.bazg.prezius.application.application.services.ApplicationAuthorizationService;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class DetermineProgressHandler implements DetermineProgressUseCase {

    private final ApplicationAuthorizationService applicationAuthorizationService;
    private final InfoBannerResolver infoBannerResolver;
    private final ProgressStepsResolver progressStepsResolver;


    @Override
    @TransactionalReadReplica
    public Output determineProgress(final ApplicationAuthorizationServiceInput input) {
        final var application = applicationAuthorizationService.getApplication(input);

        return Output.builder()
                     .banner(infoBannerResolver.resolveBanner(application, input.authenticatedActorType()))
                     .steps(progressStepsResolver.resolveProgressSteps(application))
                     .applicationType(application.getApplicationType())
                     .build();
    }

}
