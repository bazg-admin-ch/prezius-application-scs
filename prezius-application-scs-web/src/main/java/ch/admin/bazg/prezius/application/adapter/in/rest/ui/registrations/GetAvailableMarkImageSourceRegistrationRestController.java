package ch.admin.bazg.prezius.application.adapter.in.rest.ui.registrations;

import ch.admin.bazg.prezius.application.adapter.in.rest.ui.BusinessPartnerIdExtractor;
import ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants;
import ch.admin.bazg.prezius.application.api.ui.api.AvailableMarkImageSourceRegistrationsApi;
import ch.admin.bazg.prezius.application.api.ui.model.GetAvailableMarkImageSourceRegistrations200Response;
import ch.admin.bazg.prezius.application.api.ui.model.RegistrationDetailType;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineAvailableMarkImageSourceRegistrationUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class GetAvailableMarkImageSourceRegistrationRestController implements AvailableMarkImageSourceRegistrationsApi {

    private final BusinessPartnerIdExtractor businessPartnerIdExtractor;
    private final DetermineAvailableMarkImageSourceRegistrationUseCase determineAvailableMarkImageSourceRegistrationUseCase;
    private final GetAvailableMarkImageSourceRegistrationResponseMapper getAvailableMarkImageSourceRegistrationResponseMapper;

    @Override
    public ResponseEntity<GetAvailableMarkImageSourceRegistrations200Response> getAvailableMarkImageSourceRegistrations(final RegistrationDetailType applicationRegistrationDetailType) {
        final var businessPartnerId = businessPartnerIdExtractor
                .extractSingleBusinessPartnerIdOrThrow(RoleConstants.RESOURCE_APPLICATION, RoleConstants.OPERATION_CREATE);
        final var registrationDetailType = RegistrationDetailTypeMapper.toDomain(applicationRegistrationDetailType);
        final var registrations = determineAvailableMarkImageSourceRegistrationUseCase
                .determine(new DetermineAvailableMarkImageSourceRegistrationUseCase.Input(registrationDetailType, businessPartnerId));

        return ResponseEntity.ok(getAvailableMarkImageSourceRegistrationResponseMapper.toDto(registrations));
    }
}
