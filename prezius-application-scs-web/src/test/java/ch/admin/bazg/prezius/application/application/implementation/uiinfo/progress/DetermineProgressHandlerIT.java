package ch.admin.bazg.prezius.application.application.implementation.uiinfo.progress;

import ch.admin.bazg.prezius.application.application.ports.common.ApplicationAuthorizationServiceInput;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineProgressUseCase;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.domainservice.transition.TransitionGuard;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.application.domain.exception.EmployeeNotAuthorizedForApplicationCategoryException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationStatusHistory;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationStatusHistoryGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTracker;
import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTrackerGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate;
import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DetermineProgressHandlerIT extends ITBase {

    @Autowired
    private DetermineProgressHandler determineProgressHandler;

    @Test
    void shouldThrowConstraintViolationExceptionForInvalidInput() {
        // null applicationId
        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                                                                                               .applicationId(null)
                                                                                               .authenticatedActorType(ActorType.EMPLOYEE_EMK)
                                                                                               .build();
        assertThatThrownBy(() -> determineProgressHandler.determineProgress(input))
                .isInstanceOf(ConstraintViolationException.class);

        // null authenticatedActorType
        final ApplicationAuthorizationServiceInput input2 = ApplicationAuthorizationServiceInput.builder()
                                                                                                .applicationId(UUID.randomUUID())
                                                                                                .authenticatedActorType(null)
                                                                                                .build();
        assertThatThrownBy(() -> determineProgressHandler.determineProgress(input2))
                .isInstanceOf(ConstraintViolationException.class);
        // null input
        assertThatThrownBy(() -> determineProgressHandler.determineProgress(null))
                .isInstanceOf(ConstraintViolationException.class);
    }

    // Authorization tests

    @Test
    void whenActorTypeIsSystem_thenAccessDenied() {
        final var businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                businessPartner,
                appBuilder -> appBuilder.status(ApplicationStatus.SUBMITTED)
                                                                                );
        applicationRepository.save(application);

        final var input = ApplicationAuthorizationServiceInput.builder()
                                                              .applicationId(application.getId())
                                                              .authenticatedActorType(ActorType.SYSTEM)
                                                              .build();

        assertThatThrownBy(() -> determineProgressHandler.determineProgress(input))
                .isInstanceOf(ApplicationNotFoundException.class);
    }

    @Test
    void whenEmployeeAllowedTypesContainsTypeAndStatusNotDraft_thenAccessGranted() {
        final var businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                businessPartner,
                appBuilder -> appBuilder.status(ApplicationStatus.SUBMITTED)
                                        .registrationDetailType(LicenceType.ASSAYER_LICENCE)
                                                                                );
        applicationRepository.save(application);

        final var input = ApplicationAuthorizationServiceInput.builder()
                                                              .applicationId(application.getId())
                                                              .authenticatedActorType(ActorType.EMPLOYEE_EMK)
                                                              .allowedTypes(List.of(RegistrationType.LICENCE))
                                                              .build();

        final var output = determineProgressHandler.determineProgress(input);
        assertThat(output).isNotNull();
        assertThat(output.banner()).isNotNull();
    }

    @Test
    void whenEmployeeAllowedTypesContainsLicenceType_thenAccessGrantedToLicenceApplications() {
        final var businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                businessPartner,
                appBuilder -> appBuilder.status(ApplicationStatus.SUBMITTED)
                                        .registrationDetailType(LicenceType.ASSAYER_LICENCE)
                                                                                );
        applicationRepository.save(application);

        final var input = ApplicationAuthorizationServiceInput.builder()
                                                              .applicationId(application.getId())
                                                              .authenticatedActorType(ActorType.EMPLOYEE_EMK)
                                                              .allowedTypes(List.of(RegistrationType.LICENCE))
                                                              .build();

        final var output = determineProgressHandler.determineProgress(input);
        assertThat(output).isNotNull();
    }

    @Test
    void whenEmployeeAllowedTypesContainsMarkType_thenAccessGrantedToMarkApplications() {
        final var businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                businessPartner,
                appBuilder -> appBuilder.status(ApplicationStatus.SUBMITTED)
                                        .registrationDetailType(MarkType.RESPONSIBILITY_MARK)
                                                                                );
        applicationRepository.save(application);

        final var input = ApplicationAuthorizationServiceInput.builder()
                                                              .applicationId(application.getId())
                                                              .authenticatedActorType(ActorType.EMPLOYEE_EMK)
                                                              .allowedTypes(List.of(RegistrationType.MARK))
                                                              .build();

        final var output = determineProgressHandler.determineProgress(input);
        assertThat(output).isNotNull();
    }

    @Test
    void whenEmployeeAllowedTypesContainsAgreementType_thenAccessGrantedToAgreementApplications() {
        final var businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                businessPartner,
                appBuilder -> appBuilder.status(ApplicationStatus.SUBMITTED)
                                        .registrationDetailType(AgreementType.AGREEMENT_TYPE_ONE)
                                                                                );
        applicationRepository.save(application);

        final var input = ApplicationAuthorizationServiceInput.builder()
                                                              .applicationId(application.getId())
                                                              .authenticatedActorType(ActorType.EMPLOYEE_EMK)
                                                              .allowedTypes(List.of(RegistrationType.AGREEMENT))
                                                              .build();

        final var output = determineProgressHandler.determineProgress(input);
        assertThat(output).isNotNull();
    }

    @Test
    void whenEmployeeAllowedTypesDoesNotContainType_thenAccessDenied() {
        final var businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                businessPartner,
                appBuilder -> appBuilder.status(ApplicationStatus.SUBMITTED)
                                        .registrationDetailType(LicenceType.ASSAYER_LICENCE)
                                                                                );
        applicationRepository.save(application);

        final var input = ApplicationAuthorizationServiceInput.builder()
                                                              .applicationId(application.getId())
                                                              .authenticatedActorType(ActorType.EMPLOYEE_EMK)
                                                              .allowedTypes(List.of(RegistrationType.MARK))
                                                              .build();

        assertThatThrownBy(() -> determineProgressHandler.determineProgress(input))
                .isInstanceOf(EmployeeNotAuthorizedForApplicationCategoryException.class);
    }

    @Test
    void whenEmployeeAllowedTypesContainsMultipleTypes_thenAccessGrantedToAnyMatchingApplication() {
        final var businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        final var licenceApp = ApplicationGenerator.generateWithBusinessPartner(
                businessPartner,
                appBuilder -> appBuilder.status(ApplicationStatus.SUBMITTED)
                                        .registrationDetailType(LicenceType.ASSAYER_LICENCE)
                                                                               );
        applicationRepository.save(licenceApp);

        final var markApp = ApplicationGenerator.generateWithBusinessPartner(
                businessPartner,
                appBuilder -> appBuilder.status(ApplicationStatus.SUBMITTED)
                                        .registrationDetailType(MarkType.RESPONSIBILITY_MARK)
                                                                            );
        applicationRepository.save(markApp);

        final var allowedTypes = List.of(RegistrationType.LICENCE, RegistrationType.MARK);

        final var inputLicence = ApplicationAuthorizationServiceInput.builder()
                                                                     .applicationId(licenceApp.getId())
                                                                     .authenticatedActorType(ActorType.EMPLOYEE_EMK)
                                                                     .allowedTypes(allowedTypes)
                                                                     .build();

        final var inputMark = ApplicationAuthorizationServiceInput.builder()
                                                                  .applicationId(markApp.getId())
                                                                  .authenticatedActorType(ActorType.EMPLOYEE_EMK)
                                                                  .allowedTypes(allowedTypes)
                                                                  .build();

        assertThat(determineProgressHandler.determineProgress(inputLicence)).isNotNull();
        assertThat(determineProgressHandler.determineProgress(inputMark)).isNotNull();
    }

    @Test
    void whenBusinessPartnerAllowedBusinessPartnerIdMatches_thenAccessGranted() {
        final var businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate(bp -> bp.id("test-bp-id")));
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                businessPartner,
                appBuilder -> appBuilder.status(ApplicationStatus.SUBMITTED)
                                                                                );
        applicationRepository.save(application);

        final var input = ApplicationAuthorizationServiceInput.builder()
                                                              .applicationId(application.getId())
                                                              .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                                                              .allowedBusinessPartnerId("test-bp-id")
                                                              .build();

        final var output = determineProgressHandler.determineProgress(input);
        assertThat(output).isNotNull();
    }

    @Test
    void whenBusinessPartnerAllowedBusinessPartnerIdMatchesAndStatusIsDraft_thenAccessGranted() {
        final var businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate(bp -> bp.id("test-bp-id")));
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                businessPartner,
                appBuilder -> appBuilder.status(ApplicationStatus.DRAFT)
                                                                                );
        applicationRepository.save(application);

        final var input = ApplicationAuthorizationServiceInput.builder()
                                                              .applicationId(application.getId())
                                                              .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                                                              .allowedBusinessPartnerId("test-bp-id")
                                                              .build();

        final var output = determineProgressHandler.determineProgress(input);
        assertThat(output).isNotNull();
    }

    @Test
    void whenBusinessPartnerAllowedBusinessPartnerIdDoesNotMatch_thenAccessDenied() {
        final var businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate(bp -> bp.id("test-bp-id")));
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                businessPartner,
                appBuilder -> appBuilder.status(ApplicationStatus.SUBMITTED)
                                                                                );
        applicationRepository.save(application);

        final var input = ApplicationAuthorizationServiceInput.builder()
                                                              .applicationId(application.getId())
                                                              .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                                                              .allowedBusinessPartnerId("other-bp-id")
                                                              .build();

        assertThatThrownBy(() -> determineProgressHandler.determineProgress(input))
                .isInstanceOf(ApplicationNotOwnedByBusinessPartnerException.class);
    }

    @Test
    void whenBusinessPartnerAllowedBusinessPartnerIdIsNull_thenAccessDenied() {
        final var businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                businessPartner,
                appBuilder -> appBuilder.status(ApplicationStatus.SUBMITTED)
                                                                                );
        applicationRepository.save(application);

        final var input = ApplicationAuthorizationServiceInput.builder()
                                                              .applicationId(application.getId())
                                                              .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                                                              .allowedBusinessPartnerId(null)
                                                              .build();

        assertThatThrownBy(() -> determineProgressHandler.determineProgress(input))
                .isInstanceOf(ApplicationNotOwnedByBusinessPartnerException.class);
    }

    @Test
    void shouldReturnSuccessfullyTerminatedBannerForApprovedApplication() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder.status(ApplicationStatus.APPROVED)
                                                                                );
        applicationRepository.save(application);

        // Mark all required documents as uploaded
        final var documentTracker = DocumentStatusTracker.createNew(application, DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION);
        documentTracker.trackNewUpload(UUID.randomUUID());
        documentStatusTrackerJpaRepository.save(documentTracker);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                                                                                               .applicationId(application.getId())
                                                                                               .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                                                                                               .allowedBusinessPartnerId(application.getBusinessPartner().getId())
                                                                                               .build();

        final var output = determineProgressHandler.determineProgress(input);

        assertThat(output.banner().bannerState()).isEqualTo(DetermineProgressUseCase.BannerState.SUCCESSFULLY_TERMINATED);
        assertThat(output.banner().applicationStatus()).isEqualTo(ApplicationStatus.APPROVED);
        assertThat(output.banner().comment()).isNull();
        assertThat(output.banner().requirementsNotMetReason()).isNull();
        assertThat(output.banner().missingDocuments()).isNullOrEmpty();
    }

    @Test
    void shouldReturnCanceledBannerForCanceledApplication() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder.status(ApplicationStatus.CANCELLED)
                                                                                );
        applicationRepository.save(application);
        applicationStatusHistoryJpaRepository.save(ApplicationStatusHistoryGenerator.generate(h -> h
                .application(application)
                .comment("extra 1"),ApplicationStatus.DRAFT));
        applicationStatusHistoryJpaRepository.save(ApplicationStatusHistoryGenerator.generate(h -> h
                .application(application)
                .comment("extra 2"), ApplicationStatus.SUBMITTED));
        applicationStatusHistoryJpaRepository.save(ApplicationStatusHistory.createNew(application, "Canceled because of reasons"));

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                                                                                               .applicationId(application.getId())
                                                                                               .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                                                                                               .allowedBusinessPartnerId(application.getBusinessPartner().getId())
                                                                                               .build();
        final var output = determineProgressHandler.determineProgress(input);

        assertThat(output.banner().bannerState()).isEqualTo(DetermineProgressUseCase.BannerState.CANCELED);
        assertThat(output.banner().applicationStatus()).isEqualTo(ApplicationStatus.CANCELLED);
        assertThat(output.banner().comment()).isEqualTo("Canceled because of reasons");
        assertThat(output.banner().requirementsNotMetReason()).isNull();
        assertThat(output.banner().missingDocuments()).isNullOrEmpty();
    }

    @Test
    void shouldReturnReadyForUserActionBannerWhenTransitionIsAllowedAndStatusSubmitted() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder.status(ApplicationStatus.SUBMITTED)
                                        .registrationDetailType(MarkType.RESPONSIBILITY_MARK)
                                                                                );
        applicationRepository.save(application);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                                                                                               .applicationId(application.getId())
                                                                                               .authenticatedActorType(ActorType.EMPLOYEE_EMK)
                                                                                               .allowedTypes(List.of(RegistrationType.LICENCE, RegistrationType.MARK))
                                                                                               .build();
        final var output = determineProgressHandler.determineProgress(input);

        assertThat(output.banner().bannerState()).isEqualTo(DetermineProgressUseCase.BannerState.READY_FOR_USER_ACTION);
        assertThat(output.banner().applicationStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
        assertThat(output.banner().comment()).isNull();
        assertThat(output.banner().requirementsNotMetReason()).isNull();
        assertThat(output.banner().missingDocuments()).isNullOrEmpty();
    }

    @Test
    void shouldReturnAwaitingCounterpartBannerWhenStatusSubmittedAndWrongActorType() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder.status(ApplicationStatus.SUBMITTED)
                                                                                );
        applicationRepository.save(application);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                                                                                               .applicationId(application.getId())
                                                                                               .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                                                                                               .allowedBusinessPartnerId(application.getBusinessPartner().getId())
                                                                                               .build();

        final var output = determineProgressHandler.determineProgress(input);
        assertThat(output.banner().bannerState()).isEqualTo(DetermineProgressUseCase.BannerState.AWAITING_COUNTERPART);
        assertThat(output.banner().applicationStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
        assertThat(output.banner().comment()).isNull();
        assertThat(output.banner().requirementsNotMetReason()).isNull();
        assertThat(output.banner().missingDocuments()).isNullOrEmpty();
    }

    @Test
    void shouldReturnRequirementsNotMetBannerWhenDocumentsAreMissingForCurrentGate() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder.status(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED)
                                                                                );
        applicationRepository.save(application);

        // Create required documents for SUBMISSION gate but don't upload them (simulating missing documents)
        final var missingDocumentTracker1 = DocumentStatusTracker.createNew(
                application,
                DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER,
                DocumentGate.SUBMISSION
                                                                           );
        documentStatusTrackerJpaRepository.save(missingDocumentTracker1);

        final var missingDocumentTracker2 = DocumentStatusTracker.createNew(
                application,
                DocumentType.MARK_IMAGE,
                DocumentGate.SUBMISSION
                                                                           );
        documentStatusTrackerJpaRepository.save(missingDocumentTracker2);

        // Add a comment in status history for the CUSTOMER_REVIEW_REQUESTED status
        final var statusHistory = ApplicationStatusHistory.builder()
                                                          .id(UUID.randomUUID())
                                                          .application(application)
                                                          .status(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED)
                                                          .changedAt(Instant.now().truncatedTo(ChronoUnit.SECONDS))
                                                          .comment("Documents need to be reuploaded")
                                                          .build();
        applicationStatusHistoryJpaRepository.save(statusHistory);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                                                                                               .applicationId(application.getId())
                                                                                               .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                                                                                               .allowedBusinessPartnerId(application.getBusinessPartner().getId())
                                                                                               .build();

        final var output = determineProgressHandler.determineProgress(input);

        assertThat(output.banner().bannerState()).isEqualTo(DetermineProgressUseCase.BannerState.REQUIREMENTS_NOT_MET);
        assertThat(output.banner().applicationStatus()).isEqualTo(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED);
        assertThat(output.banner().comment()).isEqualTo("Documents need to be reuploaded");
        assertThat(output.banner().requirementsNotMetReason()).isEqualTo(TransitionGuard.ViolatedReasonType.MISSING_DOCUMENTS);
        assertThat(output.banner().missingDocuments()).containsExactlyInAnyOrder(
                DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER,
                DocumentType.MARK_IMAGE
                                                                                );
    }


    @Test
    void shouldResolveStepsCorrectlyForCancelledStatus() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder.status(ApplicationStatus.CANCELLED)
                                                                                );
        applicationRepository.save(application);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                                                                                               .applicationId(application.getId())
                                                                                               .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                                                                                               .allowedBusinessPartnerId(application.getBusinessPartner().getId())
                                                                                               .build();
        final var output = determineProgressHandler.determineProgress(input);

        assertThat(output.steps()).isEmpty();
    }

    @Test
    void shouldResolveStepsCorrectlyForDraftStatus() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var createdAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder
                        .status(ApplicationStatus.DRAFT)
                        .createdAt(createdAt)
                                                                                );
        applicationRepository.save(application);

        // required document not uploaded
        final var documentTracker = DocumentStatusTracker.createNew(application, DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION);
        documentStatusTrackerJpaRepository.save(documentTracker);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                                                                                               .applicationId(application.getId())
                                                                                               .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                                                                                               .allowedBusinessPartnerId(application.getBusinessPartner().getId())
                                                                                               .build();

        final var output = determineProgressHandler.determineProgress(input);

        assertThat(output.steps()).hasSize(6);

        // Step 1: createApplication - COMPLETED (directly to state COMPLETED)
        assertThat(output.steps().getFirst().labelKey()).isEqualTo("createApplication");
        assertThat(output.steps().getFirst().stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().getFirst().changedAt()).isEqualTo(createdAt.atZone(ZoneId.systemDefault()).toLocalDateTime());

        // Step 2: uploadDocuments - ACTIVE (no documents uploaded)
        assertThat(output.steps().get(1).labelKey()).isEqualTo("uploadDocuments");
        assertThat(output.steps().get(1).stepState()).isEqualTo(DetermineProgressUseCase.StepState.ACTIVE);
        assertThat(output.steps().get(1).changedAt()).isNull();

        // Step 3: firstReview - UPCOMING (status != SUBMITTED and phase not > SUBMITTED)
        assertThat(output.steps().get(2).labelKey()).isEqualTo("firstReview");
        assertThat(output.steps().get(2).stepState()).isEqualTo(DetermineProgressUseCase.StepState.UPCOMING);
        assertThat(output.steps().get(2).changedAt()).isNull();

        // Step 4: physicalMarkImage - UPCOMING
        assertThat(output.steps().get(3).labelKey()).isEqualTo("physicalMarkImage");
        assertThat(output.steps().get(3).stepState()).isEqualTo(DetermineProgressUseCase.StepState.UPCOMING);
        assertThat(output.steps().get(3).changedAt()).isNull();

        // Step 5: payment - UPCOMING (phase < AWAITING_CUSTOMER_ACTION)
        assertThat(output.steps().get(4).labelKey()).isEqualTo("payment");
        assertThat(output.steps().get(4).stepState()).isEqualTo(DetermineProgressUseCase.StepState.UPCOMING);
        assertThat(output.steps().get(4).changedAt()).isNull();

        // Step 6: secondReview - UPCOMING (status != APPROVED and phase != READY_FOR_APPROVAL)
        assertThat(output.steps().get(5).labelKey()).isEqualTo("secondReview");
        assertThat(output.steps().get(5).stepState()).isEqualTo(DetermineProgressUseCase.StepState.UPCOMING);
        assertThat(output.steps().get(5).changedAt()).isNull();
    }

    @Test
    void shouldResolveStepsCorrectlyForSubmittedStatus() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var createdAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder
                        .status(ApplicationStatus.SUBMITTED)
                        .createdAt(createdAt)
                                                                                );
        applicationRepository.save(application);

        final var uploadedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var documentTracker = DocumentStatusTrackerGenerator.generate(application, builder -> builder
                                                                                    .documentType(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER)
                                                                                    .documentGate(DocumentGate.SUBMISSION)
                                                                                    .uploadedVersion(1)
                                                                                    .lastUploadedAt(uploadedAt)
                                                                                    .lastUploadedFileId(UUID.randomUUID())
                                                                           );
        documentStatusTrackerJpaRepository.save(documentTracker);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                                                                                               .applicationId(application.getId())
                                                                                               .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                                                                                               .allowedBusinessPartnerId(application.getBusinessPartner().getId())
                                                                                               .build();
        final var output = determineProgressHandler.determineProgress(input);

        assertThat(output.steps()).hasSize(6);

        // Step 1: createApplication - COMPLETED (phase > DRAFT)
        assertThat(output.steps().getFirst().labelKey()).isEqualTo("createApplication");
        assertThat(output.steps().getFirst().stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().getFirst().changedAt()).isEqualTo(createdAt.atZone(ZoneId.systemDefault()).toLocalDateTime());

        // Step 2: uploadDocuments - COMPLETED (documents uploaded)
        assertThat(output.steps().get(1).labelKey()).isEqualTo("uploadDocuments");
        assertThat(output.steps().get(1).stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().get(1).changedAt()).isEqualTo(uploadedAt.atZone(ZoneId.systemDefault()).toLocalDateTime());

        // Step 3: firstReview - ACTIVE (status == SUBMITTED)
        assertThat(output.steps().get(2).labelKey()).isEqualTo("firstReview");
        assertThat(output.steps().get(2).stepState()).isEqualTo(DetermineProgressUseCase.StepState.ACTIVE);
        assertThat(output.steps().get(2).changedAt()).isNull();

        // Step 4: physicalMarkImage - UPCOMING (phase < AWAITING_CUSTOMER_ACTION)
        assertThat(output.steps().get(3).labelKey()).isEqualTo("physicalMarkImage");
        assertThat(output.steps().get(3).stepState()).isEqualTo(DetermineProgressUseCase.StepState.UPCOMING);
        assertThat(output.steps().get(3).changedAt()).isNull();

        // Step 5: payment - UPCOMING (phase < AWAITING_CUSTOMER_ACTION)
        assertThat(output.steps().get(4).labelKey()).isEqualTo("payment");
        assertThat(output.steps().get(4).stepState()).isEqualTo(DetermineProgressUseCase.StepState.UPCOMING);
        assertThat(output.steps().get(4).changedAt()).isNull();

        // Step 6: secondReview - UPCOMING (status != APPROVED and phase != READY_FOR_APPROVAL)
        assertThat(output.steps().get(5).labelKey()).isEqualTo("secondReview");
        assertThat(output.steps().get(5).stepState()).isEqualTo(DetermineProgressUseCase.StepState.UPCOMING);
        assertThat(output.steps().get(5).changedAt()).isNull();
    }

    @Test
    void shouldResolveShortFlowStepsForPurchaseRegistration() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var createdAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder
                        .status(ApplicationStatus.SUBMITTED)
                        .registrationDetailType(LicenceType.PURCHASE_REGISTRATION)
                        .createdAt(createdAt)
                                                                                );
        applicationRepository.save(application);

        final var uploadedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var documentTracker = DocumentStatusTrackerGenerator.generate(application, builder -> builder
                .documentType(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER)
                .documentGate(DocumentGate.SUBMISSION)
                .uploadedVersion(1)
                .lastUploadedAt(uploadedAt)
                .lastUploadedFileId(UUID.randomUUID())
                                                                          );
        documentStatusTrackerJpaRepository.save(documentTracker);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                                                                                               .applicationId(application.getId())
                                                                                               .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                                                                                               .allowedBusinessPartnerId(application.getBusinessPartner().getId())
                                                                                               .build();

        final var output = determineProgressHandler.determineProgress(input);

        assertThat(output.steps()).hasSize(4);
        assertThat(output.steps().getFirst().labelKey()).isEqualTo("createApplication");
        assertThat(output.steps().getFirst().stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().getFirst().changedAt()).isEqualTo(createdAt.atZone(ZoneId.systemDefault()).toLocalDateTime());
        assertThat(output.steps().get(1).labelKey()).isEqualTo("uploadDocuments");
        assertThat(output.steps().get(1).stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().get(1).changedAt()).isEqualTo(uploadedAt.atZone(ZoneId.systemDefault()).toLocalDateTime());
        assertThat(output.steps().get(2).labelKey()).isEqualTo("firstReview");
        assertThat(output.steps().get(2).stepState()).isEqualTo(DetermineProgressUseCase.StepState.ACTIVE);
        assertThat(output.steps().get(3).labelKey()).isEqualTo("payment");
        assertThat(output.steps().get(3).stepState()).isEqualTo(DetermineProgressUseCase.StepState.UPCOMING);
    }

    @Test
    void shouldResolveStepsCorrectlyForAwaitingCustomerActionStatus() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var createdAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder
                        .status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)
                        .createdAt(createdAt)
                                                                                );
        applicationRepository.save(application);

        // Mark required submission documents as uploaded
        final var uploadedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var submissionDocumentTracker = DocumentStatusTrackerGenerator.generate(application, builder -> builder
                                                                                              .documentType(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER)
                                                                                              .documentGate(DocumentGate.SUBMISSION)
                                                                                              .requiredVersion(1)
                                                                                              .uploadedVersion(1)
                                                                                              .lastUploadedAt(uploadedAt)
                                                                                              .lastUploadedFileId(UUID.randomUUID())
                                                                                     );
        documentStatusTrackerJpaRepository.save(submissionDocumentTracker);
        final var approvalDocumentTracker = DocumentStatusTracker.createNew(application, DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL);
        documentStatusTrackerJpaRepository.save(approvalDocumentTracker);

        final var awaitingCustomerActionTime = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var awaitingCustomerActionHistory = ApplicationStatusHistory.builder()
                                                                          .id(UUID.randomUUID())
                                                                          .application(application)
                                                                          .status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)
                                                                          .changedAt(awaitingCustomerActionTime)
                                                                          .comment("Moved to awaiting customer action")
                                                                          .build();
        applicationStatusHistoryJpaRepository.save(awaitingCustomerActionHistory);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                                                                                               .applicationId(application.getId())
                                                                                               .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                                                                                               .allowedBusinessPartnerId(application.getBusinessPartner().getId())
                                                                                               .build();

        final var output = determineProgressHandler.determineProgress(input);
        assertThat(output.steps()).hasSize(6);

        // Step 1: createApplication - COMPLETED (phase > DRAFT)
        assertThat(output.steps().getFirst().labelKey()).isEqualTo("createApplication");
        assertThat(output.steps().getFirst().stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().getFirst().changedAt()).isEqualTo(createdAt.atZone(ZoneId.systemDefault()).toLocalDateTime());

        // Step 2: uploadDocuments - COMPLETED (documents uploaded)
        assertThat(output.steps().get(1).labelKey()).isEqualTo("uploadDocuments");
        assertThat(output.steps().get(1).stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().get(1).changedAt()).isEqualTo(uploadedAt.atZone(ZoneId.systemDefault()).toLocalDateTime());

        // Step 3: firstReview - COMPLETED (phase > SUBMITTED)
        assertThat(output.steps().get(2).labelKey()).isEqualTo("firstReview");
        assertThat(output.steps().get(2).stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().get(2).changedAt()).isEqualTo(awaitingCustomerActionTime.atZone(ZoneId.systemDefault()).toLocalDateTime());

        // Step 4: physicalMarkImage - ACTIVE (phase == AWAITING_CUSTOMER_ACTION, no approval docs)
        assertThat(output.steps().get(3).labelKey()).isEqualTo("physicalMarkImage");
        assertThat(output.steps().get(3).stepState()).isEqualTo(DetermineProgressUseCase.StepState.ACTIVE);
        assertThat(output.steps().get(3).changedAt()).isNull(); // no approval documents

        // Step 5: payment - ACTIVE (phase >= AWAITING_CUSTOMER_ACTION, not paid)
        assertThat(output.steps().get(4).labelKey()).isEqualTo("payment");
        assertThat(output.steps().get(4).stepState()).isEqualTo(DetermineProgressUseCase.StepState.ACTIVE);
        assertThat(output.steps().get(4).changedAt()).isNull(); // not paid yet

        // Step 6: secondReview - UPCOMING (status != APPROVED and phase != READY_FOR_APPROVAL)
        assertThat(output.steps().get(5).labelKey()).isEqualTo("secondReview");
        assertThat(output.steps().get(5).stepState()).isEqualTo(DetermineProgressUseCase.StepState.UPCOMING);
        assertThat(output.steps().get(5).changedAt()).isNull(); // not reached APPROVED status
    }

    @Test
    void shouldResolveStepsCorrectlyForCustomerReviewRequestedStatus() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var createdAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder
                        .status(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED)
                        .createdAt(createdAt)
                                                                                );
        applicationRepository.save(application);

        // reupload requested
        final var uploadedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var documentTracker = DocumentStatusTrackerGenerator.generate(application, builder -> builder
                                                                                    .documentType(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER)
                                                                                    .documentGate(DocumentGate.SUBMISSION)
                                                                                    .uploadedVersion(1)
                                                                                    .lastUploadedAt(uploadedAt)
                                                                                    .lastUploadedFileId(UUID.randomUUID())
                                                                           );
        documentTracker.requestReupload(List.of());
        documentStatusTrackerJpaRepository.save(documentTracker);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                                                                                               .applicationId(application.getId())
                                                                                               .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                                                                                               .allowedBusinessPartnerId(application.getBusinessPartner().getId())
                                                                                               .build();
        final var output = determineProgressHandler.determineProgress(input);
        assertThat(output.steps()).hasSize(6);

        // Step 1: createApplication - COMPLETED (phase > DRAFT)
        assertThat(output.steps().getFirst().labelKey()).isEqualTo("createApplication");
        assertThat(output.steps().getFirst().stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().getFirst().changedAt()).isEqualTo(createdAt.atZone(ZoneId.systemDefault()).toLocalDateTime());

        // Step 2: uploadDocuments - ACTIVE (no documents uploaded)
        assertThat(output.steps().get(1).labelKey()).isEqualTo("uploadDocuments");
        assertThat(output.steps().get(1).stepState()).isEqualTo(DetermineProgressUseCase.StepState.ACTIVE);
        assertThat(output.steps().get(1).changedAt()).isEqualTo(uploadedAt.atZone(ZoneId.systemDefault()).toLocalDateTime());

        // Step 3: firstReview - UPCOMING (phase == SUBMITTED)
        assertThat(output.steps().get(2).labelKey()).isEqualTo("firstReview");
        assertThat(output.steps().get(2).stepState()).isEqualTo(DetermineProgressUseCase.StepState.UPCOMING);
        assertThat(output.steps().get(2).changedAt()).isNull();

        // Step 4: physicalMarkImage - UPCOMING (phase < AWAITING_CUSTOMER_ACTION)
        assertThat(output.steps().get(3).labelKey()).isEqualTo("physicalMarkImage");
        assertThat(output.steps().get(3).stepState()).isEqualTo(DetermineProgressUseCase.StepState.UPCOMING);
        assertThat(output.steps().get(3).changedAt()).isNull(); // no approval documents uploaded yet

        // Step 5: payment - UPCOMING (phase >= AWAITING_CUSTOMER_ACTION, not paid)
        assertThat(output.steps().get(4).labelKey()).isEqualTo("payment");
        assertThat(output.steps().get(4).stepState()).isEqualTo(DetermineProgressUseCase.StepState.UPCOMING);
        assertThat(output.steps().get(4).changedAt()).isNull(); // not paid yet

        // Step 6: secondReview - UPCOMING (status != APPROVED and phase != READY_FOR_APPROVAL)
        assertThat(output.steps().get(5).labelKey()).isEqualTo("secondReview");
        assertThat(output.steps().get(5).stepState()).isEqualTo(DetermineProgressUseCase.StepState.UPCOMING);
        assertThat(output.steps().get(5).changedAt()).isNull(); // not reached APPROVED status
    }

    @Test
    void shouldResolveStepsCorrectlyForAwaitingPaymentStatus() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var createdAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder
                        .status(ApplicationStatus.AWAITING_PAYMENT)
                        .createdAt(createdAt)
                                                                                );
        applicationRepository.save(application);

        // docs
        final var submissionUploadedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var submissionDocumentTracker = DocumentStatusTrackerGenerator.generate(application, builder -> builder
                                                                                              .documentType(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER)
                                                                                              .documentGate(DocumentGate.SUBMISSION)
                                                                                              .uploadedVersion(1)
                                                                                              .lastUploadedAt(submissionUploadedAt)
                                                                                              .lastUploadedFileId(UUID.randomUUID())
                                                                                     );
        documentStatusTrackerJpaRepository.save(submissionDocumentTracker);
        final var approvalUploadedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var approvalDocumentTracker = DocumentStatusTrackerGenerator.generate(application, builder -> builder
                                                                                            .documentType(DocumentType.PHYSICAL_MARK_IMAGE)
                                                                                            .documentGate(DocumentGate.APPROVAL)
                                                                                            .uploadedVersion(1)
                                                                                            .lastUploadedAt(approvalUploadedAt)
                                                                                            .lastUploadedFileId(UUID.randomUUID())
                                                                                   );
        documentStatusTrackerJpaRepository.save(approvalDocumentTracker);

        // Create status history for AWAITING_CUSTOMER_ACTION
        final var awaitingCustomerActionTime = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var awaitingCustomerActionHistory = ApplicationStatusHistory.builder()
                                                                          .id(UUID.randomUUID())
                                                                          .application(application)
                                                                          .status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)
                                                                          .changedAt(awaitingCustomerActionTime)
                                                                          .comment("Moved to awaiting customer action")
                                                                          .build();
        applicationStatusHistoryJpaRepository.save(awaitingCustomerActionHistory);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                                                                                               .applicationId(application.getId())
                                                                                               .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                                                                                               .allowedBusinessPartnerId(application.getBusinessPartner().getId())
                                                                                               .build();
        final var output = determineProgressHandler.determineProgress(input);
        assertThat(output.steps()).hasSize(6);

        // Step 1: createApplication - COMPLETED (phase > DRAFT)
        assertThat(output.steps().getFirst().labelKey()).isEqualTo("createApplication");
        assertThat(output.steps().getFirst().stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().getFirst().changedAt()).isEqualTo(createdAt.atZone(ZoneId.systemDefault()).toLocalDateTime());

        // Step 2: uploadDocuments - COMPLETED (no documents uploaded)
        assertThat(output.steps().get(1).labelKey()).isEqualTo("uploadDocuments");
        assertThat(output.steps().get(1).stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().get(1).changedAt()).isEqualTo(submissionUploadedAt.atZone(ZoneId.systemDefault()).toLocalDateTime());

        // Step 3: firstReview - COMPLETED (phase > SUBMITTED)
        assertThat(output.steps().get(2).labelKey()).isEqualTo("firstReview");
        assertThat(output.steps().get(2).stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().get(2).changedAt()).isEqualTo(awaitingCustomerActionTime.atZone(ZoneId.systemDefault()).toLocalDateTime());

        // Step 4: physicalMarkImage - COMPLETED (phase == AWAITING_CUSTOMER_ACTION, approval docs uploaded)
        assertThat(output.steps().get(3).labelKey()).isEqualTo("physicalMarkImage");
        assertThat(output.steps().get(3).stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().get(3).changedAt()).isEqualTo(approvalUploadedAt.atZone(ZoneId.systemDefault()).toLocalDateTime());

        // Step 5: payment - ACTIVE (phase >= AWAITING_CUSTOMER_ACTION, not paid)
        assertThat(output.steps().get(4).labelKey()).isEqualTo("payment");
        assertThat(output.steps().get(4).stepState()).isEqualTo(DetermineProgressUseCase.StepState.ACTIVE);
        assertThat(output.steps().get(4).changedAt()).isNull(); // not paid yet

        // Step 6: secondReview - UPCOMING (status != APPROVED and phase != READY_FOR_APPROVAL)
        assertThat(output.steps().get(5).labelKey()).isEqualTo("secondReview");
        assertThat(output.steps().get(5).stepState()).isEqualTo(DetermineProgressUseCase.StepState.UPCOMING);
        assertThat(output.steps().get(5).changedAt()).isNull(); // not reached APPROVED status
    }

    @Test
    void shouldResolveStepsCorrectlyForReadyForApprovalStatus() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var createdAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder
                        .status(ApplicationStatus.READY_FOR_APPROVAL)
                        .createdAt(createdAt)
                                                                                );
        application.markPaid(Instant.now().truncatedTo(ChronoUnit.SECONDS));
        applicationRepository.save(application);

        // docs
        final var submissionUploadedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var submissionDocumentTracker = DocumentStatusTrackerGenerator.generate(application, builder -> builder
                                                                                              .documentType(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER)
                                                                                              .documentGate(DocumentGate.SUBMISSION)
                                                                                              .uploadedVersion(1)
                                                                                              .lastUploadedAt(submissionUploadedAt)
                                                                                              .lastUploadedFileId(UUID.randomUUID())
                                                                                     );
        documentStatusTrackerJpaRepository.save(submissionDocumentTracker);
        final var approvalDocsUploadedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var approvalDocumentTracker = DocumentStatusTrackerGenerator.generate(application, builder -> builder
                                                                                            .documentType(DocumentType.PHYSICAL_MARK_IMAGE)
                                                                                            .documentGate(DocumentGate.APPROVAL)
                                                                                            .uploadedVersion(1)
                                                                                            .lastUploadedAt(approvalDocsUploadedAt)
                                                                                            .lastUploadedFileId(UUID.randomUUID())
                                                                                   );
        documentStatusTrackerJpaRepository.save(approvalDocumentTracker);

        // Create status history for AWAITING_CUSTOMER_ACTION
        final var awaitingCustomerActionTime = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var awaitingCustomerActionHistory = ApplicationStatusHistory.builder()
                                                                          .id(UUID.randomUUID())
                                                                          .application(application)
                                                                          .status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)
                                                                          .changedAt(awaitingCustomerActionTime)
                                                                          .comment("Moved to awaiting customer action")
                                                                          .build();
        applicationStatusHistoryJpaRepository.save(awaitingCustomerActionHistory);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                                                                                               .applicationId(application.getId())
                                                                                               .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                                                                                               .allowedBusinessPartnerId(application.getBusinessPartner().getId())
                                                                                               .build();
        final var output = determineProgressHandler.determineProgress(input);
        assertThat(output.steps()).hasSize(6);

        // Step 1: createApplication - COMPLETED (phase > DRAFT)
        assertThat(output.steps().getFirst().labelKey()).isEqualTo("createApplication");
        assertThat(output.steps().getFirst().stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().getFirst().changedAt()).isEqualTo(createdAt.atZone(ZoneId.systemDefault()).toLocalDateTime());

        // Step 2: uploadDocuments - COMPLETED (documents uploaded)
        assertThat(output.steps().get(1).labelKey()).isEqualTo("uploadDocuments");
        assertThat(output.steps().get(1).stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().get(1).changedAt()).isEqualTo(submissionUploadedAt.atZone(ZoneId.systemDefault()).toLocalDateTime());

        // Step 3: firstReview - COMPLETED (phase > SUBMITTED)
        assertThat(output.steps().get(2).labelKey()).isEqualTo("firstReview");
        assertThat(output.steps().get(2).stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().get(2).changedAt()).isEqualTo(awaitingCustomerActionTime.atZone(ZoneId.systemDefault()).toLocalDateTime());

        // Step 4: physicalMarkImage - COMPLETED (phase > AWAITING_CUSTOMER_ACTION)
        assertThat(output.steps().get(3).labelKey()).isEqualTo("physicalMarkImage");
        assertThat(output.steps().get(3).stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().get(3).changedAt()).isEqualTo(approvalDocsUploadedAt.atZone(ZoneId.systemDefault()).toLocalDateTime());

        // Step 5: payment - COMPLETED (phase >= AWAITING_CUSTOMER_ACTION, paid)
        assertThat(output.steps().get(4).labelKey()).isEqualTo("payment");
        assertThat(output.steps().get(4).stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().get(4).changedAt()).isEqualTo(application.getPaidAt().atZone(ZoneId.systemDefault()).toLocalDateTime());

        // Step 6: secondReview - ACTIVE (phase == READY_FOR_APPROVAL)
        assertThat(output.steps().get(5).labelKey()).isEqualTo("secondReview");
        assertThat(output.steps().get(5).stepState()).isEqualTo(DetermineProgressUseCase.StepState.ACTIVE);
        assertThat(output.steps().get(5).changedAt()).isNull(); // not reached APPROVED status yet
    }

    @Test
    void shouldResolveStepsCorrectlyForFinalReworkRequestedStatus() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var createdAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder
                        .status(ApplicationStatus.FINAL_REWORK_REQUESTED)
                        .createdAt(createdAt)
                                                                                );
        application.markPaid(Instant.now().truncatedTo(ChronoUnit.SECONDS));
        applicationRepository.save(application);

        // docs
        final var submissionUploadedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var submissionDocumentTracker = DocumentStatusTrackerGenerator.generate(application, builder -> builder
                                                                                              .documentType(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER)
                                                                                              .documentGate(DocumentGate.SUBMISSION)
                                                                                              .uploadedVersion(1)
                                                                                              .lastUploadedAt(submissionUploadedAt)
                                                                                              .lastUploadedFileId(UUID.randomUUID())
                                                                                     );
        documentStatusTrackerJpaRepository.save(submissionDocumentTracker);
        final var approvalDocsUploadedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var approvalDocumentTracker = DocumentStatusTrackerGenerator.generate(application, builder -> builder
                                                                                            .documentType(DocumentType.PHYSICAL_MARK_IMAGE)
                                                                                            .documentGate(DocumentGate.APPROVAL)
                                                                                            .uploadedVersion(1)
                                                                                            .lastUploadedAt(approvalDocsUploadedAt)
                                                                                            .lastUploadedFileId(UUID.randomUUID())
                                                                                   );
        approvalDocumentTracker.requestReupload(List.of());
        documentStatusTrackerJpaRepository.save(approvalDocumentTracker);

        // Create status history for AWAITING_CUSTOMER_ACTION
        final var awaitingCustomerActionTime = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var awaitingCustomerActionHistory = ApplicationStatusHistory.builder()
                                                                          .id(UUID.randomUUID())
                                                                          .application(application)
                                                                          .status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)
                                                                          .changedAt(awaitingCustomerActionTime)
                                                                          .comment("Moved to awaiting customer action")
                                                                          .build();
        applicationStatusHistoryJpaRepository.save(awaitingCustomerActionHistory);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                                                                                               .applicationId(application.getId())
                                                                                               .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                                                                                               .allowedBusinessPartnerId(application.getBusinessPartner().getId())
                                                                                               .build();
        final var output = determineProgressHandler.determineProgress(input);
        assertThat(output.steps()).hasSize(6);

        // Step 1: createApplication - COMPLETED (phase > DRAFT)
        assertThat(output.steps().getFirst().labelKey()).isEqualTo("createApplication");
        assertThat(output.steps().getFirst().stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().getFirst().changedAt()).isEqualTo(createdAt.atZone(ZoneId.systemDefault()).toLocalDateTime());

        // Step 2: uploadDocuments - COMPLETED (documents uploaded)
        assertThat(output.steps().get(1).labelKey()).isEqualTo("uploadDocuments");
        assertThat(output.steps().get(1).stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().get(1).changedAt()).isEqualTo(submissionUploadedAt.atZone(ZoneId.systemDefault()).toLocalDateTime());

        // Step 3: firstReview - COMPLETED (phase > SUBMITTED)
        assertThat(output.steps().get(2).labelKey()).isEqualTo("firstReview");
        assertThat(output.steps().get(2).stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().get(2).changedAt()).isEqualTo(awaitingCustomerActionTime.atZone(ZoneId.systemDefault()).toLocalDateTime());

        // Step 4: physicalMarkImage - COMPLETED (phase > AWAITING_CUSTOMER_ACTION)
        assertThat(output.steps().get(3).labelKey()).isEqualTo("physicalMarkImage");
        assertThat(output.steps().get(3).stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().get(3).changedAt()).isEqualTo(approvalDocsUploadedAt.atZone(ZoneId.systemDefault()).toLocalDateTime());

        // Step 5: payment - COMPLETED (phase >= AWAITING_CUSTOMER_ACTION, not paid)
        assertThat(output.steps().get(4).labelKey()).isEqualTo("payment");
        assertThat(output.steps().get(4).stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().get(4).changedAt()).isEqualTo(application.getPaidAt().atZone(ZoneId.systemDefault()).toLocalDateTime());

        // Step 6: secondReview - ACTIVE (phase == READY_FOR_APPROVAL)
        assertThat(output.steps().get(5).labelKey()).isEqualTo("secondReview");
        assertThat(output.steps().get(5).stepState()).isEqualTo(DetermineProgressUseCase.StepState.ACTIVE);
        assertThat(output.steps().get(5).changedAt()).isNull();
    }

    // Specific scenario tests for variable steps

    @Test
    void shouldResolvePhysicalMarkImageStepAsCompletedWhenAwaitingCustomerActionAndApprovalDocsUploaded() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder.status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)
                                                                                );
        applicationRepository.save(application);

        // Upload APPROVAL documents (physical mark image)
        final var approvalUploadedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var approvalDocTracker = DocumentStatusTrackerGenerator.generate(application, builder -> builder
                                                                                       .documentType(DocumentType.PHYSICAL_MARK_IMAGE)
                                                                                       .documentGate(DocumentGate.APPROVAL)
                                                                                       .uploadedVersion(1)
                                                                                       .lastUploadedAt(approvalUploadedAt)
                                                                                       .lastUploadedFileId(UUID.randomUUID())
                                                                              );
        documentStatusTrackerJpaRepository.save(approvalDocTracker);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                                                                                               .applicationId(application.getId())
                                                                                               .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                                                                                               .allowedBusinessPartnerId(application.getBusinessPartner().getId())
                                                                                               .build();

        final var output = determineProgressHandler.determineProgress(input);

        // Verify only physicalMarkImage step
        final var physicalMarkImageStep = output.steps().get(3);
        assertThat(physicalMarkImageStep.labelKey()).isEqualTo("physicalMarkImage");
        assertThat(physicalMarkImageStep.stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(physicalMarkImageStep.changedAt()).isEqualTo(approvalUploadedAt.atZone(ZoneId.systemDefault()).toLocalDateTime());
    }

    @Test
    void shouldResolvePhysicalMarkImageStepAsActiveWhenAwaitingCustomerActionAndApprovalDocsMissing() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder.status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)
                                                                                );
        applicationRepository.save(application);

        // missing APPROVAL documents (physical mark image)
        final var approvalDocTracker = DocumentStatusTracker.createNew(application, DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL);
        documentStatusTrackerJpaRepository.save(approvalDocTracker);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                                                                                               .applicationId(application.getId())
                                                                                               .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                                                                                               .allowedBusinessPartnerId(application.getBusinessPartner().getId())
                                                                                               .build();

        final var output = determineProgressHandler.determineProgress(input);

        // Verify only physicalMarkImage step
        final var physicalMarkImageStep = output.steps().get(3);
        assertThat(physicalMarkImageStep.labelKey()).isEqualTo("physicalMarkImage");
        assertThat(physicalMarkImageStep.stepState()).isEqualTo(DetermineProgressUseCase.StepState.ACTIVE);
        assertThat(physicalMarkImageStep.changedAt()).isNull(); // no approval documents uploaded yet
    }

    @Test
    void givenIndividualMeltersLicenceWithExistingMarkImage_whenAwaitingCustomerAction_thenPhysicalMarkImageStepIsActive() {
        final var businessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var markImageSource = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(businessPartner)
                .registrationDetailType(MarkType.RESPONSIBILITY_MARK)));
        final var application = Application.createNewRegistration(LicenceType.INDIVIDUAL_MELTERS_LICENCE, businessPartner, markImageSource,
                MarkImageSourceType.FROM_EXISTING_REGISTRATION, "Juwelier", null, null);
        application.changeStatus(ApplicationStatus.AWAITING_CUSTOMER_ACTION);
        storageHelper.store(application);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                .applicationId(application.getId())
                .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                .allowedBusinessPartnerId(businessPartner.getId())
                .build();

        final var output = determineProgressHandler.determineProgress(input);

        assertThat(output.steps())
                .filteredOn(step -> step.labelKey().equals("physicalMarkImage"))
                .singleElement()
                .satisfies(step -> assertThat(step.stepState()).isEqualTo(DetermineProgressUseCase.StepState.ACTIVE));
        assertThat(output.banner().bannerState()).isEqualTo(DetermineProgressUseCase.BannerState.REQUIREMENTS_NOT_MET);
        assertThat(output.banner().missingDocuments()).containsExactlyInAnyOrder(
                DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER,
                DocumentType.PHYSICAL_MARK_IMAGE
        );
    }

    @Test
    void givenIndividualMeltersLicenceWithExistingMarkImage_whenPhysicalMarkImageUploaded_thenPhysicalMarkImageStepIsCompleted() {
        final var businessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var markImageSource = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(businessPartner)
                .registrationDetailType(MarkType.RESPONSIBILITY_MARK)));
        final var application = Application.createNewRegistration(MarkType.INDIVIDUAL_MELTERS_MARK, businessPartner, markImageSource,
                MarkImageSourceType.FROM_EXISTING_REGISTRATION, "Juwelier", null, null);
        application.changeStatus(ApplicationStatus.AWAITING_CUSTOMER_ACTION);
        storageHelper.store(application);

        application.getDocumentStatusTrackers().forEach(tracker -> {
            tracker.trackNewUpload(UUID.randomUUID());
            documentStatusTrackerJpaRepository.save(tracker);
        });

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                .applicationId(application.getId())
                .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                .allowedBusinessPartnerId(businessPartner.getId())
                .build();

        final var output = determineProgressHandler.determineProgress(input);

        assertThat(output.steps())
                .filteredOn(step -> step.labelKey().equals("physicalMarkImage"))
                .singleElement()
                .satisfies(step -> assertThat(step.stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED));
    }

    @Test
    void shouldResolvePaymentStepAsCompletedWhenPaidAndPhaseAtLeastAwaitingCustomerAction() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder.status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)
                                                                                );
        final var paidAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        application.markPaid(paidAt);
        applicationRepository.save(application);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                                                                                               .applicationId(application.getId())
                                                                                               .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                                                                                               .allowedBusinessPartnerId(application.getBusinessPartner().getId())
                                                                                               .build();

        final var output = determineProgressHandler.determineProgress(input);

        // Verify only payment step
        final var paymentStep = output.steps().get(4);
        assertThat(paymentStep.labelKey()).isEqualTo("payment");
        assertThat(paymentStep.stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(paymentStep.changedAt()).isEqualTo(paidAt.atZone(ZoneId.systemDefault()).toLocalDateTime());
    }

    @Test
    void shouldResolvePaymentStepAsActiveWhenNotPaidAndPhaseAtLeastAwaitingCustomerAction() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder.status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)
                                                                                );
        applicationRepository.save(application);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                                                                                               .applicationId(application.getId())
                                                                                               .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                                                                                               .allowedBusinessPartnerId(application.getBusinessPartner().getId())
                                                                                               .build();

        final var output = determineProgressHandler.determineProgress(input);

        // Verify only payment step
        final var paymentStep = output.steps().get(4);
        assertThat(paymentStep.labelKey()).isEqualTo("payment");
        assertThat(paymentStep.stepState()).isEqualTo(DetermineProgressUseCase.StepState.ACTIVE);
        assertThat(paymentStep.changedAt()).isNull(); // not paid yet
    }

    @Test
    void shouldResolvePaymentStepAsUpcomingWhenPhaseBelowAwaitingCustomerAction() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder.status(ApplicationStatus.SUBMITTED)
                                                                                );
        applicationRepository.save(application);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                                                                                               .applicationId(application.getId())
                                                                                               .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                                                                                               .allowedBusinessPartnerId(application.getBusinessPartner().getId())
                                                                                               .build();

        final var output = determineProgressHandler.determineProgress(input);

        // Verify only payment step
        final var paymentStep = output.steps().get(4);
        assertThat(paymentStep.labelKey()).isEqualTo("payment");
        assertThat(paymentStep.stepState()).isEqualTo(DetermineProgressUseCase.StepState.UPCOMING);
        assertThat(paymentStep.changedAt()).isNull(); // not reached AWAITING_CUSTOMER_ACTION phase yet
    }

    @Test
    void shouldResolveStepsCorrectlyForShortFlowApplicationWithAwaitingPaymentStatus() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var createdAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder
                        .applicationType(ApplicationType.RENEWAL)
                        .status(ApplicationStatus.AWAITING_PAYMENT)
                        .createdAt(createdAt)
        );
        applicationRepository.save(application);

        final var submissionDocumentTracker = DocumentStatusTrackerGenerator.generate(application, builder -> builder
                .documentType(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER)
                .documentGate(DocumentGate.SUBMISSION)
                .uploadedVersion(1)
                .lastUploadedAt(Instant.now().truncatedTo(ChronoUnit.SECONDS))
                .lastUploadedFileId(UUID.randomUUID())
        );
        documentStatusTrackerJpaRepository.save(submissionDocumentTracker);

        final var awaitingPaymentTime = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var awaitingPaymentHistory = ApplicationStatusHistory.builder()
                                                                   .id(UUID.randomUUID())
                                                                   .application(application)
                                                                   .status(ApplicationStatus.AWAITING_PAYMENT)
                                                                   .changedAt(awaitingPaymentTime)
                                                                   .comment("Moved to awaiting payment")
                                                                   .build();
        applicationStatusHistoryJpaRepository.save(awaitingPaymentHistory);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                .applicationId(application.getId())
                .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                .allowedBusinessPartnerId(application.getBusinessPartner().getId())
                .build();

        final var output = determineProgressHandler.determineProgress(input);

        assertThat(output.applicationType()).isEqualTo(ApplicationType.RENEWAL);
        assertThat(output.steps()).hasSize(4);

        assertThat(output.steps().getFirst().labelKey()).isEqualTo("createApplication");
        assertThat(output.steps().getFirst().stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);

        assertThat(output.steps().get(1).labelKey()).isEqualTo("uploadDocuments");
        assertThat(output.steps().get(1).stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);

        assertThat(output.steps().get(2).labelKey()).isEqualTo("firstReview");
        assertThat(output.steps().get(2).stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);
        assertThat(output.steps().get(2).changedAt()).isEqualTo(awaitingPaymentTime.atZone(ZoneId.systemDefault()).toLocalDateTime());

        assertThat(output.steps().get(3).labelKey()).isEqualTo("payment");
        assertThat(output.steps().get(3).stepState()).isEqualTo(DetermineProgressUseCase.StepState.ACTIVE);
    }

    @Test
    void whenShortFlowApplicationHasAwaitingCustomerActionHistoryButNoAwaitingPaymentHistory_thenFirstReviewChangedAtIsNull() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var createdAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder
                        .applicationType(ApplicationType.RENEWAL)
                        .status(ApplicationStatus.AWAITING_PAYMENT)
                        .createdAt(createdAt)
        );
        applicationRepository.save(application);

        final var submissionDocumentTracker = DocumentStatusTrackerGenerator.generate(application, builder -> builder
                .documentType(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER)
                .documentGate(DocumentGate.SUBMISSION)
                .uploadedVersion(1)
                .lastUploadedAt(Instant.now().truncatedTo(ChronoUnit.SECONDS))
                .lastUploadedFileId(UUID.randomUUID())
        );
        documentStatusTrackerJpaRepository.save(submissionDocumentTracker);

        // SHORT flow applications should never actually record an AWAITING_CUSTOMER_ACTION
        // history entry, but this confirms firstReview's changedAt is not accidentally
        // resolved from it for SHORT flow applications.
        final var awaitingCustomerActionHistory = ApplicationStatusHistory.builder()
                                                                          .id(UUID.randomUUID())
                                                                          .application(application)
                                                                          .status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)
                                                                          .changedAt(Instant.now().truncatedTo(ChronoUnit.SECONDS))
                                                                          .comment("Should be ignored for SHORT flow")
                                                                          .build();
        applicationStatusHistoryJpaRepository.save(awaitingCustomerActionHistory);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                .applicationId(application.getId())
                .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                .allowedBusinessPartnerId(application.getBusinessPartner().getId())
                .build();

        final var output = determineProgressHandler.determineProgress(input);

        assertThat(output.steps().get(2).labelKey()).isEqualTo("firstReview");
        assertThat(output.steps().get(2).changedAt()).isNull();
    }

    @Test
    void shouldResolveStepsCorrectlyForDeletionFlowApplicationWithReadyForApprovalStatus() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var createdAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder
                        .applicationType(ApplicationType.DELETION)
                        .status(ApplicationStatus.READY_FOR_APPROVAL)
                        .createdAt(createdAt)
        );
        applicationRepository.save(application);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                .applicationId(application.getId())
                .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                .allowedBusinessPartnerId(application.getBusinessPartner().getId())
                .build();

        final var output = determineProgressHandler.determineProgress(input);

        assertThat(output.applicationType()).isEqualTo(ApplicationType.DELETION);
        assertThat(output.steps()).hasSize(2);

        assertThat(output.steps().getFirst().labelKey()).isEqualTo("createApplication");
        assertThat(output.steps().getFirst().stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED);

        assertThat(output.steps().getLast().labelKey()).isEqualTo("secondReview");
        assertThat(output.steps().getLast().stepState()).isEqualTo(DetermineProgressUseCase.StepState.ACTIVE);
    }

    @Test
    void shouldReturnApplicationTypeInOutputForNewRegistration() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder
                        .applicationType(ApplicationType.NEW_REGISTRATION)
                        .status(ApplicationStatus.DRAFT)
        );
        applicationRepository.save(application);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                .applicationId(application.getId())
                .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                .allowedBusinessPartnerId(application.getBusinessPartner().getId())
                .build();

        final var output = determineProgressHandler.determineProgress(input);

        assertThat(output.applicationType()).isEqualTo(ApplicationType.NEW_REGISTRATION);
        assertThat(output.steps()).hasSize(6);
    }

    @Test
    void shouldReturnExpiresOnInBannerForRenewalApprovedApplication() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var savedBusinessPartner = businessPartnerRepository.save(businessPartner);
        final var registrationReference = RegistrationReferenceGenerator.generate(r -> r.businessPartner(savedBusinessPartner));
        registrationReferenceRepository.save(registrationReference);

        final var application = ApplicationGenerator.generateWithBusinessPartner(
                savedBusinessPartner,
                appBuilder -> appBuilder
                        .applicationType(ApplicationType.RENEWAL)
                        .status(ApplicationStatus.APPROVED)
                        .subjectRegistrationId(registrationReference.getRegistrationId())
        );
        applicationRepository.save(application);

        final ApplicationAuthorizationServiceInput input = ApplicationAuthorizationServiceInput.builder()
                .applicationId(application.getId())
                .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                .allowedBusinessPartnerId(application.getBusinessPartner().getId())
                .build();

        final var output = determineProgressHandler.determineProgress(input);

        assertThat(output.banner().bannerState()).isEqualTo(DetermineProgressUseCase.BannerState.SUCCESSFULLY_TERMINATED);
        assertThat(output.banner().expiresOn()).isEqualTo(registrationReference.getExpiresOn());
    }

    @Test
    void whenFullFlowApplicationWithAuditStatusPending_thenAuditStepIsActive() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.NEW_REGISTRATION)
                .status(ApplicationStatus.READY_FOR_APPROVAL)
                .auditStatus(AuditStatus.PENDING)));
        final var input = ApplicationAuthorizationServiceInput.builder()
                .applicationId(application.getId())
                .authenticatedActorType(ActorType.EMPLOYEE_EMK)
                .allowedTypes(List.of(RegistrationType.MARK))
                .build();

        final var output = determineProgressHandler.determineProgress(input);

        assertThat(output.steps())
                .filteredOn(step -> step.labelKey().equals("audit"))
                .singleElement()
                .satisfies(step -> assertThat(step.stepState()).isEqualTo(DetermineProgressUseCase.StepState.ACTIVE));
    }

    @Test
    void whenFullFlowApplicationWithAuditStatusCompleted_thenAuditStepIsCompleted() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.NEW_REGISTRATION)
                .status(ApplicationStatus.APPROVED)
                .auditStatus(AuditStatus.COMPLETED)));
        final var input = ApplicationAuthorizationServiceInput.builder()
                .applicationId(application.getId())
                .authenticatedActorType(ActorType.EMPLOYEE_EMK)
                .allowedTypes(List.of(RegistrationType.MARK))
                .build();

        final var output = determineProgressHandler.determineProgress(input);

        assertThat(output.steps())
                .filteredOn(step -> step.labelKey().equals("audit"))
                .singleElement()
                .satisfies(step -> assertThat(step.stepState()).isEqualTo(DetermineProgressUseCase.StepState.COMPLETED));
    }

    @Test
    void givenFullFlowApplicationWithCompletedAudit_whenDetermineProgress_thenAuditStepShowsCompletionTime() {
        final var completedAt = Instant.parse("2026-01-02T08:30:00Z");
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.NEW_REGISTRATION)
                .status(ApplicationStatus.APPROVED)
                .auditStatus(AuditStatus.COMPLETED)
                .auditCompletedAt(completedAt)));
        final var input = ApplicationAuthorizationServiceInput.builder()
                .applicationId(application.getId())
                .authenticatedActorType(ActorType.EMPLOYEE_EMK)
                .allowedTypes(List.of(RegistrationType.MARK))
                .build();

        final var output = determineProgressHandler.determineProgress(input);

        assertThat(output.steps())
                .filteredOn(step -> step.labelKey().equals("audit"))
                .singleElement()
                .satisfies(step -> assertThat(step.changedAt()).isEqualTo(completedAt.atZone(ZoneId.systemDefault()).toLocalDateTime()));
    }

    @Test
    void givenFullFlowApplicationWithPendingAudit_whenDetermineProgress_thenAuditStepHasNoCompletionTime() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.NEW_REGISTRATION)
                .status(ApplicationStatus.READY_FOR_APPROVAL)
                .auditStatus(AuditStatus.PENDING)));
        final var input = ApplicationAuthorizationServiceInput.builder()
                .applicationId(application.getId())
                .authenticatedActorType(ActorType.EMPLOYEE_EMK)
                .allowedTypes(List.of(RegistrationType.MARK))
                .build();

        final var output = determineProgressHandler.determineProgress(input);

        assertThat(output.steps())
                .filteredOn(step -> step.labelKey().equals("audit"))
                .singleElement()
                .satisfies(step -> assertThat(step.changedAt()).isNull());
    }

    @Test
    void whenApplicationWithAuditStatusNotNeeded_thenNoAuditStepIsShown() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.NEW_REGISTRATION)
                .status(ApplicationStatus.READY_FOR_APPROVAL)
                .auditStatus(AuditStatus.NOT_NEEDED)));
        final var input = ApplicationAuthorizationServiceInput.builder()
                .applicationId(application.getId())
                .authenticatedActorType(ActorType.EMPLOYEE_EMK)
                .allowedTypes(List.of(RegistrationType.MARK))
                .build();

        final var output = determineProgressHandler.determineProgress(input);

        assertThat(output.steps())
                .noneMatch(step -> step.labelKey().equals("audit"));
    }

    @Test
    void whenShortFlowApplicationWithAuditStatusPending_thenAuditStepIsActive() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.RENEWAL)
                .status(ApplicationStatus.AWAITING_PAYMENT)
                .auditStatus(AuditStatus.PENDING)));
        final var input = ApplicationAuthorizationServiceInput.builder()
                .applicationId(application.getId())
                .authenticatedActorType(ActorType.EMPLOYEE_EMK)
                .allowedTypes(List.of(RegistrationType.MARK))
                .build();

        final var output = determineProgressHandler.determineProgress(input);

        assertThat(output.steps())
                .filteredOn(step -> step.labelKey().equals("audit"))
                .singleElement()
                .satisfies(step -> assertThat(step.stepState()).isEqualTo(DetermineProgressUseCase.StepState.ACTIVE));
    }

    @Test
    void whenFullFlowApplicationHasAuditStep_thenAuditStepIsLastAndAfterSecondReview() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.NEW_REGISTRATION)
                .status(ApplicationStatus.READY_FOR_APPROVAL)
                .auditStatus(AuditStatus.PENDING)));
        final var input = ApplicationAuthorizationServiceInput.builder()
                .applicationId(application.getId())
                .authenticatedActorType(ActorType.EMPLOYEE_EMK)
                .allowedTypes(List.of(RegistrationType.MARK))
                .build();

        final var output = determineProgressHandler.determineProgress(input);

        final var labelKeys = output.steps().stream().map(DetermineProgressUseCase.StepOutput::labelKey).toList();

        assertThat(labelKeys).containsExactly(
                "createApplication",
                "uploadDocuments",
                "firstReview",
                "physicalMarkImage",
                "payment",
                "secondReview",
                "audit"
                                              );
    }

    @Test
    void whenShortFlowApplicationHasAuditStep_thenAuditStepIsLastAndAfterPayment() {
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a
                .applicationType(ApplicationType.RENEWAL)
                .status(ApplicationStatus.AWAITING_PAYMENT)
                .auditStatus(AuditStatus.PENDING)));
        final var input = ApplicationAuthorizationServiceInput.builder()
                .applicationId(application.getId())
                .authenticatedActorType(ActorType.EMPLOYEE_EMK)
                .allowedTypes(List.of(RegistrationType.MARK))
                .build();

        final var output = determineProgressHandler.determineProgress(input);

        final var labelKeys = output.steps().stream().map(DetermineProgressUseCase.StepOutput::labelKey).toList();

        assertThat(labelKeys).containsExactly(
                "createApplication",
                "uploadDocuments",
                "firstReview",
                "payment",
                "audit"
                                              );
    }

}
