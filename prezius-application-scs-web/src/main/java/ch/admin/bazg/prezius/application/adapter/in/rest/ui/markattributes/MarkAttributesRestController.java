package ch.admin.bazg.prezius.application.adapter.in.rest.ui.markattributes;

import ch.admin.bazg.prezius.application.api.ui.api.MarkAttributesApi;
import ch.admin.bazg.prezius.application.api.ui.model.TranslatedItemDto;
import ch.admin.bazg.prezius.application.application.ports.in.query.GetMarkAttributesQuery;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClientException;

import java.util.List;

import static ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants.OPERATION_UPDATE;
import static ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION;

@RestController
@RequiredArgsConstructor
@Slf4j
class MarkAttributesRestController implements MarkAttributesApi {

    private final GetMarkAttributesQuery query;
    private final MarkAttributesResponseMapper mapper;

    @Override
    @PreAuthorize("hasRoleForAllPartners('" + RESOURCE_MARK_LICENCE_APPLICATION + "', '" + OPERATION_UPDATE + "')")
    public ResponseEntity<List<TranslatedItemDto>> getMarkFrames() {
        return ResponseEntity.ok(mapper.toDtoList(query.getMarkFrames()));
    }

    @Override
    @PreAuthorize("hasRoleForAllPartners('" + RESOURCE_MARK_LICENCE_APPLICATION + "', '" + OPERATION_UPDATE + "')")
    public ResponseEntity<List<TranslatedItemDto>> getMarkDescriptors() {
        return ResponseEntity.ok(mapper.toDtoList(query.getMarkDescriptors()));
    }

    @ExceptionHandler(RestClientException.class)
    ResponseEntity<Void> handleRegisterFailure(final RestClientException exception) {
        log.error("Cannot retrieve mark attributes from register", exception);
        return ResponseEntity.internalServerError().build();
    }
}
