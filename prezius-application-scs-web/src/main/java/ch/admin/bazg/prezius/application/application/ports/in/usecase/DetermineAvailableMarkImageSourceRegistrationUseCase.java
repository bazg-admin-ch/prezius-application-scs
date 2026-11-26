package ch.admin.bazg.prezius.application.application.ports.in.usecase;

import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Validated
public interface DetermineAvailableMarkImageSourceRegistrationUseCase {

    Output determine(@NotNull @Valid Input input);

    record Input(
            @NotNull RegistrationDetailType registrationDetailType,
            @NotNull String businessPartnerId
    ) {
    }

    record Output(
            List<RegistrationReference> registrations
    ) {
    }
}
