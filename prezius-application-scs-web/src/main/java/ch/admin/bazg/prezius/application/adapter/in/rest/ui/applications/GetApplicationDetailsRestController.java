package ch.admin.bazg.prezius.application.adapter.in.rest.ui.applications;

import ch.admin.bazg.prezius.application.adapter.in.rest.ui.BusinessPartnerIdExtractor;
import ch.admin.bazg.prezius.application.adapter.in.rest.ui.EmployeeRoleExtractor;
import ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants;
import ch.admin.bazg.prezius.application.api.ui.api.GetApplicationDetailsApi;
import ch.admin.bazg.prezius.application.api.ui.model.ApplicationDetailsDto;
import ch.admin.bazg.prezius.application.api.ui.model.GetActionListResponseDto;
import ch.admin.bazg.prezius.application.api.ui.model.GetApplicationProgressDto;
import ch.admin.bazg.prezius.application.application.ports.common.ApplicationAuthorizationServiceInput;
import ch.admin.bazg.prezius.application.application.ports.in.query.GetApplicationForUserQuery;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineAvailableActionsUseCase;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineProgressUseCase;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
class GetApplicationDetailsRestController implements GetApplicationDetailsApi {

    private final BusinessPartnerIdExtractor businessPartnerIdExtractor;
    private final EmployeeRoleExtractor employeeRoleExtractor;
    private final GetApplicationForUserQuery getApplicationForUserQuery;
    private final GetApplicationDetailsResponseMapper getApplicationDetailsResponseMapper;
    private final DetermineProgressUseCase determineProgressUseCase;
    private final DetermineProgressResponseMapper determineProgressResponseMapper;
    private final DetermineAvailableActionsUseCase determineAvailableActionsUseCase;
    private final GetActionListResponseMapper getActionListResponseMapper;

    @Override
    public ResponseEntity<ApplicationDetailsDto> getApplication(final UUID applicationId) {
        final var input = buildInput(applicationId);
        final var applicationOutput = getApplicationForUserQuery.get(input);

        return ResponseEntity.ok(getApplicationDetailsResponseMapper.toDto(applicationOutput));
    }

    @Override
    public ResponseEntity<GetActionListResponseDto> getApplicationActions(final UUID applicationId) {
        final var input = buildInput(applicationId);
        final var applicationOutput = determineAvailableActionsUseCase.process(input);

        return ResponseEntity.ok(getActionListResponseMapper.toDto(applicationOutput));
    }

    @Override
    public ResponseEntity<GetApplicationProgressDto> getApplicationProgress(final UUID applicationId) {
        return ResponseEntity.ok(determineProgressResponseMapper.toDto(determineProgressUseCase.determineProgress(buildInput(applicationId))));
    }

    private ApplicationAuthorizationServiceInput buildInput(final UUID applicationId) {
        final var allowedBpId = businessPartnerIdExtractor.extractSingleBusinessPartnerIdOrNull(RoleConstants.RESOURCE_APPLICATION, RoleConstants.OPERATION_READ);
        final var allowedRegistrationTypes = employeeRoleExtractor.getAllowedRegistrationTypesForRead();
        if (allowedBpId == null && allowedRegistrationTypes.isEmpty()) {
            throw new AccessDeniedException("Authenticated user has no permission to read application details");
        }
        final var actorType = allowedBpId != null ? ActorType.BUSINESS_PARTNER : ActorType.EMPLOYEE_EMK;

        return new ApplicationAuthorizationServiceInput(applicationId, actorType, allowedBpId, allowedRegistrationTypes);
    }
}
