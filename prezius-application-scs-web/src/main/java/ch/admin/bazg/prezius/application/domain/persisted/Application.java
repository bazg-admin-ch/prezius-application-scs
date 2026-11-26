package ch.admin.bazg.prezius.application.domain.persisted;

import ch.admin.bazg.prezius.application.domain.domainservice.BusinessIdGenerator;
import ch.admin.bazg.prezius.application.domain.domainservice.ApplicationFlowTypeClassifier;
import ch.admin.bazg.prezius.application.domain.domainservice.AuditStatusClassifier;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationFlowType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.BusinessActivityType;
import ch.admin.bazg.prezius.application.domain.domainservice.documents.RequiredDocumentsRegistry;
import ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate;
import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Embedded;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Entity
@AllArgsConstructor(access = AccessLevel.PROTECTED) // For JPA
@NoArgsConstructor(access = AccessLevel.PROTECTED) // For JPA
@Getter
@Builder(toBuilder = true)
public class Application {

    @Id
    private final UUID id = UUID.randomUUID();

    private RegistrationDetailType registrationDetailType;

    @Enumerated(EnumType.STRING)
    private ApplicationStatus status;

    @Column(nullable = false, unique = true)
    private String businessId;

    @Column(nullable = true)
    private String invoiceDocumentLink;

    private Instant createdAt;

    @UpdateTimestamp
    private Instant modifiedAt;

    private Instant paidAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "business_partner_id")
    @Setter(AccessLevel.PACKAGE)
    protected BusinessPartner businessPartner;

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<DocumentStatusTracker> documentStatusTrackers = new HashSet<>();

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    @OrderBy("changedAt ASC")
    @Setter(AccessLevel.PACKAGE)
    private List<ApplicationStatusHistory> applicationStatusHistory = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mark_image_source_registration_id")
    private RegistrationReference markImageSourceRegistration;

    @Column
    private UUID requiredRegistrationId;

    @Enumerated(EnumType.STRING)
    private MarkImageSourceType markImageSourceType;

    @Column
    private String businessActivity;

    @Convert(converter = BusinessActivityTypeListConverter.class)
    @Column
    private List<BusinessActivityType> businessActivityTypes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ApplicationType applicationType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ApplicationFlowType applicationFlowType;

    @Column
    private UUID subjectRegistrationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private AuditStatus auditStatus = AuditStatus.NOT_NEEDED;

    private Instant auditCompletedAt;

    @Embedded
    private MarkAttributes markAttributes;

    public static Application createNewRegistration(final RegistrationDetailType registrationDetailType, final BusinessPartner businessPartner,
                                                    final RegistrationReference markImageSourceRegistration,
                                                    final MarkImageSourceType markImageSourceType, final String businessActivity,
                                                    final List<BusinessActivityType> businessActivityTypes,
                                                    final UUID requiredRegistrationId) {
        final Instant now = Instant.now();
        return new Application(
                registrationDetailType,
                ApplicationStatus.DRAFT,
                BusinessIdGenerator.generate(now),
                null,
                now,
                now,
                null,
                businessPartner,
                new HashSet<>(),
                new ArrayList<>(),
                markImageSourceRegistration,
                requiredRegistrationId,
                markImageSourceType,
                businessActivity,
                businessActivityTypes,
                ApplicationType.NEW_REGISTRATION,
                ApplicationFlowTypeClassifier.classify(ApplicationType.NEW_REGISTRATION, registrationDetailType),
                null,
                AuditStatusClassifier.classify(ApplicationType.NEW_REGISTRATION, registrationDetailType),
                null,
                null
        ).withRequiredDocumentTrackers();
    }

    public static Application createRenewal(final RegistrationDetailType registrationDetailType, final BusinessPartner businessPartner,
                                            final String businessActivity, final List<BusinessActivityType> businessActivityTypes,
                                            final UUID subjectRegistrationId) {
        final Instant now = Instant.now();
        return new Application(
                registrationDetailType,
                ApplicationStatus.DRAFT,
                BusinessIdGenerator.generate(now),
                null,
                now,
                now,
                null,
                businessPartner,
                new HashSet<>(),
                new ArrayList<>(),
                null,
                null,
                null,
                businessActivity,
                businessActivityTypes,
                ApplicationType.RENEWAL,
                ApplicationFlowTypeClassifier.classify(ApplicationType.RENEWAL, registrationDetailType),
                subjectRegistrationId,
                AuditStatusClassifier.classify(ApplicationType.RENEWAL, registrationDetailType),
                null,
                null
        ).withRequiredDocumentTrackers();
    }

    public static Application createDeletion(final RegistrationDetailType registrationDetailType, final BusinessPartner businessPartner,
                                             final UUID subjectRegistrationId) {
        final Instant now = Instant.now();
        return new Application(
                registrationDetailType,
                ApplicationStatus.DRAFT,
                BusinessIdGenerator.generate(now),
                null,
                now,
                now,
                null,
                businessPartner,
                new HashSet<>(),
                new ArrayList<>(),
                null,
                null,
                null,
                null,
                null,
                ApplicationType.DELETION,
                ApplicationFlowTypeClassifier.classify(ApplicationType.DELETION, registrationDetailType),
                subjectRegistrationId,
                AuditStatus.NOT_NEEDED,
                null,
                null
        ).withRequiredDocumentTrackers();
    }

    public void markPaid(final Instant paidAt) {
        this.paidAt = paidAt;
    }

    public boolean isPaid() {
        return paidAt != null;
    }

    public void markAuditCompleted(final Instant completedAt) {
        if (this.auditStatus != AuditStatus.COMPLETED) {
            this.auditStatus = AuditStatus.COMPLETED;
            this.auditCompletedAt = completedAt;
        }
    }

    public void changeStatus(final ApplicationStatus newStatus) {
        this.status = newStatus;
    }

    public void captureMarkAttributes(final MarkAttributes attributes) {
        this.markAttributes = attributes;
    }

    public void updateInvoiceDocumentLink(final String invoiceDocumentLink) {
        this.invoiceDocumentLink = invoiceDocumentLink;
    }

    public void linkToCreatedRegistration(final UUID subjectRegistrationId) {
        this.subjectRegistrationId = subjectRegistrationId;
    }

    public void changeDraftDetails(final RegistrationReference markImageSourceRegistration,
                                   final MarkImageSourceType markImageSourceType,
                                   final String businessActivity,
                                   final List<BusinessActivityType> businessActivityTypes) {
        this.markImageSourceRegistration = markImageSourceRegistration;
        this.markImageSourceType = markImageSourceType;
        this.businessActivity = businessActivity;
        this.businessActivityTypes = businessActivityTypes;
        synchronizeRequiredDocumentTrackers();
    }

    public boolean isMarkImageFromExistingRegistration() {
        return markImageSourceType == MarkImageSourceType.FROM_EXISTING_REGISTRATION && markImageSourceRegistration != null;
    }

    public Set<DocumentType> getRequiredDocumentTypes(final DocumentGate documentGate) {
        return documentStatusTrackers.stream()
                                     .filter(tracker -> tracker.getDocumentGate() == documentGate)
                                     .map(DocumentStatusTracker::getDocumentType)
                                     .collect(Collectors.toSet());
    }

    private Application withRequiredDocumentTrackers() {
        synchronizeRequiredDocumentTrackers();
        return this;
    }

    private void synchronizeRequiredDocumentTrackers() {
        final var required = RequiredDocumentsRegistry.resolve(applicationType, registrationDetailType, isMarkImageFromExistingRegistration());
        final var requiredTypes = required.stream().map(RequiredDocumentsRegistry.RequiredDocument::documentType).collect(Collectors.toSet());
        documentStatusTrackers.removeIf(tracker -> !requiredTypes.contains(tracker.getDocumentType()));
        final var existingTypes = documentStatusTrackers.stream().map(DocumentStatusTracker::getDocumentType).collect(Collectors.toSet());
        required.stream()
                .filter(document -> !existingTypes.contains(document.documentType()))
                .forEach(document -> documentStatusTrackers.add(DocumentStatusTracker.createNew(this, document.documentType(), document.documentGate())));
    }

    public static class ApplicationBuilder {

        public ApplicationBuilder applicationType(final ApplicationType applicationType) {
            this.applicationType = applicationType;
            updateApplicationFlowType();
            return this;
        }

        public ApplicationBuilder registrationDetailType(final RegistrationDetailType registrationDetailType) {
            this.registrationDetailType = registrationDetailType;
            updateApplicationFlowType();
            return this;
        }

        private void updateApplicationFlowType() {
            if (applicationType != null && registrationDetailType != null) {
                applicationFlowType = ApplicationFlowTypeClassifier.classify(applicationType, registrationDetailType);
            }
        }
    }

}
