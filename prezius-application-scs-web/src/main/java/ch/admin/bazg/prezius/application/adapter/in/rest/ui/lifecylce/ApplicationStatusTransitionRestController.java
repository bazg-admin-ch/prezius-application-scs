package ch.admin.bazg.prezius.application.adapter.in.rest.ui.lifecylce;

import ch.admin.bazg.prezius.application.adapter.in.rest.ui.BusinessPartnerIdExtractor;
import ch.admin.bazg.prezius.application.adapter.in.rest.ui.EmployeeRoleExtractor;
import ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants;
import ch.admin.bazg.prezius.application.api.ui.api.ApplicationStatusTransitionApi;
import ch.admin.bazg.prezius.application.api.ui.model.ApproveApplicationRequestDto;
import ch.admin.bazg.prezius.application.api.ui.model.CancelApplicationRequest;
import ch.admin.bazg.prezius.application.api.ui.model.RequestRevisionRequest;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.AcceptApplicationUseCase;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.ApproveApplicationUseCase;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.CancelApplicationUseCase;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.CompleteCustomerActionsUseCase;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.RequestCustomerRevisionUseCase;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.SubmitApplicationUseCase;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.SubmitForApprovalUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
class ApplicationStatusTransitionRestController implements ApplicationStatusTransitionApi {

    private final BusinessPartnerIdExtractor businessPartnerIdExtractor;
    private final EmployeeRoleExtractor employeeRoleExtractor;
    private final CancelApplicationUseCase cancelApplicationUseCase;
    private final SubmitApplicationUseCase submitApplicationUseCase;
    private final RequestCustomerRevisionUseCase requestCustomerRevisionUseCase;
    private final AcceptApplicationUseCase acceptApplicationUseCase;
    private final CompleteCustomerActionsUseCase completeCustomerActionsUseCase;
    private final SubmitForApprovalUseCase submitForApprovalUseCase;
    private final ApproveApplicationUseCase approveApplicationUseCase;
    private final ApproveApplicationRequestMapper approveApplicationRequestMapper;

    @Override
    public ResponseEntity<Void> approveApplication(final UUID applicationId, final ApproveApplicationRequestDto attributes) {
        final var allowedTypes = employeeRoleExtractor.getAllowedRegistrationTypesForUpdate();
        if (allowedTypes.isEmpty()) {
            throw new AccessDeniedException("No allowed registration types for employee");
        }
        approveApplicationUseCase.approve(approveApplicationRequestMapper.toInput(applicationId, allowedTypes, attributes));
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> cancelApplication(final UUID applicationId, final CancelApplicationRequest cancelApplicationRequest) {
        final var allowedTypes = employeeRoleExtractor.getAllowedRegistrationTypesForUpdate();
        if (allowedTypes.isEmpty()) {
            throw new AccessDeniedException("No allowed registration types for employee");
        }
        cancelApplicationUseCase.cancel(
                CancelApplicationUseCase.Input.builder()
                                              .applicationId(applicationId)
                                              .authenticatedActorType(ch.admin.bazg.prezius.application.domain.valueobject.ActorType.EMPLOYEE_EMK)
                                              .allowedTypes(allowedTypes)
                                              .cancelReason(cancelApplicationRequest.getCanceledReason())
                                              .expired(false)
                                              .throwErrorIfApplicationNotFound(true)
                                              .build()
        );
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> completeCustomerActions(final UUID applicationId) {
        final var allowedBusinessPartnerId = businessPartnerIdExtractor.extractSingleBusinessPartnerIdOrNull(RoleConstants.RESOURCE_APPLICATION, RoleConstants.OPERATION_UPDATE);
        if (allowedBusinessPartnerId == null) {
            throw new AccessDeniedException("No allowed business partner id");
        }
        completeCustomerActionsUseCase.completeCustomerActions(
                CompleteCustomerActionsUseCase.Input.builder()
                                                    .applicationId(applicationId)
                                                    .allowedBusinessPartnerId(allowedBusinessPartnerId)
                                                    .build()
        );
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> submitForApproval(final UUID applicationId) {
        final var allowedBusinessPartnerId = businessPartnerIdExtractor.extractSingleBusinessPartnerIdOrNull(RoleConstants.RESOURCE_APPLICATION, RoleConstants.OPERATION_UPDATE);
        if (allowedBusinessPartnerId == null) {
            throw new AccessDeniedException("No allowed business partner id");
        }
        submitForApprovalUseCase.submitForApproval(
                SubmitForApprovalUseCase.Input.builder()
                                              .applicationId(applicationId)
                                              .allowedBusinessPartnerId(allowedBusinessPartnerId)
                                              .build()
        );
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> requestRevision(final UUID applicationId, final RequestRevisionRequest requestRevisionRequest) {
        final var allowedTypes = employeeRoleExtractor.getAllowedRegistrationTypesForUpdate();
        if (allowedTypes.isEmpty()) {
            throw new AccessDeniedException("No allowed registration types for employee");
        }
        final var documentsToReupload = requestRevisionRequest.getDocumentsToReupload()
                                                              .stream()
                                                              .map(rejectedDocumentDto -> new RequestCustomerRevisionUseCase.RejectedDocument(
                                                                      rejectedDocumentDto.getDocumentId(),
                                                                      rejectedDocumentDto.getFileNames()
                                                              ))
                                                              .toList();
        requestCustomerRevisionUseCase.requestRevision(
                RequestCustomerRevisionUseCase.Input.builder()
                                                    .applicationId(applicationId)
                                                    .allowedTypes(allowedTypes)
                                                    .reason(requestRevisionRequest.getReason())
                                                    .documentsToReupload(documentsToReupload)
                                                    .build()
        );
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> acceptApplication(final UUID applicationId) {
        final var allowedTypes = employeeRoleExtractor.getAllowedRegistrationTypesForUpdate();
        if (allowedTypes.isEmpty()) {
            throw new AccessDeniedException("No allowed registration types for employee");
        }
        acceptApplicationUseCase.accept(
                AcceptApplicationUseCase.Input.builder()
                                              .applicationId(applicationId)
                                              .allowedTypes(allowedTypes)
                                              .build()
        );
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> submitApplication(final UUID applicationId) {
        final var allowedBusinessPartnerId = businessPartnerIdExtractor.extractSingleBusinessPartnerIdOrNull(RoleConstants.RESOURCE_APPLICATION, RoleConstants.OPERATION_UPDATE);
        if (allowedBusinessPartnerId == null) {
            throw new AccessDeniedException("No allowed business partner id");
        }
        submitApplicationUseCase.submit(
                SubmitApplicationUseCase.Input.builder()
                                              .applicationId(applicationId)
                                              .allowedBusinessPartnerId(allowedBusinessPartnerId)
                                              .build()
        );
        return ResponseEntity.noContent().build();
    }
}
