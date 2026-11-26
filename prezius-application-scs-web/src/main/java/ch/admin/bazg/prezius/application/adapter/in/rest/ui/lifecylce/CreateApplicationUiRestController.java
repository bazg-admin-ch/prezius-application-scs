package ch.admin.bazg.prezius.application.adapter.in.rest.ui.lifecylce;

import ch.admin.bazg.prezius.application.adapter.in.rest.ui.BusinessPartnerIdExtractor;
import ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants;
import ch.admin.bazg.prezius.application.api.ui.api.CreateApplicationApi;
import ch.admin.bazg.prezius.application.api.ui.model.CreateApplicationRequestDto;
import ch.admin.bazg.prezius.application.api.ui.model.CreateDeletionApplicationRequestDto;
import ch.admin.bazg.prezius.application.api.ui.model.CreateNewRegistrationApplicationRequestDto;
import ch.admin.bazg.prezius.application.api.ui.model.CreateRenewalApplicationRequestDto;
import ch.admin.bazg.prezius.application.api.ui.model.UiApiApplicationsPost201Response;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.CreateApplicationUseCase;
import ch.admin.bazg.prezius.application.domain.valueobject.BusinessActivityType;
import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
class CreateApplicationUiRestController implements CreateApplicationApi {

    private final BusinessPartnerIdExtractor businessPartnerIdExtractor;
    private final CreateApplicationUseCase createApplicationUseCase;

    @Override
    @PreAuthorize("hasRole(T(ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants).RESOURCE_APPLICATION, T(ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants).OPERATION_CREATE)")
    public ResponseEntity<UiApiApplicationsPost201Response> uiApiApplicationsPost(final CreateApplicationRequestDto requestDto) {
        final String businessPartnerId = businessPartnerIdExtractor.extractSingleBusinessPartnerIdOrThrow(RoleConstants.RESOURCE_APPLICATION, RoleConstants.OPERATION_CREATE);
        final var createdId = processCreateApplicationUseCase(businessPartnerId, requestDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(new UiApiApplicationsPost201Response().id(createdId));
    }

    private UUID processCreateApplicationUseCase(final String businessPartnerId, final CreateApplicationRequestDto requestDto) {
        return switch (requestDto.getApplicationType()) {
            case NEW_REGISTRATION -> {
                final var dto = (CreateNewRegistrationApplicationRequestDto) requestDto;
                final var registrationDetailType = RegistrationDetailType.fromName(dto.getRegistrationDetailType().name());
                final var markImageSourceType = Optional.ofNullable(dto.getMarkImageSourceType())
                                                        .map(t -> MarkImageSourceType.valueOf(t.name()))
                                                        .orElse(null);
                final var businessActivityTypes = toBusinessActivityTypes(dto.getBusinessActivityTypes());
                yield createApplicationUseCase.processNewRegistration(
                        businessPartnerId, registrationDetailType, dto.getBusinessActivity(),
                        businessActivityTypes, dto.getMarkImageSourceRegistrationId(), markImageSourceType);
            }
            case RENEWAL -> {
                final var dto = (CreateRenewalApplicationRequestDto) requestDto;
                final var businessActivityTypes = toBusinessActivityTypes(dto.getBusinessActivityTypes());
                yield createApplicationUseCase.processRenewal(businessPartnerId, dto.getBusinessActivity(), businessActivityTypes, dto.getSubjectRegistrationId());
            }
            case DELETION -> {
                final var dto = (CreateDeletionApplicationRequestDto) requestDto;
                yield createApplicationUseCase.processDeletion(businessPartnerId, dto.getSubjectRegistrationId());
            }
        };
    }

    private static List<BusinessActivityType> toBusinessActivityTypes(final List<ch.admin.bazg.prezius.application.api.ui.model.BusinessActivityType> apiTypes) {
        if (apiTypes == null || apiTypes.isEmpty()) {
            return null;
        }
        return apiTypes.stream()
                       .filter(Objects::nonNull)
                       .map(t -> BusinessActivityType.valueOf(t.name()))
                       .toList();
    }
}
