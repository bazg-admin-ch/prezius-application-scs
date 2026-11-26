package ch.admin.bazg.prezius.application.domain.persisted;

import ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(toBuilder = true)
public class DocumentStatusTracker {
    @Id
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    @Setter(AccessLevel.PACKAGE)
    private Application application;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DocumentType documentType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DocumentGate documentGate;

    @Column(nullable = false)
    private int requiredVersion;

    @Column(nullable = false)
    private int uploadedVersion;

    private Instant lastUploadedAt;

    private UUID lastUploadedFileId;

    private String uploadedFileNames;

    @Version
    @Column(nullable = false)
    private long optimisticLockVersion;

    private static final String UPLOADED_FILE_NAMES_SEPARATOR = ",";

    public static DocumentStatusTracker createNew(final Application application,
                                                  final DocumentType documentType,
                                                  final DocumentGate documentGate) {
        return DocumentStatusTracker.builder()
                                    .id(UUID.randomUUID())
                                    .application(application)
                                    .documentType(documentType)
                                    .documentGate(documentGate)
                                    .requiredVersion(1)
                                    .uploadedVersion(0)
                                    .lastUploadedAt(null)
                                    .lastUploadedFileId(null)
                                    .uploadedFileNames(null)
                                    .build();
    }

    public boolean isFulfilled() {
        return uploadedVersion >= requiredVersion;
    }

    public void requestReupload(final List<String> rejectedFileNames) {
        requiredVersion = uploadedVersion + 1;
        uploadedFileNames = getUploadedFileNameList().stream()
                                                     .filter(fileName -> !rejectedFileNames.contains(fileName))
                                                     .collect(Collectors.joining(UPLOADED_FILE_NAMES_SEPARATOR));
    }

    public void trackNewUpload(final UUID fileId) {
        uploadedVersion++;
        lastUploadedAt = Instant.now();
        lastUploadedFileId = fileId;
    }

    public void trackNewUpload(final UUID fileId, final String fileName) {
        trackNewUpload(fileId);
        uploadedFileNames = uploadedFileNames == null || uploadedFileNames.isBlank()
                ? fileName
                : uploadedFileNames + UPLOADED_FILE_NAMES_SEPARATOR + fileName;
    }

    public List<String> getUploadedFileNameList() {
        if (uploadedFileNames == null || uploadedFileNames.isBlank()) {
            return List.of();
        }
        return List.of(uploadedFileNames.split(UPLOADED_FILE_NAMES_SEPARATOR));
    }
}
