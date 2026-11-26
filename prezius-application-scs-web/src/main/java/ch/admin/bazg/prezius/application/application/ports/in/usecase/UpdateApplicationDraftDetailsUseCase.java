package ch.admin.bazg.prezius.application.application.ports.in.usecase;

import ch.admin.bazg.prezius.application.domain.valueobject.BusinessActivityType;
import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.UUID;

@Validated
public interface UpdateApplicationDraftDetailsUseCase {

    void process(@NotNull @Valid Input input);

    record Input(
            @NotNull UUID applicationId,
            @NotNull String allowedBusinessPartnerId,
            UUID markImageSourceRegistrationId,
            MarkImageSourceType markImageSourceType,
            String businessActivity,
            List<BusinessActivityType> businessActivityTypes
    ) {
    }
}

