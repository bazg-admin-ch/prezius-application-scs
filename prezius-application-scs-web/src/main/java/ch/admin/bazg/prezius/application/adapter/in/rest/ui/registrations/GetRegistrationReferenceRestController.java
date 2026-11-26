package ch.admin.bazg.prezius.application.adapter.in.rest.ui.registrations;

import ch.admin.bazg.prezius.application.api.ui.api.GetRegistrationReferenceApi;
import ch.admin.bazg.prezius.application.api.ui.model.RegistrationReferenceDto;
import ch.admin.bazg.prezius.application.application.ports.in.query.GetRegistrationReferenceQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
class GetRegistrationReferenceRestController implements GetRegistrationReferenceApi {

    private final GetRegistrationReferenceQuery getRegistrationReferenceQuery;
    private final RegistrationReferenceMapper registrationReferenceMapper;

    @Override
    public ResponseEntity<RegistrationReferenceDto> getRegistrationReference(final UUID registrationId) {
        final var registrationReference = getRegistrationReferenceQuery.getById(registrationId);
        final var dto = registrationReferenceMapper.toDto(registrationReference);
        return ResponseEntity.ok(dto);
    }
}
