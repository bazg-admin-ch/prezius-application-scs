package ch.admin.bazg.prezius.application.application.ports.in.usecase;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.time.Instant;
import java.util.UUID;

@Validated
public interface MarkAuditAsCompletedUseCase {

    void process(@NotNull @Valid Input input);

    record Input(@NotNull UUID applicationId, @NotNull Instant completedAt) {
    }
}
