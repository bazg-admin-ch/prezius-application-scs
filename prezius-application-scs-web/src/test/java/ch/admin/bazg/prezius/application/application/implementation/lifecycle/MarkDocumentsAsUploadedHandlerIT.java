package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.MarkDocumentsAsUploadedUseCase.Input;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTrackerGenerator;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class MarkDocumentsAsUploadedHandlerIT extends ITBase {

    private final MarkDocumentsAsUploadedHandler handlerUnderTest;

    @Test
    void whenDocumentStatusTrackerFoundAndNotYetFulfilled_thenSetUploadedVersionToRequiredVersionAndUpdateMetadata() {
        final var storedApplication = storageHelper.store(ApplicationGenerator.generate());
        final var input = new Input(storedApplication.getId(), DocumentType.MARK_IMAGE, UUID.randomUUID(), "testFileName.pdf");
        final var storedTracker = storageHelper.store(DocumentStatusTrackerGenerator.generate(storedApplication, t -> t
                                                                                  .documentType(input.documentType())
                                                                                  .requiredVersion(1)
                                                                                  .uploadedVersion(0)
                                                                         ));

        final Instant beforeUpload = Instant.now();

        handlerUnderTest.process(input);

        final var updatedTracker = documentStatusTrackerJpaRepository.findById(storedTracker.getId()).orElseThrow();
        assertThat(updatedTracker.getUploadedVersion()).isEqualTo(1);
        assertThat(updatedTracker.getRequiredVersion()).isEqualTo(1);
        assertThat(updatedTracker.getLastUploadedFileId()).isEqualTo(input.fileId());
        assertThat(updatedTracker.getLastUploadedAt()).isNotNull().isAfterOrEqualTo(beforeUpload);
    }

    @Test
    void whenDocumentStatusTrackerFoundAndAlreadyFulfilled_thenIncreaseUploadedVersionByOne() {
        final var storedApplication = storageHelper.store(ApplicationGenerator.generate());
        final var input = new Input(storedApplication.getId(), DocumentType.MARK_IMAGE, UUID.randomUUID(), "testFileName.pdf");
        final var storedTracker = storageHelper.store(DocumentStatusTrackerGenerator.generate(storedApplication, t -> t
                                                                                                      .documentType(input.documentType())
                                                                                                      .requiredVersion(1)
                                                                                                      .uploadedVersion(1)
                                                                                                      .lastUploadedAt(Instant.now())
                                                                                                      .lastUploadedFileId(UUID.randomUUID())
                                                                                             ));

        final Instant beforeUpload = Instant.now();

        handlerUnderTest.process(input);

        final var updatedTracker = documentStatusTrackerJpaRepository.findById(storedTracker.getId()).orElseThrow();
        assertThat(updatedTracker.getUploadedVersion()).isEqualTo(2);
        assertThat(updatedTracker.getRequiredVersion()).isEqualTo(1);
        assertThat(updatedTracker.getLastUploadedFileId()).isEqualTo(input.fileId());
        assertThat(updatedTracker.getLastUploadedAt()).isNotNull().isAfterOrEqualTo(beforeUpload);
    }

    @Test
    void whenDocumentStatusTrackerNotFound_thenIgnoreAndDoNotThrowException() {
        final var storedApplication = storageHelper.store(ApplicationGenerator.generate());
        final var input = new Input(storedApplication.getId(), DocumentType.MARK_IMAGE, UUID.randomUUID(), "testFileName.pdf");

        handlerUnderTest.process(input);

        // Verify no trackers were created
        assertThat(documentStatusTrackerJpaRepository.findAll()).isEmpty();
    }

    @Test
    void whenInputApplicationIdIsNull_thenThrowConstraintViolationException() {
        final var input = new Input(null, DocumentType.MARK_IMAGE, UUID.randomUUID(), "testFileName.pdf");

        assertThrows(ConstraintViolationException.class, () -> handlerUnderTest.process(input)
        );
    }

    @Test
    void whenInputDocumentTypeIsNull_thenThrowConstraintViolationException() {
        final var input = new Input(UUID.randomUUID(), null, UUID.randomUUID(), "testFileName.pdf");

        assertThrows(ConstraintViolationException.class, () -> handlerUnderTest.process(input)
        );
    }

    @Test
    void whenInputFileIdIsNull_thenThrowConstraintViolationException() {
        final var input = new Input(UUID.randomUUID(), DocumentType.TEST_REPORT, null, "testFileName.pdf");

        assertThrows(ConstraintViolationException.class, () -> handlerUnderTest.process(input));
    }

}