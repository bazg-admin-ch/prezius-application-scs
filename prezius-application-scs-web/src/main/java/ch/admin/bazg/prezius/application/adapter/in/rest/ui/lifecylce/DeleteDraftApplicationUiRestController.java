package ch.admin.bazg.prezius.application.adapter.in.rest.ui.lifecylce;

import ch.admin.bazg.prezius.application.adapter.in.rest.ui.BusinessPartnerIdExtractor;
import ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants;
import ch.admin.bazg.prezius.application.api.ui.api.DeleteDraftApplicationApi;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.DeleteDraftApplicationUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
class DeleteDraftApplicationUiRestController implements DeleteDraftApplicationApi {

    private final BusinessPartnerIdExtractor businessPartnerIdExtractor;
    private final DeleteDraftApplicationUseCase deleteDraftApplicationUseCase;

    @Override
    public ResponseEntity<Void> deleteDraftApplication(final UUID applicationId) {
        final String allowedBpId = businessPartnerIdExtractor.extractSingleBusinessPartnerIdOrNull(RoleConstants.RESOURCE_APPLICATION, RoleConstants.OPERATION_DELETE);
        if(allowedBpId == null) {
            throw new AccessDeniedException("EMK employee is not allowed to call this endpoint");
        }

        deleteDraftApplicationUseCase.process(new DeleteDraftApplicationUseCase.Input(applicationId, allowedBpId));

        return ResponseEntity.ok().build();
    }
}
