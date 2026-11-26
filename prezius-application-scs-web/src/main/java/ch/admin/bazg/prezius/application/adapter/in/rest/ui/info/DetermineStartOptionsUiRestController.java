package ch.admin.bazg.prezius.application.adapter.in.rest.ui.info;

import ch.admin.bazg.prezius.application.adapter.in.rest.ui.BusinessPartnerIdExtractor;
import ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants;
import ch.admin.bazg.prezius.application.api.ui.api.ApplicationStartOptionsApi;
import ch.admin.bazg.prezius.application.api.ui.model.ApplicationStartOptionsResponseDto;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineStartOptionsUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class DetermineStartOptionsUiRestController implements ApplicationStartOptionsApi {

    private final BusinessPartnerIdExtractor businessPartnerIdExtractor;
    private final DetermineStartOptionsResponseMapper responseMapper;
    private final DetermineStartOptionsUseCase determineStartOptionsUseCase;

    @Override
    @PreAuthorize("hasRole(T(ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants).RESOURCE_APPLICATION, T(ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants).OPERATION_READ)")
    public ResponseEntity<ApplicationStartOptionsResponseDto> uiApiApplicationStartOptionsGet() {
        final var resultList = determineStartOptionsUseCase.process(businessPartnerIdExtractor.extractSingleBusinessPartnerIdOrThrow(RoleConstants.RESOURCE_APPLICATION, RoleConstants.OPERATION_READ));
        return ResponseEntity.ok(responseMapper.toResponseDto(resultList));
    }
}
