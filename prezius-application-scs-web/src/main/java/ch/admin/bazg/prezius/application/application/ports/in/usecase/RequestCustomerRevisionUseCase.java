package ch.admin.bazg.prezius.application.application.ports.in.usecase;

import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.UUID;

@Validated
public interface RequestCustomerRevisionUseCase {

    void requestRevision(@NotNull @Valid Input input);

    @Builder
    record Input(
            @NotNull UUID applicationId,
            @NotNull List<RegistrationType> allowedTypes,
            @NotNull String reason,
            @NotEmpty List<@NotNull @Valid RejectedDocument> documentsToReupload
    ) {
    }

    @Builder
    record RejectedDocument(
            @NotNull UUID documentId,
            @NotNull List<String> fileNames
    ) {
    }
}
