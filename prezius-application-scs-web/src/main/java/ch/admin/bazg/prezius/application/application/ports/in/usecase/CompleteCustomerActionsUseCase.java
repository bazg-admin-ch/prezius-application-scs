package ch.admin.bazg.prezius.application.application.ports.in.usecase;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import org.springframework.validation.annotation.Validated;

import java.util.UUID;

@Validated
public interface CompleteCustomerActionsUseCase {

    void completeCustomerActions(@NotNull @Valid Input input);

    @Builder
    record Input(
            @NotNull UUID applicationId,
            @NotBlank String allowedBusinessPartnerId
    ) {}
}
