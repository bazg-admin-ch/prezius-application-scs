package ch.admin.bazg.prezius.application.domain.persisted;

import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationFlowType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.BusinessActivityType;
import ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate;
import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import lombok.Cleanup;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ApplicationTest {

    @Test
    void createNewRegistration_whenCalled_thenCreateInstanceWithNewRegistrationType() {
        final Instant fixedInstantNow = Instant.parse("2025-01-01T12:00:00Z");
        @Cleanup
        final MockedStatic<Instant> mockedStatic = Mockito.mockStatic(Instant.class, Mockito.CALLS_REAL_METHODS);
        mockedStatic.when(Instant::now).thenReturn(fixedInstantNow);
        final RegistrationDetailType detailType = LicenceType.MELTERS_LICENCE;
        final BusinessPartner businessPartner = BusinessPartnerGenerator.generate();
        final MarkImageSourceType markImageSourceType = MarkImageSourceType.FROM_EXISTING_REGISTRATION;
        final String businessActivity = "Juwelier";
        final UUID requiredRegistrationId = UUID.randomUUID();
        final RegistrationReference registrationReference = RegistrationReferenceGenerator.generate();

        final var created = Application.createNewRegistration(detailType, businessPartner, registrationReference, markImageSourceType, businessActivity, null, requiredRegistrationId);

        assertThat(created.getId()).isNotNull();
        assertThat(created.getRegistrationDetailType()).isEqualTo(detailType);
        assertThat(created.getStatus()).isEqualTo(ApplicationStatus.DRAFT);
        assertThat(created.getBusinessId()).isNotNull().matches("\\d{6}-PMAP-00-\\d{6}");
        assertThat(created.getCreatedAt()).isEqualTo(fixedInstantNow);
        assertThat(created.getModifiedAt()).isEqualTo(fixedInstantNow);
        assertThat(created.getBusinessPartner()).isEqualTo(businessPartner);
        assertThat(created.getMarkImageSourceRegistration()).isEqualTo(registrationReference);
        assertThat(created.getMarkImageSourceType()).isEqualTo(markImageSourceType);
        assertThat(created.getBusinessActivity()).isEqualTo(businessActivity);
        assertThat(created.getRequiredRegistrationId()).isEqualTo(requiredRegistrationId);
        assertThat(created.getApplicationType()).isEqualTo(ApplicationType.NEW_REGISTRATION);
        assertThat(created.getApplicationFlowType()).isEqualTo(ApplicationFlowType.FULL);
        assertThat(created.getSubjectRegistrationId()).isNull();
    }

    @Test
    void givenResponsibilityMark_whenCreateNewRegistration_thenInitializeSubmissionAndApprovalDocumentTypes() {
        final var application = Application.createNewRegistration(MarkType.RESPONSIBILITY_MARK, BusinessPartnerGenerator.generate(), null, MarkImageSourceType.UPLOAD, "Juwelier", null, null);

        assertThat(application.getRequiredDocumentTypes(DocumentGate.SUBMISSION))
                .containsExactlyInAnyOrder(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentType.MARK_IMAGE);
        assertThat(application.getRequiredDocumentTypes(DocumentGate.APPROVAL))
                .containsExactly(DocumentType.PHYSICAL_MARK_IMAGE);
    }

    @Test
    void givenMarkImageFromExistingRegistration_whenCreateNewRegistration_thenRequirePhysicalMarkImageButNoMarkImage() {
        final var application = Application.createNewRegistration(LicenceType.INDIVIDUAL_MELTERS_LICENCE, BusinessPartnerGenerator.generate(),
                                                                  RegistrationReferenceGenerator.generate(), MarkImageSourceType.FROM_EXISTING_REGISTRATION, "Juwelier", null, null);

        assertThat(application.getRequiredDocumentTypes(DocumentGate.SUBMISSION)).containsExactly(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER);
        assertThat(application.getRequiredDocumentTypes(DocumentGate.APPROVAL)).containsExactly(DocumentType.PHYSICAL_MARK_IMAGE);
    }

    @Test
    void createRenewal_whenCalled_thenCreateInstanceWithRenewalType() {
        final RegistrationDetailType detailType = LicenceType.MELTERS_LICENCE;
        final BusinessPartner businessPartner = BusinessPartnerGenerator.generate();
        final String businessActivity = "Juwelier";
        final UUID subjectRegistrationId = UUID.randomUUID();

        final var created = Application.createRenewal(detailType, businessPartner, businessActivity, null, subjectRegistrationId);

        assertThat(created.getId()).isNotNull();
        assertThat(created.getRegistrationDetailType()).isEqualTo(detailType);
        assertThat(created.getStatus()).isEqualTo(ApplicationStatus.DRAFT);
        assertThat(created.getBusinessId()).isNotNull().matches("\\d{6}-PMAP-00-\\d{6}");
        assertThat(created.getBusinessPartner()).isEqualTo(businessPartner);
        assertThat(created.getBusinessActivity()).isEqualTo(businessActivity);
        assertThat(created.getApplicationType()).isEqualTo(ApplicationType.RENEWAL);
        assertThat(created.getApplicationFlowType()).isEqualTo(ApplicationFlowType.SHORT);
        assertThat(created.getSubjectRegistrationId()).isEqualTo(subjectRegistrationId);
        assertThat(created.getMarkImageSourceRegistration()).isNull();
        assertThat(created.getMarkImageSourceType()).isNull();
        assertThat(created.getRequiredRegistrationId()).isNull();
    }

    @Test
    void createDeletion_whenCalled_thenCreateInstanceWithDeletionTypeAndNullBusinessActivity() {
        final RegistrationDetailType detailType = LicenceType.MELTERS_LICENCE;
        final BusinessPartner businessPartner = BusinessPartnerGenerator.generate();
        final UUID subjectRegistrationId = UUID.randomUUID();

        final var created = Application.createDeletion(detailType, businessPartner, subjectRegistrationId);

        assertThat(created.getStatus()).isEqualTo(ApplicationStatus.DRAFT);
        assertThat(created.getApplicationType()).isEqualTo(ApplicationType.DELETION);
        assertThat(created.getApplicationFlowType()).isEqualTo(ApplicationFlowType.DELETION);
        assertThat(created.getSubjectRegistrationId()).isEqualTo(subjectRegistrationId);
        assertThat(created.getBusinessActivity()).isNull();
    }

    @Test
    void builder_whenApplicationTypeAndRegistrationDetailTypeAreSet_thenClassifyApplicationFlowType() {
        final var created = Application.builder()
                .applicationType(ApplicationType.NEW_REGISTRATION)
                .registrationDetailType(LicenceType.PURCHASE_REGISTRATION)
                .build();

        assertThat(created.getApplicationFlowType()).isEqualTo(ApplicationFlowType.SHORT);
    }

    @Test
    void markPaid_whenCalled_thenSetPaidAt() {
        final var application = ApplicationGenerator.generate();
        final var paidAt = Instant.parse("2025-01-01T12:00:00Z");

        application.markPaid(paidAt);

        assertThat(application.getPaidAt()).isEqualTo(paidAt);
    }

    @ParameterizedTest
    @EnumSource(AuditStatus.class)
    void givenAuditStatus_whenAuditMarkedCompletedTwice_thenOnlyAuditStatusAndCompletionTimeChange(final AuditStatus auditStatus) {
        final Instant paidAt = Instant.parse("2026-01-01T12:00:00Z");
        final var application = ApplicationGenerator.generate(a -> a
                .auditStatus(auditStatus)
                .status(ApplicationStatus.AWAITING_PAYMENT)
                .paidAt(paidAt));
        final var previousState = application.toBuilder().build();
        final UUID applicationId = application.getId();

        application.markAuditCompleted(Instant.parse("2026-01-02T08:30:00Z"));
        application.markAuditCompleted(Instant.parse("2026-01-03T08:30:00Z"));

        assertThat(application.getAuditStatus()).isEqualTo(AuditStatus.COMPLETED);
        assertThat(application.getId()).isEqualTo(applicationId);
        assertThat(application).usingRecursiveComparison().ignoringFields("id", "auditStatus", "auditCompletedAt").isEqualTo(previousState);
    }

    @ParameterizedTest
    @EnumSource(value = AuditStatus.class, names = "COMPLETED", mode = EnumSource.Mode.EXCLUDE)
    void givenAuditNotCompleted_whenAuditMarkedCompletedTwice_thenFirstCompletionTimeIsKept(final AuditStatus auditStatus) {
        final Instant firstCompletion = Instant.parse("2026-01-02T08:30:00Z");
        final var application = ApplicationGenerator.generate(a -> a.auditStatus(auditStatus));

        application.markAuditCompleted(firstCompletion);
        application.markAuditCompleted(firstCompletion.plusSeconds(60));

        assertThat(application.getAuditCompletedAt()).isEqualTo(firstCompletion);
    }

    @Test
    void givenAuditAlreadyCompleted_whenAuditMarkedCompleted_thenCompletionTimeIsNotSet() {
        final var application = ApplicationGenerator.generate(a -> a.auditStatus(AuditStatus.COMPLETED));

        application.markAuditCompleted(Instant.parse("2026-01-02T08:30:00Z"));

        assertThat(application.getAuditCompletedAt()).isNull();
    }

    @Test
    void isPaid_whenPaidAtIsSet_thenReturnTrue() {
        final var application = ApplicationGenerator.generate(a -> a.paidAt(Instant.parse("2025-01-01T12:00:00Z")));
        assertThat(application.isPaid()).isTrue();
    }

    @Test
    void isPaid_whenPaidAtIsNull_thenReturnFalse() {
        final var application = ApplicationGenerator.generate(a -> a.paidAt(null));
        assertThat(application.isPaid()).isFalse();
    }

    @Test
    void changeStatus_whenCalled_setsStatus() {
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.DRAFT));

        application.changeStatus(ApplicationStatus.APPROVED);

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.APPROVED);
    }

    @Test
    void linkToCreatedRegistration_whenCalled_setsSubjectRegistrationId() {
        final var application = ApplicationGenerator.generate(a -> a.subjectRegistrationId(null));
        final var registrationId = UUID.randomUUID();

        application.linkToCreatedRegistration(registrationId);

        assertThat(application.getSubjectRegistrationId()).isEqualTo(registrationId);
    }

    @Test
    void changeDraftDetails_whenCalled_thenUpdateFields() {
        final var application = ApplicationGenerator.generate(a -> a
                .markImageSourceType(MarkImageSourceType.UPLOAD)
                .businessActivity("OldActivity"));
        final var newRegistrationReference = RegistrationReferenceGenerator.generate();

        application.changeDraftDetails(newRegistrationReference, MarkImageSourceType.FROM_EXISTING_REGISTRATION, "NewActivity", null);

        assertThat(application.getMarkImageSourceRegistration().getBusinessId()).isEqualTo(newRegistrationReference.getBusinessId());
        assertThat(application.getMarkImageSourceType()).isEqualTo(MarkImageSourceType.FROM_EXISTING_REGISTRATION);
        assertThat(application.getBusinessActivity()).isEqualTo("NewActivity");
        assertThat(application.getBusinessActivityTypes()).isNull();
    }

    @Test
    void changeDraftDetails_whenCalledWithBusinessActivityTypes_thenStoreJoined() {
        final var application = ApplicationGenerator.generate(a -> a
                .markImageSourceType(MarkImageSourceType.UPLOAD)
                .businessActivity("OldActivity"));
        final var newRegistrationReference = RegistrationReferenceGenerator.generate();

        application.changeDraftDetails(newRegistrationReference, MarkImageSourceType.FROM_EXISTING_REGISTRATION, null, List.of(BusinessActivityType.FACTORY, BusinessActivityType.WORKSHOP));

        assertThat(application.getBusinessActivityTypes()).containsExactly(BusinessActivityType.FACTORY, BusinessActivityType.WORKSHOP);
    }

    @Test
    void changeDraftDetails_whenSwitchingToExistingRegistration_thenRemoveOnlyMarkImageTracker() {
        final var application = ApplicationGenerator.generate(a -> a
                .registrationDetailType(LicenceType.INDIVIDUAL_MELTERS_LICENCE)
                .markImageSourceType(MarkImageSourceType.UPLOAD));
        application.changeDraftDetails(null, MarkImageSourceType.UPLOAD, "Activity", null);

        application.changeDraftDetails(RegistrationReferenceGenerator.generate(), MarkImageSourceType.FROM_EXISTING_REGISTRATION, "Activity", null);

        assertThat(application.getDocumentStatusTrackers())
                .extracting(DocumentStatusTracker::getDocumentType)
                .containsExactlyInAnyOrder(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentType.PHYSICAL_MARK_IMAGE);
    }

    @Test
    void changeDraftDetails_whenSwitchingToUpload_thenAddMarkImageTrackers() {
        final var application = ApplicationGenerator.generate(a -> a
                .registrationDetailType(MarkType.RESPONSIBILITY_MARK)
                .markImageSourceType(MarkImageSourceType.FROM_EXISTING_REGISTRATION));
        application.changeDraftDetails(RegistrationReferenceGenerator.generate(), MarkImageSourceType.FROM_EXISTING_REGISTRATION, "Activity", null);

        application.changeDraftDetails(null, MarkImageSourceType.UPLOAD, "Activity", null);

        assertThat(application.getDocumentStatusTrackers())
                .extracting(DocumentStatusTracker::getDocumentType)
                .containsExactlyInAnyOrder(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentType.MARK_IMAGE, DocumentType.PHYSICAL_MARK_IMAGE);
    }

    @Test
    void changeDraftDetails_whenTrackersAlreadyUpToDate_thenKeepExistingTrackers() {
        final var application = ApplicationGenerator.generate(a -> a.registrationDetailType(MarkType.RESPONSIBILITY_MARK));
        application.changeDraftDetails(null, MarkImageSourceType.UPLOAD, "Activity", null);
        final var uploadedTracker = application.getDocumentStatusTrackers().stream()
                .filter(tracker -> tracker.getDocumentType() == DocumentType.MARK_IMAGE)
                .findFirst().orElseThrow();
        uploadedTracker.trackNewUpload(UUID.randomUUID());

        application.changeDraftDetails(null, MarkImageSourceType.UPLOAD, "Other", null);

        assertThat(application.getDocumentStatusTrackers()).hasSize(3).contains(uploadedTracker);
        assertThat(uploadedTracker.isFulfilled()).isTrue();
    }
}
