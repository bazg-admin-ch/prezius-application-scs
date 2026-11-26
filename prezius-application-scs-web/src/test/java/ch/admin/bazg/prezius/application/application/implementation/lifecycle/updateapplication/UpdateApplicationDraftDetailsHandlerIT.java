package ch.admin.bazg.prezius.application.application.implementation.lifecycle.updateapplication;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.UpdateApplicationDraftDetailsUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.application.domain.exception.RegistrationReferenceNotFoundException;
import ch.admin.bazg.prezius.common.exceptions.PreziusValidationException;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTracker;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;
import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class UpdateApplicationDraftDetailsHandlerIT extends ITBase {

    private final UpdateApplicationDraftDetailsHandler handlerUnderTest;

    @MockitoBean
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Test
    void given_markImageSourceChangedToExistingRegistration_when_updateDraftDetails_then_publishDraftRequiredDocumentsChangedEvent() {
        final var existingBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var existingRegistrationReference = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r.businessPartner(existingBusinessPartner)));
        final var existingApplication = storageHelper.store(ApplicationGenerator.generate(application -> application
                .registrationDetailType(MarkType.INDIVIDUAL_MELTERS_MARK)
                .businessPartner(existingBusinessPartner)
                .status(ApplicationStatus.DRAFT)
                .markImageSourceType(MarkImageSourceType.UPLOAD)));
        documentStatusTrackerJpaRepository.save(DocumentStatusTracker.createNew(existingApplication, DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION));
        documentStatusTrackerJpaRepository.save(DocumentStatusTracker.createNew(existingApplication, DocumentType.MARK_IMAGE, DocumentGate.SUBMISSION));
        documentStatusTrackerJpaRepository.save(DocumentStatusTracker.createNew(existingApplication, DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL));

        handlerUnderTest.process(new UpdateApplicationDraftDetailsUseCase.Input(
                existingApplication.getId(),
                existingBusinessPartner.getId(),
                existingRegistrationReference.getRegistrationId(),
                MarkImageSourceType.FROM_EXISTING_REGISTRATION,
                "NewActivity",
                null
        ));

        verify(publishTransactionalEventsPort).publishDraftApplicationRequiredDocumentsChangedEvent(any(Application.class));
    }

    @Test
    void given_requiredDocumentsUnchanged_when_updateDraftDetails_then_doNotPublishDraftRequiredDocumentsChangedEvent() {
        final var existingBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var existingApplication = storageHelper.store(ApplicationGenerator.generate(application -> application
                .registrationDetailType(MarkType.INDIVIDUAL_MELTERS_MARK)
                .businessPartner(existingBusinessPartner)
                .status(ApplicationStatus.DRAFT)
                .markImageSourceType(MarkImageSourceType.UPLOAD)));
        documentStatusTrackerJpaRepository.save(DocumentStatusTracker.createNew(existingApplication, DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION));
        documentStatusTrackerJpaRepository.save(DocumentStatusTracker.createNew(existingApplication, DocumentType.MARK_IMAGE, DocumentGate.SUBMISSION));
        documentStatusTrackerJpaRepository.save(DocumentStatusTracker.createNew(existingApplication, DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL));

        handlerUnderTest.process(new UpdateApplicationDraftDetailsUseCase.Input(
                existingApplication.getId(),
                existingBusinessPartner.getId(),
                null,
                MarkImageSourceType.UPLOAD,
                "NewActivity",
                null
        ));

        verify(publishTransactionalEventsPort, never()).publishDraftApplicationRequiredDocumentsChangedEvent(any(Application.class));
    }

    @Test
    void given_draftApplicationWithValidBp_when_updateDraftDetails_then_fieldsAreUpdated() {
        final var existingBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var existingRegistrationReference = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r.businessPartner(existingBusinessPartner)));
        final var existingApplication = storageHelper.store(ApplicationGenerator.generate(application -> application
                .registrationDetailType(MarkType.INDIVIDUAL_MELTERS_MARK)
                .businessPartner(existingBusinessPartner)
                .status(ApplicationStatus.DRAFT)
                .businessActivity("OldActivity")
                .markImageSourceType(MarkImageSourceType.UPLOAD)));

        handlerUnderTest.process(new UpdateApplicationDraftDetailsUseCase.Input(
                existingApplication.getId(),
                existingBusinessPartner.getId(),
                existingRegistrationReference.getRegistrationId(),
                MarkImageSourceType.FROM_EXISTING_REGISTRATION,
                "NewActivity",
                null
        ));

        final var updatedApplication = applicationRepository.findById(existingApplication.getId()).orElseThrow();
        assertThat(updatedApplication.getBusinessActivity()).isEqualTo("NewActivity");
        assertThat(updatedApplication.getMarkImageSourceType()).isEqualTo(MarkImageSourceType.FROM_EXISTING_REGISTRATION);
        assertThat(updatedApplication.getMarkImageSourceRegistration().getRegistrationId()).isEqualTo(existingRegistrationReference.getRegistrationId());
    }

    @Test
    void given_markImageTrackers_when_switchToExistingRegistration_then_onlyMarkImageTrackerIsRemoved() {
        final var existingBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var existingRegistrationReference = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r.businessPartner(existingBusinessPartner)));
        final var existingApplication = storageHelper.store(ApplicationGenerator.generate(application -> application
                .registrationDetailType(MarkType.INDIVIDUAL_MELTERS_MARK)
                .businessPartner(existingBusinessPartner)
                .status(ApplicationStatus.DRAFT)
                .markImageSourceType(MarkImageSourceType.UPLOAD)));
        documentStatusTrackerJpaRepository.save(DocumentStatusTracker.createNew(existingApplication, DocumentType.MARK_IMAGE, DocumentGate.SUBMISSION));
        documentStatusTrackerJpaRepository.save(DocumentStatusTracker.createNew(existingApplication, DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION));
        documentStatusTrackerJpaRepository.save(DocumentStatusTracker.createNew(existingApplication, DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL));

        handlerUnderTest.process(new UpdateApplicationDraftDetailsUseCase.Input(
                existingApplication.getId(),
                existingBusinessPartner.getId(),
                existingRegistrationReference.getRegistrationId(),
                MarkImageSourceType.FROM_EXISTING_REGISTRATION,
                "NewActivity",
                null
        ));

        assertThat(documentStatusTrackerJpaRepository.findByApplicationIdAndDocumentType(existingApplication.getId(), DocumentType.MARK_IMAGE)).isEmpty();
        assertThat(documentStatusTrackerJpaRepository.findByApplicationIdAndDocumentType(existingApplication.getId(), DocumentType.PHYSICAL_MARK_IMAGE)).isPresent();
        assertThat(documentStatusTrackerJpaRepository.findByApplicationIdAndDocumentType(existingApplication.getId(), DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER)).isPresent();
    }

    @Test
    void given_noMarkImageTrackers_when_switchToUpload_then_markImageTrackersAreAdded() {
        final var existingBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var existingApplication = storageHelper.store(ApplicationGenerator.generate(application -> application
                .registrationDetailType(MarkType.INDIVIDUAL_MELTERS_MARK)
                .businessPartner(existingBusinessPartner)
                .status(ApplicationStatus.DRAFT)));

        handlerUnderTest.process(new UpdateApplicationDraftDetailsUseCase.Input(
                existingApplication.getId(),
                existingBusinessPartner.getId(),
                null,
                MarkImageSourceType.UPLOAD,
                "NewActivity",
                null
        ));

        assertThat(documentStatusTrackerJpaRepository.findAll())
                .filteredOn(tracker -> tracker.getApplication().getId().equals(existingApplication.getId()))
                .extracting(DocumentStatusTracker::getDocumentType)
                .containsExactlyInAnyOrder(DocumentType.MARK_IMAGE, DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentType.PHYSICAL_MARK_IMAGE);
    }

    @Test
    void given_draftApplicationWithNullMarkImageSource_when_updateDraftDetails_then_fieldsAreUpdatedWithNull() {
        final var existingBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var existingApplication = storageHelper.store(ApplicationGenerator.generate(application -> application
                .registrationDetailType(AgreementType.AGREEMENT_TYPE_ONE)
                .businessPartner(existingBusinessPartner)
                .status(ApplicationStatus.DRAFT)));

        handlerUnderTest.process(new UpdateApplicationDraftDetailsUseCase.Input(
                existingApplication.getId(),
                existingBusinessPartner.getId(),
                null,
                null,
                "NewActivity",
                null
        ));

        final var updatedApplication = applicationRepository.findById(existingApplication.getId()).orElseThrow();
        assertThat(updatedApplication.getBusinessActivity()).isEqualTo("NewActivity");
        assertThat(updatedApplication.getMarkImageSourceRegistration()).isNull();
        assertThat(updatedApplication.getMarkImageSourceType()).isNull();
    }

    @Test
    void given_nonExistentApplication_when_updateDraftDetails_then_throwApplicationNotFoundException() {
        final var existingBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var nonExistentApplicationId = UUID.randomUUID();

        assertThrows(ApplicationNotFoundException.class, () ->
                handlerUnderTest.process(new UpdateApplicationDraftDetailsUseCase.Input(
                        nonExistentApplicationId,
                        existingBusinessPartner.getId(),
                        null,
                        null,
                        "NewActivity",
                        null
                )));
    }

    @Test
    void given_applicationOwnedByDifferentBp_when_updateDraftDetails_then_throwApplicationNotOwnedByBusinessPartnerException() {
        final var existingBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var existingApplication = storageHelper.store(ApplicationGenerator.generate(application -> application
                .businessPartner(existingBusinessPartner)
                .status(ApplicationStatus.DRAFT)));

        assertThrows(ApplicationNotOwnedByBusinessPartnerException.class, () ->
                handlerUnderTest.process(new UpdateApplicationDraftDetailsUseCase.Input(
                        existingApplication.getId(),
                        "wrong-bp-id",
                        null,
                        null,
                        "NewActivity",
                        null
                )));
    }

    @ParameterizedTest
    @EnumSource(value = ApplicationStatus.class, names = {"DRAFT"}, mode = EnumSource.Mode.EXCLUDE)
    void given_applicationNotInDraft_when_updateDraftDetails_then_throwApplicationDraftDetailsCannotBeUpdatedException(final ApplicationStatus status) {
        final var existingBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var existingApplication = storageHelper.store(ApplicationGenerator.generate(application -> application
                .businessPartner(existingBusinessPartner)
                .status(status)));

        assertThrows(ApplicationDraftDetailsCannotBeUpdatedException.class, () ->
                handlerUnderTest.process(new UpdateApplicationDraftDetailsUseCase.Input(
                        existingApplication.getId(),
                        existingBusinessPartner.getId(),
                        null,
                        null,
                        "NewActivity",
                        null
                )));
    }

    @Test
    void given_uploadSourceTypeWithNonNullRegistrationId_when_updateDraftDetails_then_throwValidationException() {
        final var existingBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var existingRegistrationReference = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r.businessPartner(existingBusinessPartner)));
        final var existingApplication = storageHelper.store(ApplicationGenerator.generate(application -> application
                .registrationDetailType(MarkType.INDIVIDUAL_MELTERS_MARK)
                .businessPartner(existingBusinessPartner)
                .status(ApplicationStatus.DRAFT)));

        assertThrows(PreziusValidationException.class, () ->
                handlerUnderTest.process(new UpdateApplicationDraftDetailsUseCase.Input(
                        existingApplication.getId(),
                        existingBusinessPartner.getId(),
                        existingRegistrationReference.getRegistrationId(),
                        MarkImageSourceType.UPLOAD,
                        "NewActivity",
                        null
                )));
    }

    @Test
    void given_registrationReferenceNotAvailableAsMarkImageSource_when_updateDraftDetails_then_throwValidationException() {
        final var applicationBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var otherBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var registrationReferenceOwnedByOtherBp = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r.businessPartner(otherBusinessPartner)));
        final var existingApplication = storageHelper.store(ApplicationGenerator.generate(application -> application
                .registrationDetailType(MarkType.INDIVIDUAL_MELTERS_MARK)
                .businessPartner(applicationBusinessPartner)
                .status(ApplicationStatus.DRAFT)));

        assertThrows(PreziusValidationException.class, () ->
                handlerUnderTest.process(new UpdateApplicationDraftDetailsUseCase.Input(
                        existingApplication.getId(),
                        applicationBusinessPartner.getId(),
                        registrationReferenceOwnedByOtherBp.getRegistrationId(),
                        MarkImageSourceType.FROM_EXISTING_REGISTRATION,
                        "NewActivity",
                        null
                )));
    }

    @Test
    void given_nonExistentRegistrationReference_when_updateDraftDetails_then_throwRegistrationReferenceNotFoundException() {
        final var existingBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var existingApplication = storageHelper.store(ApplicationGenerator.generate(application -> application
                .registrationDetailType(MarkType.INDIVIDUAL_MELTERS_MARK)
                .businessPartner(existingBusinessPartner)
                .status(ApplicationStatus.DRAFT)));
        final var nonExistentRegistrationId = UUID.randomUUID();

        assertThrows(RegistrationReferenceNotFoundException.class, () ->
                handlerUnderTest.process(new UpdateApplicationDraftDetailsUseCase.Input(
                        existingApplication.getId(),
                        existingBusinessPartner.getId(),
                        nonExistentRegistrationId,
                        MarkImageSourceType.FROM_EXISTING_REGISTRATION,
                        "NewActivity",
                        null
                )));
    }
}


