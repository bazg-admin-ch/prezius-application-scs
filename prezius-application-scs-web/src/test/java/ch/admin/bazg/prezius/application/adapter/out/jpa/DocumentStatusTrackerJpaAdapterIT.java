package ch.admin.bazg.prezius.application.adapter.out.jpa;

import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTracker;
import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTrackerGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class DocumentStatusTrackerJpaAdapterIT extends ITBase {

    private final DocumentStatusTrackerJpaAdapter adapterUnderTest;
    private final DocumentStatusTrackerJpaRepository documentStatusTrackerJpaRepository;

    @Test
    void store_persistsEntity() {
        final var existingApplication = storageHelper.store(ApplicationGenerator.generate());
        final DocumentStatusTracker tracker = DocumentStatusTracker.createNew(existingApplication, DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION);

        final DocumentStatusTracker storedTracker = adapterUnderTest.store(tracker);

        assertThat(documentStatusTrackerJpaRepository.findById(storedTracker.getId())).get().satisfies(documentStatusTracker -> {
            assertThat(documentStatusTracker.getId()).isEqualTo(storedTracker.getId());
            assertThat(documentStatusTracker.getApplication().getId()).isEqualTo(existingApplication.getId());
            assertThat(documentStatusTracker.getDocumentType()).isEqualTo(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER);
            assertThat(documentStatusTracker.getDocumentGate()).isEqualTo(DocumentGate.SUBMISSION);
        });
    }

    @Test
    void getByApplicationAndDocumentType_whenTrackerExists_thenReturnsTracker() {
        final var application = storageHelper.store(ApplicationGenerator.generate());
        final var documentType = DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER;
        final DocumentStatusTracker savedTracker = storageHelper.store(DocumentStatusTrackerGenerator
                                                                               .generate(application, t -> t.documentType(documentType)));

        final var result = adapterUnderTest.getByApplicationAndDocumentType(application.getId(), documentType);

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(savedTracker.getId());
    }

    @Test
    void getByApplicationAndDocumentType_whenTrackerDoesNotExist_thenReturnsEmpty() {

        final var application = storageHelper.store(ApplicationGenerator.generate());

        final var result = adapterUnderTest.getByApplicationAndDocumentType(application.getId(), DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER);

        assertThat(result).isEmpty();
    }

    @Test
    void getByApplicationAndDocumentType_whenMultipleTrackersExist_thenReturnsCorrectOne() {
        // Given: An application with multiple document status trackers for different document types
        final var application = storageHelper.store(ApplicationGenerator.generate());
        final DocumentStatusTracker tracker1 = DocumentStatusTracker.createNew(application, DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION);
        final DocumentStatusTracker tracker2 = DocumentStatusTracker.createNew(application, DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.SUBMISSION);
        documentStatusTrackerJpaRepository.save(tracker1);
        final DocumentStatusTracker savedTracker2 = documentStatusTrackerJpaRepository.save(tracker2);

        // When: Retrieving by application ID and specific document type
        final var result = adapterUnderTest.getByApplicationAndDocumentType(application.getId(), DocumentType.PHYSICAL_MARK_IMAGE);

        // Then: Only the matching tracker is found
        assertThat(result).isPresent()
                          .get()
                          .satisfies(found -> {
                              assertThat(found.getId()).isEqualTo(savedTracker2.getId());
                              assertThat(found.getDocumentType()).isEqualTo(DocumentType.PHYSICAL_MARK_IMAGE);
                          });
    }

    @Test
    void getByApplicationAndDocumentType_whenDifferentApplicationHasSameDocumentType_thenReturnsCorrectOne() {
        // Given: Two applications with trackers for the same document type
        final var application1 = storageHelper.store(ApplicationGenerator.generate());
        final var application2 = storageHelper.store(ApplicationGenerator.generate());
        final DocumentStatusTracker tracker1 = DocumentStatusTracker.createNew(application1, DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION);
        final DocumentStatusTracker tracker2 = DocumentStatusTracker.createNew(application2, DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION);
        final DocumentStatusTracker savedTracker1 = documentStatusTrackerJpaRepository.save(tracker1);
        documentStatusTrackerJpaRepository.save(tracker2);

        // When: Retrieving by first application ID and document type
        final var result = adapterUnderTest.getByApplicationAndDocumentType(application1.getId(), DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER);

        // Then: Only the tracker for the first application is found
        assertThat(result).isPresent()
                          .get()
                          .satisfies(found -> {
                              assertThat(found.getId()).isEqualTo(savedTracker1.getId());
                              assertThat(found.getApplication().getId()).isEqualTo(application1.getId());
                          });
    }
}

