package ch.admin.bazg.prezius.application.application.ports.common;

import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

import java.util.List;
import java.util.UUID;

@Builder
public record ApplicationAuthorizationServiceInput(@NotNull UUID applicationId,
                                                   @NotNull ActorType authenticatedActorType,
                                                   String allowedBusinessPartnerId,
                                                   List<RegistrationType> allowedTypes) {
}
