package ch.admin.bazg.prezius.application.adapter.in.rest.ui.applications;

import ch.admin.bazg.prezius.application.adapter.in.rest.ui.BusinessPartnerIdExtractor;
import ch.admin.bazg.prezius.application.adapter.in.rest.ui.EmployeeRoleExtractor;
import ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants;
import ch.admin.bazg.prezius.application.adapter.in.rest.ui.qdfilterv2.QdFilterV2;
import ch.admin.bazg.prezius.application.adapter.in.rest.ui.qdfilterv2.StringToQdFilterV2Converter;
import ch.admin.bazg.prezius.application.api.ui.api.SearchApplicationsApi;
import ch.admin.bazg.prezius.application.api.ui.model.GetApplicationsPageResponseDto;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.SearchApplicationsUseCase;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.util.Pair;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

@RestController
@RequiredArgsConstructor
class SearchApplicationsRestController implements SearchApplicationsApi {

    private final BusinessPartnerIdExtractor businessPartnerIdExtractor;
    private final EmployeeRoleExtractor employeeRoleExtractor;
    private final StringToQdFilterV2Converter stringToQdFilterV2Converter;
    private final ApplicationsPageMapper applicationsPageMapper;
    private final SearchApplicationsUseCase searchApplicationsUseCase;


    @Override
    public ResponseEntity<GetApplicationsPageResponseDto> searchApplications(final String filter, final String sort, final Integer pageIndex, final Integer pageSize) {
        final var allowedBpId = businessPartnerIdExtractor.extractSingleBusinessPartnerIdOrNull(RoleConstants.RESOURCE_APPLICATION, RoleConstants.OPERATION_READ);
        final var allowedRegistrationTypes = employeeRoleExtractor.getAllowedRegistrationTypesForRead();
        if (allowedBpId == null && allowedRegistrationTypes.isEmpty()) {
            throw new AccessDeniedException("Authenticated user has no permission to search applications");
        }
        final var actorType = allowedBpId != null ? ActorType.BUSINESS_PARTNER : ActorType.EMPLOYEE_EMK;
        final QdFilterV2 qdFilter = stringToQdFilterV2Converter.convert(filter);

        final var input = SearchApplicationsUseCase.Input.builder()
                                                         .filter(buildFilter(qdFilter, sort))
                                                         .pageIndex(pageIndex)
                                                         .pageSize(pageSize)
                                                         .authenticatedActorType(actorType)
                                                         .allowedBusinessPartnerId(allowedBpId)
                                                         .allowedTypes(allowedRegistrationTypes)
                                                         .build();

        return ResponseEntity.ok(applicationsPageMapper.toDto(searchApplicationsUseCase.search(input)));
    }

    private SearchApplicationsUseCase.Filter buildFilter(final QdFilterV2 qdFilter, final String sort) {
        final var filterBuilder = SearchApplicationsUseCase.Filter.builder();
        if (qdFilter != null && qdFilter.getCategories() != null) {
            qdFilter.getCategories().forEach(filterCategory -> {
                final String category = filterCategory.getCategory();
                final List<String> items = filterCategory.getItems();
                if (items == null || items.isEmpty()) {return;}
                switch (category) {
                    case "registrationDetailType" -> filterBuilder.registrationDetailType(parseRegistrationDetailType(items.getFirst()));
                    case "businessPartnerId" -> filterBuilder.businessPartnerId(items.getFirst());
                    case "createdAt" -> {
                        final String startDateString = items.get(0);
                        if (StringUtils.isNotBlank(startDateString)) {
                            filterBuilder.submittedAfter(Instant.parse(startDateString));
                        }

                        if (items.size() > 1) {
                            final String endDateString = items.get(1);
                            if (StringUtils.isNotBlank(endDateString)) {
                                filterBuilder.submittedBefore(Instant.parse(endDateString));
                            }
                        }
                    }
                    case "businessId" -> filterBuilder.businessId(items.getFirst().trim());
                    case "status" -> filterBuilder.applicationStatuses(items.stream()
                            .map(ApplicationStatus::valueOf)
                            .toList());
                    case "applicationType" -> filterBuilder.applicationTypes(items.stream()
                            .map(ApplicationType::valueOf)
                            .toList());
                }
            });
        }
        final var sortParams = buildSortParameters(sort);
        if (sortParams != null) {
            filterBuilder.sortColumn(sortParams.getFirst());
            filterBuilder.sortAsc(sortParams.getSecond());
        }
        return filterBuilder.build();
    }

    private RegistrationDetailType parseRegistrationDetailType(final String value) {
        return Stream.of(MarkType.values(), LicenceType.values(), AgreementType.values())
                     .flatMap(Stream::of)
                     .filter(detailType -> detailType.name().equals(value))
                     .findFirst()
                     .orElseThrow(() -> new IllegalArgumentException("Invalid registrationDetailType: " + value));
    }

    private Pair<String, Boolean> buildSortParameters(final String sortInput) {
        if (sortInput == null || !sortInput.startsWith("sort=")) {
            return null;
        }

        final int index = sortInput.indexOf(",");

        if (index == -1) {
            return null;
        }

        return Pair.of(sortInput.substring(5, index), sortInput.substring(index + 1).equalsIgnoreCase("asc"));
    }
}
