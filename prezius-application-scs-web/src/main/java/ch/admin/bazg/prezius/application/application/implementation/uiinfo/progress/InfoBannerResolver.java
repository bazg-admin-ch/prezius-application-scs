package ch.admin.bazg.prezius.application.application.implementation.uiinfo.progress;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineProgressUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetRegistrationReferencePort;
import ch.admin.bazg.prezius.application.application.services.ApplicationStatusTransitionService;
import ch.admin.bazg.prezius.application.domain.domainservice.transition.TransitionGuard;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationTypeNotSupportedException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationStatusHistory;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationFlowType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.domain.valueobject.AuditStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
@RequiredArgsConstructor
class InfoBannerResolver {

    private final ApplicationStatusTransitionService applicationStatusTransitionService;
    private final GetRegistrationReferencePort getRegistrationReferencePort;

    DetermineProgressUseCase.BannerOutput resolveBanner(final Application application, final ActorType actorType) {
        final ApplicationStatus applicationStatus = application.getStatus();
        final var bannerBuilder = DetermineProgressUseCase.BannerOutput.builder().applicationStatus(applicationStatus).missingDocuments(List.of());

        return switch (applicationStatus) {
            case APPROVED -> resolveApprovedBanner(bannerBuilder, application);
            case CANCELLED -> bannerBuilder.bannerState(DetermineProgressUseCase.BannerState.CANCELED).comment(resolveLastComment(application)).build();
            default -> resolveBannerForNonTerminatedStatus(bannerBuilder, application, actorType);
        };
    }

    private DetermineProgressUseCase.BannerOutput resolveApprovedBanner(
            final DetermineProgressUseCase.BannerOutput.BannerOutputBuilder bannerBuilder,
            final Application application) {
        bannerBuilder.bannerState(DetermineProgressUseCase.BannerState.SUCCESSFULLY_TERMINATED);

        if (application.getApplicationType() == ApplicationType.RENEWAL && application.getSubjectRegistrationId() != null) {
            final LocalDate expiresOn = getRegistrationReferencePort.getById(application.getSubjectRegistrationId())
                    .map(RegistrationReference::getExpiresOn)
                    .orElse(null);
            bannerBuilder.expiresOn(expiresOn);
        }

        return bannerBuilder.build();
    }

    private DetermineProgressUseCase.BannerOutput resolveBannerForNonTerminatedStatus(
            final DetermineProgressUseCase.BannerOutput.BannerOutputBuilder bannerBuilder,
            final Application application,
            final ActorType actorType) {
        if (isShortFlowAwaitingPaymentWithPendingAudit(application)) {
            return bannerBuilder.bannerState(DetermineProgressUseCase.BannerState.REQUIREMENTS_NOT_MET)
                               .requirementsNotMetReason(TransitionGuard.ViolatedReasonType.AUDIT_PENDING)
                               .build();
        }

        final ApplicationStatus mainTargetStatus = applicationStatusTransitionService.getMainTargetStatus(application.getApplicationFlowType(), application.getStatus())
                                                                                     .orElseThrow(() -> new ApplicationTypeNotSupportedException(
                                                                                             "InfoBanner does not exist for status %s and flow type %s".formatted(application.getStatus(), application.getApplicationFlowType())));
        final var mainTransitionDecision = applicationStatusTransitionService
                .evaluateGuards(application, mainTargetStatus, actorType);
        if (mainTransitionDecision.isAllowed()) {
            bannerBuilder.bannerState(DetermineProgressUseCase.BannerState.READY_FOR_USER_ACTION);
        } else if (mainTransitionDecision.violatedReasonType() == TransitionGuard.ViolatedReasonType.WRONG_ACTOR_TYPE) {
            if (isBusinessPartnerResponsibleForPayment(application, actorType)) {
                bannerBuilder.bannerState(DetermineProgressUseCase.BannerState.REQUIREMENTS_NOT_MET)
                             .requirementsNotMetReason(TransitionGuard.ViolatedReasonType.INVOICE_NOT_PAID);
            } else {
                bannerBuilder.bannerState(DetermineProgressUseCase.BannerState.AWAITING_COUNTERPART);
            }
        } else {
            bannerBuilder.bannerState(DetermineProgressUseCase.BannerState.REQUIREMENTS_NOT_MET)
                         .comment(resolveLastComment(application))
                         .requirementsNotMetReason(mainTransitionDecision.violatedReasonType())
                         .missingDocuments(mainTransitionDecision.missingDocuments());
        }

        return bannerBuilder.build();
    }

    private static boolean isShortFlowAwaitingPaymentWithPendingAudit(final Application application) {
        return application.getApplicationFlowType() == ApplicationFlowType.SHORT
                && application.getStatus() == ApplicationStatus.AWAITING_PAYMENT
                && application.isPaid()
                && application.getAuditStatus() == AuditStatus.PENDING;
    }

    private static String resolveLastComment(final Application application) {
        return application.getApplicationStatusHistory().reversed().stream().findFirst().map(ApplicationStatusHistory::getComment).orElse(null);
    }

    /**
     * For RENEWAL/NEW_REGISTRATION AWAITING_PAYMENT, the BP is responsible for paying the invoice but the approval is
     * handled by SYSTEM. The banner should show REQUIREMENTS_NOT_MET (invoice not paid) instead of
     * AWAITING_COUNTERPART, since the BP is the one who needs to act (pay).
     */
    private static boolean isBusinessPartnerResponsibleForPayment(final Application application, final ActorType actorType) {
        return actorType == ActorType.BUSINESS_PARTNER
                && application.getStatus() == ApplicationStatus.AWAITING_PAYMENT
                && !application.isPaid();
    }
}
