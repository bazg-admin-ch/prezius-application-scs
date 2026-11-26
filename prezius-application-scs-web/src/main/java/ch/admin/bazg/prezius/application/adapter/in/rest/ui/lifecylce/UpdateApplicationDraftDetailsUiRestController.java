package ch.admin.bazg.prezius.application.adapter.in.rest.ui.lifecylce;

import ch.admin.bazg.prezius.application.adapter.in.rest.ui.BusinessPartnerIdExtractor;
import ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants;
import ch.admin.bazg.prezius.application.api.ui.api.UpdateApplicationApi;
import ch.admin.bazg.prezius.application.api.ui.model.UpdateApplicationDraftDetailsRequest;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.UpdateApplicationDraftDetailsUseCase;
import ch.admin.bazg.prezius.application.domain.valueobject.BusinessActivityType;
import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
class UpdateApplicationDraftDetailsUiRestController implements UpdateApplicationApi {

    private final BusinessPartnerIdExtractor businessPartnerIdExtractor;
    private final UpdateApplicationDraftDetailsUseCase updateApplicationDraftDetailsUseCase;

    @Override
    public ResponseEntity<Void> updateApplicationDraftDetails(final UUID applicationId,
                                                              final UpdateApplicationDraftDetailsRequest requestDto) {

        final String allowedBpId = extractAllowedBpId();
        final MarkImageSourceType markImageSourceType = extractMarkImageSourceType(requestDto);

        final var businessActivityTypes = requestDto.getBusinessActivityTypes() != null
                ? requestDto.getBusinessActivityTypes().stream()
                            .filter(Objects::nonNull)
                            .map(t -> BusinessActivityType.valueOf(t.name()))
                            .toList()
                : null;

        updateApplicationDraftDetailsUseCase.process(new UpdateApplicationDraftDetailsUseCase.Input(
                applicationId,
                allowedBpId,
                requestDto.getMarkImageSourceRegistrationId(),
                markImageSourceType,
                requestDto.getBusinessActivity(),
                businessActivityTypes
        ));

        return ResponseEntity.noContent().build();
    }

    private String extractAllowedBpId() {
        final String allowedBpId = businessPartnerIdExtractor.extractSingleBusinessPartnerIdOrNull(
                RoleConstants.RESOURCE_APPLICATION, RoleConstants.OPERATION_UPDATE);

        if (allowedBpId == null) {
            throw new AccessDeniedException("Only business partners are allowed to update draft details");
        }

        return allowedBpId;
    }

    private MarkImageSourceType extractMarkImageSourceType(final UpdateApplicationDraftDetailsRequest requestDto) {
        return requestDto.getMarkImageSourceType() != null
                ? MarkImageSourceType.valueOf(requestDto.getMarkImageSourceType().getValue())
                : null;
    }
}

