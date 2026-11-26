package ch.admin.bazg.prezius.application.application.ports.in.usecase;

import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.UUID;

@Validated
public interface CancelApplicationUseCase {

    String AUDIT_CANCELED_REASON = "Audit canceled";

    void cancel(@NotNull @Valid Input input);

    @Builder
    record Input(
            @NotNull UUID applicationId,
            @NotNull ActorType authenticatedActorType,
            List<RegistrationType> allowedTypes,
            String cancelReason,
            boolean expired,
            @NotNull Boolean throwErrorIfApplicationNotFound
            ) {
    }
}
