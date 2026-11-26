package ch.admin.bazg.prezius.application.application.ports.in.usecase;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.UUID;

@Validated
public interface DeleteDraftApplicationUseCase {

    void process(@NotNull @Valid Input input);

    record Input(
            @NotNull UUID applicationId,
            @NotNull String allowedBusinessPartnerId
    ) {
    }
}
