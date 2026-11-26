package ch.admin.bazg.prezius.application.application.ports.in.usecase;

import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.UUID;

@Validated
public interface ApproveApplicationUseCase {

    void approve(@NotNull @Valid Input input);

    @Builder
    record Input(
            @NotNull UUID applicationId,
            @NotNull List<RegistrationType> allowedTypes,
            @Size(max = 255) String charactersCombination,
            @Size(max = 255) String numbersCombination,
            List<@NotNull UUID> markFrameIds,
            List<@NotNull UUID> markDescriptorIds
    ) {
        public Input(final UUID applicationId, final List<RegistrationType> allowedTypes) {
            this(applicationId, allowedTypes, null, null, null, null);
        }
    }
}
