package ch.admin.bazg.prezius.application.adapter.in.rest.ui.applications;

import ch.admin.bazg.prezius.application.api.ui.api.GetMarkImageApi;
import ch.admin.bazg.prezius.application.application.ports.in.query.GetMarkImageQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

import static ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants.OPERATION_UPDATE;
import static ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION;

@RestController
@RequiredArgsConstructor
class GetMarkImageRestController implements GetMarkImageApi {

    private final GetMarkImageQuery getMarkImageQuery;

    @Override
    @PreAuthorize("hasRole('" + RESOURCE_MARK_LICENCE_APPLICATION + "', '" + OPERATION_UPDATE + "')")
    public ResponseEntity<Resource> getMarkImage(final UUID applicationId) {
        final var markImage = getMarkImageQuery.getMarkImage(applicationId);

        return ResponseEntity.ok()
                             .contentType(MediaType.parseMediaType(markImage.contentType()))
                             .body(new ByteArrayResource(markImage.content()));
    }
}
