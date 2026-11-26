package ch.admin.bazg.prezius.application.application.implementation.searchapplications;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.SearchApplicationsUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.SearchApplicationsPort;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
@RequiredArgsConstructor
@TransactionalReadReplica
class SearchApplicationsHandler implements SearchApplicationsUseCase {

    private final SearchApplicationsPort searchApplicationsPort;

    @Override
    public Page<Application> search(final Input input) {
        final var actorType = input.authenticatedActorType();
        if (!Set.of(ActorType.BUSINESS_PARTNER, ActorType.EMPLOYEE_EMK).contains(actorType)) {
            return Page.empty();
        }
        return searchApplicationsPort.search(inputBuilder -> inputBuilder
                .registrationDetailTypes(resolveRegistrationDetailTypesFilter(input))
                .businessPartnerId(resolveBusinessPartnerIdFilter(input))
                .submittedBefore(input.filter().submittedBefore())
                .submittedAfter(input.filter().submittedAfter())
                .businessId(input.filter().businessId())
                .applicationStatuses(resolveApplicationStatusesFilter(input))
                .applicationTypes(input.filter().applicationTypes())
                .sortColumn(input.filter().sortColumn())
                .sortAsc(input.filter().sortAsc())
                .pageIndex(input.pageIndex())
                .pageSize(input.pageSize()));
    }

    private static Collection<RegistrationDetailType> resolveRegistrationDetailTypesFilter(final Input input) {
        final RegistrationDetailType detailTypeFilter = input.filter().registrationDetailType();
        if (input.authenticatedActorType() == ActorType.BUSINESS_PARTNER) {
            return detailTypeFilter != null ? List.of(detailTypeFilter) : null;
        }
        return Stream.of(MarkType.values(), LicenceType.values(), AgreementType.values())
                     .flatMap(Stream::of)
                     .filter(detailType -> input.allowedTypes().contains(detailType.getType()))
                     .filter(detailType -> detailTypeFilter == null || detailTypeFilter == detailType)
                     .collect(Collectors.toSet());
    }

    private static String resolveBusinessPartnerIdFilter(final Input input) {
        if (input.authenticatedActorType() == ActorType.BUSINESS_PARTNER) {
            return input.allowedBusinessPartnerId();
        }
        return input.filter().businessPartnerId();
    }

    private static Collection<ApplicationStatus> resolveApplicationStatusesFilter(final Input input) {
        final List<ApplicationStatus> applicationStatusesFilter = input.filter().applicationStatuses();
        if (input.authenticatedActorType() == ActorType.BUSINESS_PARTNER) {
            return applicationStatusesFilter != null && !applicationStatusesFilter.isEmpty() ? applicationStatusesFilter : null;
        }
        return Arrays.stream(ApplicationStatus.values())
                     .filter(applicationStatus -> applicationStatus != ApplicationStatus.DRAFT)
                     .filter(status -> applicationStatusesFilter == null || applicationStatusesFilter.isEmpty() || applicationStatusesFilter.contains(status))
                     .collect(Collectors.toSet());
    }
}
