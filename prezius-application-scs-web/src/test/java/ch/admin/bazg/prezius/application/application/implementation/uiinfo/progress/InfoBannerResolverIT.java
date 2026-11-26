package ch.admin.bazg.prezius.application.application.implementation.uiinfo.progress;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineProgressUseCase;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.MarkAuditAsCompletedUseCase;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.domainservice.transition.TransitionGuard;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationTypeNotSupportedException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTracker;
import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTrackerGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class InfoBannerResolverIT extends ITBase {

    private final InfoBannerResolver infoBannerResolver;
    private final MarkAuditAsCompletedUseCase markAuditAsCompletedUseCase;

    @ParameterizedTest
    @CsvSource({
            "BUSINESS_PARTNER, true, READY_FOR_USER_ACTION,",
            "BUSINESS_PARTNER, false, REQUIREMENTS_NOT_MET,MISSING_DOCUMENTS",
            "EMPLOYEE_EMK, true, AWAITING_COUNTERPART,",
    })
    void whenDraft_thenReturnCorrectBannerDependingOnActorTypeAndIfDocumentsAreUploaded(final ActorType actorType, final boolean documentsUploaded,
                                                                                        final DetermineProgressUseCase.BannerState expectedBannerState,
                                                                                        final TransitionGuard.ViolatedReasonType expectedViolatedReasonType) {
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.DRAFT));
        final var documentStatusTracker = generateDocumentStatusTracker(application, documentsUploaded);
        application.getDocumentStatusTrackers().add(documentStatusTracker);
        final var expectedMissingDocumentTypes = !documentsUploaded ? List.of(DocumentType.MARK_IMAGE) : List.of();

        final var output = infoBannerResolver.resolveBanner(application, actorType);

        assertThat(output.bannerState()).isEqualTo(expectedBannerState);
        assertThat(output.applicationStatus()).isEqualTo(ApplicationStatus.DRAFT);
        assertThat(output.comment()).isNull();
        assertThat(output.requirementsNotMetReason()).isEqualTo(expectedViolatedReasonType);
        assertThat(output.missingDocuments()).isEqualTo(expectedMissingDocumentTypes);
    }

    @ParameterizedTest
    @CsvSource({
            "BUSINESS_PARTNER, AWAITING_COUNTERPART",
            "EMPLOYEE_EMK, READY_FOR_USER_ACTION",
    })
    void whenSubmitted_thenReturnCorrectBannerDependingOnActorType(final ActorType actorType,
                                                                   final DetermineProgressUseCase.BannerState expectedBannerState) {
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.SUBMITTED));

        final var output = infoBannerResolver.resolveBanner(application, actorType);

        assertThat(output.bannerState()).isEqualTo(expectedBannerState);
        assertThat(output.applicationStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
        assertThat(output.comment()).isNull();
        assertThat(output.requirementsNotMetReason()).isNull();
        assertThat(output.missingDocuments()).isEmpty();

    }

    @ParameterizedTest
    @CsvSource({
            "BUSINESS_PARTNER, true, READY_FOR_USER_ACTION,",
            "BUSINESS_PARTNER, false, REQUIREMENTS_NOT_MET,MISSING_DOCUMENTS",
            "EMPLOYEE_EMK, true, AWAITING_COUNTERPART,",
    })
    void whenCustomerReviewRequested_thenReturnCorrectBannerDependingOnActorTypeAndIfDocumentsAreUploaded(final ActorType actorType, final boolean documentsUploaded,
                                                                                        final DetermineProgressUseCase.BannerState expectedBannerState,
                                                                                        final TransitionGuard.ViolatedReasonType expectedViolatedReasonType) {
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED));
        final var documentStatusTracker = generateDocumentStatusTracker(application, documentsUploaded);
        application.getDocumentStatusTrackers().add(documentStatusTracker);
        final var expectedMissingDocumentTypes = !documentsUploaded ? List.of(DocumentType.MARK_IMAGE) : List.of();

        final var output = infoBannerResolver.resolveBanner(application, actorType);

        assertThat(output.bannerState()).isEqualTo(expectedBannerState);
        assertThat(output.applicationStatus()).isEqualTo(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED);
        assertThat(output.comment()).isNull();
        assertThat(output.requirementsNotMetReason()).isEqualTo(expectedViolatedReasonType);
        assertThat(output.missingDocuments()).isEqualTo(expectedMissingDocumentTypes);
    }

    @ParameterizedTest
    @CsvSource({
            "BUSINESS_PARTNER, true, READY_FOR_USER_ACTION,",
            "BUSINESS_PARTNER, false, REQUIREMENTS_NOT_MET,MISSING_DOCUMENTS",
            "EMPLOYEE_EMK, true, AWAITING_COUNTERPART,",
    })
    void whenAwaitingCustomerAction_thenReturnCorrectBannerDependingOnActorTypeAndIfDocumentsAreUploaded(final ActorType actorType, final boolean documentsUploaded,
                                                                                                          final DetermineProgressUseCase.BannerState expectedBannerState,
                                                                                                          final TransitionGuard.ViolatedReasonType expectedViolatedReasonType) {
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.AWAITING_CUSTOMER_ACTION));
        final var documentStatusTracker = generateDocumentStatusTracker(application, documentsUploaded);
        application.getDocumentStatusTrackers().add(documentStatusTracker);
        final var expectedMissingDocumentTypes = !documentsUploaded ? List.of(DocumentType.MARK_IMAGE) : List.of();

        final var output = infoBannerResolver.resolveBanner(application, actorType);

        assertThat(output.bannerState()).isEqualTo(expectedBannerState);
        assertThat(output.applicationStatus()).isEqualTo(ApplicationStatus.AWAITING_CUSTOMER_ACTION);
        assertThat(output.comment()).isNull();
        assertThat(output.requirementsNotMetReason()).isEqualTo(expectedViolatedReasonType);
        assertThat(output.missingDocuments()).isEqualTo(expectedMissingDocumentTypes);
    }

    @ParameterizedTest
    @CsvSource({
            "BUSINESS_PARTNER, NEW_REGISTRATION, false, NOT_NEEDED, REQUIREMENTS_NOT_MET,INVOICE_NOT_PAID",
            "EMPLOYEE_EMK, NEW_REGISTRATION, false, NOT_NEEDED, AWAITING_COUNTERPART,",
            "EMPLOYEE_EMK, RENEWAL, true, PENDING, REQUIREMENTS_NOT_MET,AUDIT_PENDING",
            "BUSINESS_PARTNER, RENEWAL, true, PENDING, REQUIREMENTS_NOT_MET,AUDIT_PENDING",
    })
    void whenAwaitingPayment_thenReturnCorrectBannerDependingOnActorType(final ActorType actorType,
                                                                         final ApplicationType applicationType,
                                                                         final boolean invoicePaid,
                                                                         final AuditStatus auditStatus,
                                                                         final DetermineProgressUseCase.BannerState expectedBannerState,
                                                                         final TransitionGuard.ViolatedReasonType expectedViolatedReasonType) {
        final var application = ApplicationGenerator.generate(a -> a
                .applicationType(applicationType)
                .status(ApplicationStatus.AWAITING_PAYMENT)
                .paidAt(invoicePaid ? Instant.now() : null)
                .auditStatus(auditStatus));

        final var output = infoBannerResolver.resolveBanner(application, actorType);

        assertThat(output.bannerState()).isEqualTo(expectedBannerState);
        assertThat(output.applicationStatus()).isEqualTo(ApplicationStatus.AWAITING_PAYMENT);
        assertThat(output.comment()).isNull();
        assertThat(output.requirementsNotMetReason()).isEqualTo(expectedViolatedReasonType);
        assertThat(output.missingDocuments()).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
            "BUSINESS_PARTNER, AWAITING_COUNTERPART",
            "EMPLOYEE_EMK, READY_FOR_USER_ACTION",
    })
    void whenReadyForApproval_thenReturnCorrectBannerDependingOnActorType(final ActorType actorType,
                                                                   final DetermineProgressUseCase.BannerState expectedBannerState) {
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.READY_FOR_APPROVAL));

        final var output = infoBannerResolver.resolveBanner(application, actorType);

        assertThat(output.bannerState()).isEqualTo(expectedBannerState);
        assertThat(output.applicationStatus()).isEqualTo(ApplicationStatus.READY_FOR_APPROVAL);
        assertThat(output.comment()).isNull();
        assertThat(output.requirementsNotMetReason()).isNull();
        assertThat(output.missingDocuments()).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
            "BUSINESS_PARTNER, true, READY_FOR_USER_ACTION,",
            "BUSINESS_PARTNER, false, REQUIREMENTS_NOT_MET,MISSING_DOCUMENTS",
            "EMPLOYEE_EMK, true, AWAITING_COUNTERPART,",
    })
    void whenFinalReworkRequested_thenReturnCorrectBannerDependingOnActorTypeAndIfDocumentsAreUploaded(final ActorType actorType, final boolean documentsUploaded,
                                                                                                          final DetermineProgressUseCase.BannerState expectedBannerState,
                                                                                                          final TransitionGuard.ViolatedReasonType expectedViolatedReasonType) {
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.FINAL_REWORK_REQUESTED));
        final var documentStatusTracker = generateDocumentStatusTracker(application, documentsUploaded);
        application.getDocumentStatusTrackers().add(documentStatusTracker);
        final var expectedMissingDocumentTypes = !documentsUploaded ? List.of(DocumentType.MARK_IMAGE) : List.of();

        final var output = infoBannerResolver.resolveBanner(application, actorType);

        assertThat(output.bannerState()).isEqualTo(expectedBannerState);
        assertThat(output.applicationStatus()).isEqualTo(ApplicationStatus.FINAL_REWORK_REQUESTED);
        assertThat(output.comment()).isNull();
        assertThat(output.requirementsNotMetReason()).isEqualTo(expectedViolatedReasonType);
        assertThat(output.missingDocuments()).isEqualTo(expectedMissingDocumentTypes);
    }

    @ParameterizedTest
    @CsvSource({
            "BUSINESS_PARTNER",
            "EMPLOYEE_EMK",
    })
    void givenPaidShortApplicationWithPendingAudit_whenAuditCompletes_thenBannerIndicatesSuccess(final ActorType actorType) {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.RENEWAL)
                .status(ApplicationStatus.AWAITING_PAYMENT)
                .paidAt(Instant.parse("2026-01-01T12:00:00Z"))
                .auditStatus(AuditStatus.PENDING)));
        final var before = infoBannerResolver.resolveBanner(application, actorType);
        assertThat(before.bannerState()).isEqualTo(DetermineProgressUseCase.BannerState.REQUIREMENTS_NOT_MET);
        assertThat(before.requirementsNotMetReason()).isEqualTo(TransitionGuard.ViolatedReasonType.AUDIT_PENDING);

        markAuditAsCompletedUseCase.process(new MarkAuditAsCompletedUseCase.Input(application.getId(), Instant.parse("2026-01-02T08:30:00Z")));

        final var updated = applicationRepository.findById(application.getId()).orElseThrow();
        final var after = infoBannerResolver.resolveBanner(updated, actorType);
        assertThat(after.applicationStatus()).isEqualTo(ApplicationStatus.APPROVED);
        assertThat(after.bannerState()).isEqualTo(DetermineProgressUseCase.BannerState.SUCCESSFULLY_TERMINATED);
        assertThat(after.requirementsNotMetReason()).isNull();
        assertThat(after.missingDocuments()).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
            "BUSINESS_PARTNER",
            "EMPLOYEE_EMK",
    })
    void whenApproved_thenReturnSuccessfullyTerminatedForAllActorTypes(final ActorType actorType) {
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.APPROVED));

        final var output = infoBannerResolver.resolveBanner(application, actorType);

        assertThat(output.bannerState()).isEqualTo(DetermineProgressUseCase.BannerState.SUCCESSFULLY_TERMINATED);
        assertThat(output.applicationStatus()).isEqualTo(ApplicationStatus.APPROVED);
        assertThat(output.comment()).isNull();
        assertThat(output.requirementsNotMetReason()).isNull();
        assertThat(output.missingDocuments()).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
            "BUSINESS_PARTNER",
            "EMPLOYEE_EMK",
    })
    void whenCanceled_thenReturnCanceledForAllActorTypes(final ActorType actorType) {
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.CANCELLED));

        final var output = infoBannerResolver.resolveBanner(application, actorType);

        assertThat(output.bannerState()).isEqualTo(DetermineProgressUseCase.BannerState.CANCELED);
        assertThat(output.applicationStatus()).isEqualTo(ApplicationStatus.CANCELLED);
        assertThat(output.comment()).isNull();
        assertThat(output.requirementsNotMetReason()).isNull();
        assertThat(output.missingDocuments()).isEmpty();
    }

    @Test
    void whenDeletionFlowSubmitted_thenThrowExceptionBecauseTypeIsNotSupported() {
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.SUBMITTED).applicationType(ApplicationType.DELETION));

        assertThrows(ApplicationTypeNotSupportedException.class, () -> infoBannerResolver.resolveBanner(application, ActorType.EMPLOYEE_EMK));
    }

    private DocumentStatusTracker generateDocumentStatusTracker(final Application application, final boolean documentsUploaded) {
        final var uploadedVersion = documentsUploaded ? 1 : 0;
        return DocumentStatusTrackerGenerator.generate(application, d -> d.requiredVersion(1).uploadedVersion(uploadedVersion));
    }

    @Test
    void whenRenewalApproved_thenReturnExpiresOnFromRegistrationReference() {
        final var businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        final var registrationReference = registrationReferenceRepository.save(
                RegistrationReferenceGenerator.generate(r -> r.businessPartner(businessPartner)));

        final var application = ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.RENEWAL)
                .status(ApplicationStatus.APPROVED)
                .subjectRegistrationId(registrationReference.getRegistrationId()));

        final var output = infoBannerResolver.resolveBanner(application, ActorType.BUSINESS_PARTNER);

        assertThat(output.bannerState()).isEqualTo(DetermineProgressUseCase.BannerState.SUCCESSFULLY_TERMINATED);
        assertThat(output.expiresOn()).isEqualTo(registrationReference.getExpiresOn());
    }

    @Test
    void whenNewRegistrationApproved_thenExpiresOnIsNull() {
        final var application = ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.NEW_REGISTRATION)
                .status(ApplicationStatus.APPROVED));

        final var output = infoBannerResolver.resolveBanner(application, ActorType.BUSINESS_PARTNER);

        assertThat(output.bannerState()).isEqualTo(DetermineProgressUseCase.BannerState.SUCCESSFULLY_TERMINATED);
        assertThat(output.expiresOn()).isNull();
    }

    @ParameterizedTest
    @CsvSource({
            "BUSINESS_PARTNER, AWAITING_COUNTERPART",
            "EMPLOYEE_EMK, READY_FOR_USER_ACTION",
    })
    void whenDeletionFlowReadyForApproval_thenReturnCorrectBannerDependingOnActorType(final ActorType actorType,
                                                                                   final DetermineProgressUseCase.BannerState expectedBannerState) {
        final var application = ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.DELETION)
                .status(ApplicationStatus.READY_FOR_APPROVAL));

        final var output = infoBannerResolver.resolveBanner(application, actorType);

        assertThat(output.bannerState()).isEqualTo(expectedBannerState);
        assertThat(output.applicationStatus()).isEqualTo(ApplicationStatus.READY_FOR_APPROVAL);
        assertThat(output.expiresOn()).isNull();
    }

    @ParameterizedTest
    @CsvSource({
            "BUSINESS_PARTNER, REQUIREMENTS_NOT_MET,INVOICE_NOT_PAID",
            "EMPLOYEE_EMK, AWAITING_COUNTERPART,",
    })
    void whenShortFlowAwaitingPayment_thenReturnCorrectBannerDependingOnActorType(final ActorType actorType,
                                                                                 final DetermineProgressUseCase.BannerState expectedBannerState,
                                                                                 final TransitionGuard.ViolatedReasonType expectedViolatedReasonType) {
        final var application = ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.RENEWAL)
                .status(ApplicationStatus.AWAITING_PAYMENT));

        final var output = infoBannerResolver.resolveBanner(application, actorType);

        assertThat(output.bannerState()).isEqualTo(expectedBannerState);
        assertThat(output.applicationStatus()).isEqualTo(ApplicationStatus.AWAITING_PAYMENT);
        assertThat(output.requirementsNotMetReason()).isEqualTo(expectedViolatedReasonType);
        assertThat(output.expiresOn()).isNull();
    }

}