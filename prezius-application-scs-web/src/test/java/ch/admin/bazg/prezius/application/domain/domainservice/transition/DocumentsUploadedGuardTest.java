package ch.admin.bazg.prezius.application.domain.domainservice.transition;

import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTrackerGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import org.junit.jupiter.api.Test;

import java.util.List;

import static ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate.APPROVAL;
import static ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate.SUBMISSION;
import static org.assertj.core.api.Assertions.assertThat;

class DocumentsUploadedGuardTest {

    private final DocumentsUploadedGuard guardUnderTest = new DocumentsUploadedGuard();

    @Test
    void whenDocumentGateIsSubmissionAndRequiredDocumentsAreFulfilled_thenReturnAllowed() {
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.DRAFT));
        final var documentStatusTracker = DocumentStatusTrackerGenerator.generate(application, d -> d.requiredVersion(1).uploadedVersion(1));
        application.getDocumentStatusTrackers().add(documentStatusTracker);

        final var result = guardUnderTest.determineDecision(application, null);

        assertThat(result.isAllowed()).isTrue();
        assertThat(result.violatedReasonType()).isNull();
        assertThat(result.missingDocuments()).isEmpty();
    }

    @Test
    void whenDocumentGateIsSubmissionAndApprovalDocumentsAreNotFulfilled_thenIgnoreApprovalDocumentsAndReturnAllowed() {
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.DRAFT));
        final var documentSubmissionFulfilled = DocumentStatusTrackerGenerator.generate(application, d -> d.documentGate(SUBMISSION).requiredVersion(1).uploadedVersion(1));
        final var documentApprovalNotFulfilled = DocumentStatusTrackerGenerator.generate(application, d -> d.documentGate(APPROVAL).requiredVersion(1).uploadedVersion(0));
        application.getDocumentStatusTrackers().add(documentSubmissionFulfilled);
        application.getDocumentStatusTrackers().add(documentApprovalNotFulfilled);

        final var result = guardUnderTest.determineDecision(application, null);

        assertThat(result.isAllowed()).isTrue();
        assertThat(result.violatedReasonType()).isNull();
        assertThat(result.missingDocuments()).isEmpty();
    }

    @Test
    void whenDocumentGateIsSubmissionAndRequiredDocumentsAreNotFulfilled_thenReturnNotAllowed() {
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.DRAFT));
        final var documentSubmissionNotFulfilled = DocumentStatusTrackerGenerator.generate(application, d -> d.documentGate(SUBMISSION).requiredVersion(1).uploadedVersion(0));
        application.getDocumentStatusTrackers().add(documentSubmissionNotFulfilled);

        final var result = guardUnderTest.determineDecision(application, null);

        assertThat(result.isAllowed()).isFalse();
        assertThat(result.violatedReasonType()).isEqualTo(TransitionGuard.ViolatedReasonType.MISSING_DOCUMENTS);
        assertThat(result.missingDocuments()).isEqualTo(List.of(documentSubmissionNotFulfilled.getDocumentType()));
    }

    @Test
    void whenDocumentGateIsApprovalAndRequiredDocumentsAreUploaded_thenReturnAllowed() {
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.AWAITING_CUSTOMER_ACTION));
        final var documentStatusTracker = DocumentStatusTrackerGenerator.generate(application, d -> d.documentGate(APPROVAL).requiredVersion(1).uploadedVersion(1));
        application.getDocumentStatusTrackers().add(documentStatusTracker);

        final var result = guardUnderTest.determineDecision(application, null);

        assertThat(result.isAllowed()).isTrue();
        assertThat(result.violatedReasonType()).isNull();
        assertThat(result.missingDocuments()).isEmpty();
    }

    @Test
    void whenDocumentGateIsApprovalAndRequiredApprovalDocumentsAreNotFulfilled_thenReturnNotAllowed() {
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.AWAITING_CUSTOMER_ACTION));
        final var documentStatusTracker = DocumentStatusTrackerGenerator.generate(application, d -> d.documentGate(APPROVAL).requiredVersion(1).uploadedVersion(0));
        application.getDocumentStatusTrackers().add(documentStatusTracker);

        final var result = guardUnderTest.determineDecision(application, null);

        assertThat(result.isAllowed()).isFalse();
        assertThat(result.violatedReasonType()).isEqualTo(TransitionGuard.ViolatedReasonType.MISSING_DOCUMENTS);
        assertThat(result.missingDocuments()).isEqualTo(List.of(documentStatusTracker.getDocumentType()));
    }

    @Test
    void whenDocumentGateIsApprovalAndRequiredSubmissionDocumentsAreNotFulfilled_thenReturnNotAllowed() {
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.AWAITING_CUSTOMER_ACTION));
        final var documentStatusTracker = DocumentStatusTrackerGenerator.generate(application, d -> d.documentGate(SUBMISSION).requiredVersion(1).uploadedVersion(0));
        application.getDocumentStatusTrackers().add(documentStatusTracker);

        final var result = guardUnderTest.determineDecision(application, null);

        assertThat(result.isAllowed()).isFalse();
        assertThat(result.violatedReasonType()).isEqualTo(TransitionGuard.ViolatedReasonType.MISSING_DOCUMENTS);
        assertThat(result.missingDocuments()).isEqualTo(List.of(documentStatusTracker.getDocumentType()));
    }

}