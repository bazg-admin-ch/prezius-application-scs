package ch.admin.bazg.prezius.application.application.implementation.getapplication;

import ch.admin.bazg.prezius.application.adapter.out.jpa.ApplicationJpaRepository;
import ch.admin.bazg.prezius.application.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.application.adapter.out.jpa.DocumentStatusTrackerJpaRepository;
import ch.admin.bazg.prezius.application.application.ports.common.ApplicationAuthorizationServiceInput;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.application.domain.exception.EmployeeNotAuthorizedForApplicationCategoryException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationStatusHistoryGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTracker;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class GetApplicationForUserHandlerIT extends ITBase {

    private static final String BUSINESS_PARTNER_ID = "test-bp-id";
    private BusinessPartner businessPartner;

    private final GetApplicationForUserHandler handlerUnderTest;
    private final ApplicationJpaRepository applicationRepository;
    private final BusinessPartnerRepository businessPartnerRepository;
    private final DocumentStatusTrackerJpaRepository documentStatusTrackerRepository;

    @BeforeEach
    void setUp() {
        businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate(bp -> bp.id(BUSINESS_PARTNER_ID)));
    }

    @Test
    void whenActorTypeIsSystem_thenAccessDenied() {
        final var input = new ApplicationAuthorizationServiceInput(UUID.randomUUID(), ActorType.SYSTEM, null, null);
        assertThatThrownBy(() -> handlerUnderTest.get(input))
                .isInstanceOf(ApplicationNotFoundException.class);
    }

    @Test
    void whenEmployeeAllowedTypesContainsTypeAndStatusNotDraft_thenAccessGranted() {
        final var app = persistApplication(ApplicationStatus.SUBMITTED, LicenceType.ASSAYER_LICENCE);
        final var input = new ApplicationAuthorizationServiceInput(app.getId(), ActorType.EMPLOYEE_EMK, null, List.of(RegistrationType.LICENCE));
        final var output = handlerUnderTest.get(input);
        assertThat(output.application().getId()).isEqualTo(app.getId());
        assertThat(output.application().getBusinessPartner().getId()).isEqualTo(businessPartner.getId());
        assertThat(output.application().getBusinessPartner().getName()).isEqualTo(businessPartner.getName()); // Verify BP details are loaded
        assertThat(output.application().getApplicationStatusHistory()).hasSize(1); // Verify application status history is loaded
    }

    @Test
    void whenEmployeeAllowedTypesContainsLicenceType_thenAccessGrantedToLicenceApplications() {
        final var app = persistApplication(ApplicationStatus.SUBMITTED, LicenceType.ASSAYER_LICENCE);
        final var input = new ApplicationAuthorizationServiceInput(app.getId(), ActorType.EMPLOYEE_EMK, null, List.of(RegistrationType.LICENCE));
        final var output = handlerUnderTest.get(input);
        assertThat(output.application().getId()).isEqualTo(app.getId());
    }

    @Test
    void whenEmployeeAllowedTypesContainsMarkType_thenAccessGrantedToMarkApplications() {
        final var app = persistApplication(ApplicationStatus.SUBMITTED, MarkType.RESPONSIBILITY_MARK);
        final var input = new ApplicationAuthorizationServiceInput(app.getId(), ActorType.EMPLOYEE_EMK, null, List.of(RegistrationType.MARK));
        final var output = handlerUnderTest.get(input);
        assertThat(output.application().getId()).isEqualTo(app.getId());
    }

    @Test
    void whenEmployeeAllowedTypesContainsAgreementType_thenAccessGrantedToAgreementApplications() {
        final var app = persistApplication(ApplicationStatus.SUBMITTED, AgreementType.AGREEMENT_TYPE_ONE);
        final var input = new ApplicationAuthorizationServiceInput(app.getId(), ActorType.EMPLOYEE_EMK, null, List.of(RegistrationType.AGREEMENT));
        final var output = handlerUnderTest.get(input);
        assertThat(output.application().getId()).isEqualTo(app.getId());
    }

    @Test
    void whenEmployeeAllowedTypesDoesNotContainType_thenAccessDenied() {
        final var app = persistApplication(ApplicationStatus.SUBMITTED, LicenceType.ASSAYER_LICENCE);
        final var input = new ApplicationAuthorizationServiceInput(app.getId(), ActorType.EMPLOYEE_EMK, null, List.of(RegistrationType.MARK));
        assertThatThrownBy(() -> handlerUnderTest.get(input))
                .isInstanceOf(EmployeeNotAuthorizedForApplicationCategoryException.class);
    }

    @Test
    void whenEmployeeAllowedTypesContainsMultipleTypes_thenAccessGrantedToAnyMatchingApplication() {
        final var licenceApp = persistApplication(ApplicationStatus.SUBMITTED, LicenceType.ASSAYER_LICENCE);
        final var markApp = persistApplication(ApplicationStatus.SUBMITTED, MarkType.RESPONSIBILITY_MARK);
        final var allowedTypes = List.of(RegistrationType.LICENCE, RegistrationType.MARK);
        final var inputLicence = new ApplicationAuthorizationServiceInput(licenceApp.getId(), ActorType.EMPLOYEE_EMK, null, allowedTypes);
        final var inputMark = new ApplicationAuthorizationServiceInput(markApp.getId(), ActorType.EMPLOYEE_EMK, null, allowedTypes);
        assertThat(handlerUnderTest.get(inputLicence).application().getId()).isEqualTo(licenceApp.getId());
        assertThat(handlerUnderTest.get(inputMark).application().getId()).isEqualTo(markApp.getId());
    }

    @Test
    void whenBusinessPartnerAllowedBusinessPartnerIdMatches_thenAccessGranted() {
        final var app = persistApplication(ApplicationStatus.SUBMITTED, LicenceType.ASSAYER_LICENCE);
        final var input = new ApplicationAuthorizationServiceInput(app.getId(), ActorType.BUSINESS_PARTNER, BUSINESS_PARTNER_ID, null);
        final var output = handlerUnderTest.get(input);
        assertThat(output.application().getId()).isEqualTo(app.getId());
        assertThat(output.application().getApplicationStatusHistory()).hasSize(1); // Verify application status history is loaded
    }

    @Test
    void whenBusinessPartnerAllowedBusinessPartnerIdMatchesAndStatusIsDraft_thenAccessGranted() {
        final var app = persistApplication(ApplicationStatus.DRAFT, LicenceType.ASSAYER_LICENCE);
        final var input = new ApplicationAuthorizationServiceInput(app.getId(), ActorType.BUSINESS_PARTNER, BUSINESS_PARTNER_ID, null);
        final var output = handlerUnderTest.get(input);
        assertThat(output.application().getId()).isEqualTo(app.getId());
    }

    @Test
    void whenBusinessPartnerAllowedBusinessPartnerIdDoesNotMatch_thenAccessDenied() {
        final var app = persistApplication(ApplicationStatus.SUBMITTED, LicenceType.ASSAYER_LICENCE);
        final var input = new ApplicationAuthorizationServiceInput(app.getId(), ActorType.BUSINESS_PARTNER, "other-bp-id", null);
        assertThatThrownBy(() -> handlerUnderTest.get(input))
                .isInstanceOf(ApplicationNotOwnedByBusinessPartnerException.class);
    }

    @Test
    void whenBusinessPartnerAllowedBusinessPartnerIdIsNull_thenAccessDenied() {
        final var app = persistApplication(ApplicationStatus.SUBMITTED, LicenceType.ASSAYER_LICENCE);
        final var input = new ApplicationAuthorizationServiceInput(app.getId(), ActorType.BUSINESS_PARTNER, null, null);
        assertThatThrownBy(() -> handlerUnderTest.get(input))
                .isInstanceOf(ApplicationNotOwnedByBusinessPartnerException.class);
    }

    @Test
    void get_whenDocumentGateIsSubmission_thenRequiredDocumentsAreFilteredCorrectly() {
        final var app = persistApplication(ApplicationStatus.SUBMITTED, LicenceType.ASSAYER_LICENCE);
        final var submissionGateDocumentTracker = persistDocumentStatusTracker(app, DocumentGate.SUBMISSION);
        persistDocumentStatusTracker(app, DocumentGate.APPROVAL);

        final var input = new ApplicationAuthorizationServiceInput(app.getId(), ActorType.BUSINESS_PARTNER, BUSINESS_PARTNER_ID, null);
        final var output = handlerUnderTest.get(input);

        assertThat(output.requiredDocuments())
                .extracting(DocumentStatusTracker::getId)
                .containsOnly(submissionGateDocumentTracker.getId());
    }

    @Test
    void get_whenDocumentGateIsApproval_thenRequiredDocumentsAreFilteredCorrectly() {
        final var app = persistApplication(ApplicationStatus.FINAL_REWORK_REQUESTED, LicenceType.ASSAYER_LICENCE);
        persistDocumentStatusTracker(app, DocumentGate.SUBMISSION);
        final var approvalGateDocumentTracker = persistDocumentStatusTracker(app, DocumentGate.APPROVAL);

        final var input = new ApplicationAuthorizationServiceInput(app.getId(), ActorType.BUSINESS_PARTNER, BUSINESS_PARTNER_ID, null);
        final var output = handlerUnderTest.get(input);

        assertThat(output.requiredDocuments())
                .extracting(DocumentStatusTracker::getId)
                .containsOnly(approvalGateDocumentTracker.getId());
    }

    @Test
    void get_whenDocumentGateIsNull_thenRequiredDocumentsAreEmpty() {
        final var app = persistApplication(ApplicationStatus.APPROVED, LicenceType.ASSAYER_LICENCE);
        persistDocumentStatusTracker(app, DocumentGate.SUBMISSION);
        persistDocumentStatusTracker(app, DocumentGate.APPROVAL);

        final var input = new ApplicationAuthorizationServiceInput(app.getId(), ActorType.BUSINESS_PARTNER, BUSINESS_PARTNER_ID, null);
        final var output = handlerUnderTest.get(input);

        assertThat(output.requiredDocuments()).isEmpty();
    }

    @Test
    void whenInputFieldsAreNull_thenConstraintViolationException() {
        final var validId = UUID.randomUUID();
        assertThatThrownBy(() -> handlerUnderTest.get(new ApplicationAuthorizationServiceInput(null, ActorType.BUSINESS_PARTNER, BUSINESS_PARTNER_ID, null)))
                .isInstanceOf(ConstraintViolationException.class);
        assertThatThrownBy(() -> handlerUnderTest.get(new ApplicationAuthorizationServiceInput(validId, null, BUSINESS_PARTNER_ID, null)))
                .isInstanceOf(ConstraintViolationException.class);
    }

    // --- Helper methods ---
    private Application persistApplication(final ApplicationStatus status, final RegistrationDetailType type) {
        final Application app = ApplicationGenerator.generate(a ->
                                                                      a.status(status)
                                                                       .registrationDetailType(type)
                                                                       .applicationStatusHistory(List.of(ApplicationStatusHistoryGenerator.generate()))
                                                                       .businessPartner(businessPartner)
                                                             );
        return storageHelper.store(app);
    }

    private DocumentStatusTracker persistDocumentStatusTracker(final Application app, final DocumentGate documentGate) {
        final DocumentStatusTracker tracker = DocumentStatusTracker.createNew(app, DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, documentGate);
        return documentStatusTrackerRepository.save(tracker);
    }
}
