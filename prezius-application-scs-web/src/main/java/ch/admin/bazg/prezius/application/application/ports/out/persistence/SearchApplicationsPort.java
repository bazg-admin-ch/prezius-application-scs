package ch.admin.bazg.prezius.application.application.ports.out.persistence;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import lombok.Builder;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.util.Collection;
import java.util.function.Function;

public interface SearchApplicationsPort {

    Page<Application> search(Function<Input.InputBuilder, Input.InputBuilder> searchInput);

    @Builder
    record Input(
            Collection<RegistrationDetailType> registrationDetailTypes,
            String businessPartnerId,
            Instant submittedBefore,
            Instant submittedAfter,
            String businessId,
            Collection<ApplicationStatus> applicationStatuses,
            Collection<ApplicationType> applicationTypes,
            String sortColumn,
            boolean sortAsc,
            int pageIndex,
            int pageSize
    ) {
    }
}
