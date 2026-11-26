package ch.admin.bazg.prezius.application.application.ports.in.usecase;

import ch.admin.bazg.prezius.application.domain.valueobject.BusinessActivityType;
import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.UUID;

@Validated
public interface CreateApplicationUseCase {

    UUID processNewRegistration(
            @NotEmpty String businessPartnerId,
            @NotNull RegistrationDetailType registrationDetailType,
            String businessActivity,
            List<BusinessActivityType> businessActivityTypes,
            UUID markImageSourceRegistrationId,
            MarkImageSourceType markImageSourceType);

    UUID processRenewal(
            @NotEmpty String businessPartnerId,
            String businessActivity,
            List<BusinessActivityType> businessActivityTypes,
            @NotNull UUID subjectRegistrationId);

    UUID processDeletion(
            @NotEmpty String businessPartnerId,
            @NotNull UUID subjectRegistrationId);
}
