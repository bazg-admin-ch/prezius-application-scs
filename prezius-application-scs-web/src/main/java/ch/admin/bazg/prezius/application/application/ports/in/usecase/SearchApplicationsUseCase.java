package ch.admin.bazg.prezius.application.application.ports.in.usecase;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import org.springframework.data.domain.Page;
import org.springframework.validation.annotation.Validated;

import java.time.Instant;
import java.util.List;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.RetentionPolicy.RUNTIME;
import java.util.Set;

@Validated
public interface SearchApplicationsUseCase {

    Page<Application> search(@Valid @NotNull Input input);

    @Builder
    record Input(
            @NotNull @Valid Filter filter,
            int pageIndex,
            int pageSize,
            @NotNull ActorType authenticatedActorType,
            String allowedBusinessPartnerId,
            List<RegistrationType> allowedTypes
    ) {
    }

    @Builder
    record Filter(
            RegistrationDetailType registrationDetailType,
            String businessPartnerId,
            Instant submittedBefore,
            Instant submittedAfter,
            String businessId,
            List<ApplicationStatus> applicationStatuses,
            List<ApplicationType> applicationTypes,
            @AllowedSortColumn String sortColumn,
            boolean sortAsc
    ) {
    }

    @Documented
    @Constraint(validatedBy = AllowedSortColumnValidator.class)
    @Target({ FIELD })
    @Retention(RUNTIME)
    @interface AllowedSortColumn {
        String message() default "sortColumn must be one of: status, createdAt, businessPartner.name";
        Class<?>[] groups() default {};
        Class<? extends Payload>[] payload() default {};
    }

    class AllowedSortColumnValidator implements ConstraintValidator<AllowedSortColumn, String> {
        private static final Set<String> ALLOWED = Set.of("status", "createdAt", "businessPartner.name");
        @Override
        public boolean isValid(final String value, final ConstraintValidatorContext context) {
            return value == null || ALLOWED.contains(value);
        }
    }
}
