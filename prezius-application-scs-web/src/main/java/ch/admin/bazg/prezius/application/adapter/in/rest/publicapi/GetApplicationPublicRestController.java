package ch.admin.bazg.prezius.application.adapter.in.rest.publicapi;


import ch.admin.bazg.prezius.application.application.ports.in.query.GetApplicationForPublicQuery;
import ch.admin.bazg.prezius.application.publicapi.api.GetApplicationApi;
import ch.admin.bazg.prezius.application.publicapi.model.RegistrationApplicationDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
class GetApplicationPublicRestController implements GetApplicationApi {

    private final GetApplicationForPublicQuery getApplicationForPublicQuery;
    private final GetApplicationPublicResponseMapper mapper;

    @Override
    @PreAuthorize("hasRoleForAllPartners('', 'application', 'read')")
    public ResponseEntity<RegistrationApplicationDto> getApplication(final UUID applicationId) {
        return ResponseEntity.ok(mapper.toDto(getApplicationForPublicQuery.getApplication(applicationId)));
    }
}
