package ch.admin.bazg.prezius.application.application.ports.in.usecase;

import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.UUID;

@Validated
public interface MarkDocumentsAsUploadedUseCase {

    void process(@NotNull @Valid Input input);

    record Input(
            @NotNull UUID applicationId,
            @NotNull DocumentType documentType,
            @NotNull UUID fileId,
            @NotNull String fileName
    ) {
    }
}
