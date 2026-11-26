package ch.admin.bazg.prezius.application.domain.persisted;

import ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentStatusTrackerTest {

    @Test
    void testCreateNew() {
        final Application app = ApplicationGenerator.generate();
        final DocumentType type = DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER;
        final DocumentGate gate = DocumentGate.SUBMISSION;

        final DocumentStatusTracker tracker = DocumentStatusTracker.createNew(app, type, gate);

        assertThat(tracker.getId()).isNotNull();
        assertThat(tracker.getApplication()).isEqualTo(app);
        assertThat(tracker.getDocumentType()).isEqualTo(type);
        assertThat(tracker.getDocumentGate()).isEqualTo(gate);
        assertThat(tracker.getRequiredVersion()).isEqualTo(1);
        assertThat(tracker.getUploadedVersion()).isZero();
        assertThat(tracker.getLastUploadedAt()).isNull();
        assertThat(tracker.getLastUploadedFileId()).isNull();
    }

    @ParameterizedTest
    @CsvSource({
            "2, 1, false",
            "3, 1, false",
            "2, 2, true",
            "2, 3, true"
    })
    void testIsFulfilled(final int requiredVersion, final int uploadedVersion, final boolean expectedIsFulfilled) {
        final DocumentStatusTracker tracker = DocumentStatusTrackerGenerator.generate(
                ApplicationGenerator.generate(), t -> t.uploadedVersion(uploadedVersion).requiredVersion(requiredVersion));

        assertThat(tracker.isFulfilled()).isEqualTo(expectedIsFulfilled);
    }

    @ParameterizedTest
    @CsvSource({
            "1, 4, when uploadedVersion is higher than requiredVersion",
            "3, 4, when uploadedVersion equals requiredVersion",
            "5, 4, when uploadedVersion is lower than requiredVersion"
    })
    void whenCalled_thenSetAlwaysToUploadedVersionPlusOne(final int requiredVersion, final int expectedRequiredVersion) {
        final DocumentStatusTracker tracker = DocumentStatusTrackerGenerator.generate(
                ApplicationGenerator.generate(), t -> t.uploadedVersion(3).requiredVersion(requiredVersion));

        tracker.requestReupload(List.of());

        assertThat(tracker.getRequiredVersion()).isEqualTo(expectedRequiredVersion);
    }

    @Test
    void whenUploadedFileNamesIsNull_thenRequestReuploadDoesNotThrow() {
        final DocumentStatusTracker tracker = DocumentStatusTrackerGenerator.generate(
                ApplicationGenerator.generate(), t -> t.uploadedVersion(1).requiredVersion(1).uploadedFileNames(null));

        tracker.requestReupload(List.of("file.pdf"));

        assertThat(tracker.getUploadedFileNameList()).isEmpty();
    }

    @Test
    void whenRejectedFileNamesGiven_thenTheyAreRemovedFromUploadedFileNames() {
        final DocumentStatusTracker tracker = DocumentStatusTrackerGenerator.generate(
                ApplicationGenerator.generate(),
                t -> t.uploadedVersion(1).requiredVersion(1).uploadedFileNames("keep.pdf,reject.pdf"));

        tracker.requestReupload(List.of("reject.pdf"));

        assertThat(tracker.getUploadedFileNameList()).containsExactly("keep.pdf");
    }

    @Test
    void whenAllUploadedFileNamesRejected_thenUploadedFileNamesIsEmpty() {
        final DocumentStatusTracker tracker = DocumentStatusTrackerGenerator.generate(
                ApplicationGenerator.generate(),
                t -> t.uploadedVersion(1).requiredVersion(1).uploadedFileNames("reject.pdf"));

        tracker.requestReupload(List.of("reject.pdf"));

        assertThat(tracker.getUploadedFileNameList()).isEmpty();
    }

    @Test
    void whenNoUploadedFileNamesRejected_thenUploadedFileNamesUnchanged() {
        final DocumentStatusTracker tracker = DocumentStatusTrackerGenerator.generate(
                ApplicationGenerator.generate(),
                t -> t.uploadedVersion(1).requiredVersion(1).uploadedFileNames("keep1.pdf,keep2.pdf"));

        tracker.requestReupload(List.of("other.pdf"));

        assertThat(tracker.getUploadedFileNameList()).containsExactly("keep1.pdf", "keep2.pdf");
    }

    @Test
    void whenCalled_thenIncrementUploadedVersionByOne() {
        final DocumentStatusTracker tracker = DocumentStatusTrackerGenerator.generate(
                ApplicationGenerator.generate(), t -> t.uploadedVersion(1));
        final UUID fileId = UUID.randomUUID();

        tracker.trackNewUpload(fileId);

        assertThat(tracker.getUploadedVersion()).isEqualTo(2);
        assertThat(tracker.getLastUploadedFileId()).isEqualTo(fileId);
        assertThat(tracker.getLastUploadedAt()).isNotNull();
    }
}
