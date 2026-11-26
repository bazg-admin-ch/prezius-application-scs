package ch.admin.bazg.prezius.application.application.ports.in.usecase;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Validated
public interface MarkApplicationsAsPaidUseCase {

    void process(@NotNull @Valid Input input);

    record Input(@NotNull List<@Valid PaidApplication> paidApplications) {
    }

    record PaidApplication(
            @NotNull UUID applicationId,
            @NotNull Instant paidAt
    ) {
    }
}
