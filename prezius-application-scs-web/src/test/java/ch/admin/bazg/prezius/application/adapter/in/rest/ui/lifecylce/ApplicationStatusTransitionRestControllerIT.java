package ch.admin.bazg.prezius.application.adapter.in.rest.ui.lifecylce;

import ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.AcceptApplicationUseCase;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.ApproveApplicationUseCase;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.CancelApplicationUseCase;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.CompleteCustomerActionsUseCase;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.RequestCustomerRevisionUseCase;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.SubmitApplicationUseCase;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.SubmitForApprovalUseCase;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.application.domain.exception.BusinessPartnerNotAllowedToCancelApplicationException;
import ch.admin.bazg.prezius.application.domain.exception.EmployeeNotAuthorizedForApplicationCategoryException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class ApplicationStatusTransitionRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ApproveApplicationUseCase approveApplicationUseCase;
    @MockitoBean
    private CancelApplicationUseCase cancelApplicationUseCase;
    @MockitoBean
    private CompleteCustomerActionsUseCase completeCustomerActionsUseCase;
    @MockitoBean
    private SubmitForApprovalUseCase submitForApprovalUseCase;
    @MockitoBean
    private RequestCustomerRevisionUseCase requestCustomerRevisionUseCase;
    @MockitoBean
    private AcceptApplicationUseCase acceptApplicationUseCase;
    @MockitoBean
    private SubmitApplicationUseCase submitApplicationUseCase;

    private static final String OPERATION_UPDATE = "update";
    private static final UUID APPLICATION_ID = UUID.randomUUID();
    private static final String BP_ID = "BP-123";

    private static JeapAuthenticationToken authenticationWithEmployeeToken(final String operation, final String... resources) {
        final var roles = java.util.Arrays.stream(resources)
                                          .map(resource -> SemanticApplicationRole.builder()
                                                                                  .system("prezius")
                                                                                  .resource(resource)
                                                                                  .operation(operation)
                                                                                  .build())
                                          .toList();
        return JeapAuthenticationTestTokenBuilder.create().withUserRoles(roles).build();
    }

    private static JeapAuthenticationToken authenticationWithBpToken(final String operation, final String businessPartnerId) {
        final SemanticApplicationRole role = SemanticApplicationRole.builder()
                                                                    .system("prezius")
                                                                    .resource(RoleConstants.RESOURCE_APPLICATION)
                                                                    .operation(operation)
                                                                    .build();
        return JeapAuthenticationTestTokenBuilder.create()
                                                 .withBusinessPartnerRoles(businessPartnerId, role)
                                                 .build();
    }

    private static Application mockApplication() {
        final var businessPartner = mockBusinessPartner();
        final Application application = mock(Application.class);
        when(application.getId()).thenReturn(APPLICATION_ID);
        lenient().when(application.getRegistrationDetailType()).thenReturn(LicenceType.ASSAYER_LICENCE);
        lenient().when(application.getBusinessPartner()).thenReturn(businessPartner);
        return application;
    }

    private static BusinessPartner mockBusinessPartner() {
        BusinessPartner bp = mock(BusinessPartner.class);
        when(bp.getId()).thenReturn(BP_ID);
        return bp;
    }

    @Test
    void approveApplication_correctEmployeeRole_callsUseCaseAndReturns204() throws Exception {
        final var token = authenticationWithEmployeeToken(OPERATION_UPDATE, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/approve")
                                .with(authentication(token)))
               .andExpect(status().isNoContent());
        final ArgumentCaptor<ApproveApplicationUseCase.Input> captor = ArgumentCaptor.forClass(ApproveApplicationUseCase.Input.class);
        verify(approveApplicationUseCase).approve(captor.capture());
        final ApproveApplicationUseCase.Input input = captor.getValue();
        assertThat(input.applicationId()).isEqualTo(APPLICATION_ID);
        assertThat(input.allowedTypes()).containsExactlyElementsOf(List.of(RegistrationType.MARK, RegistrationType.LICENCE));
    }

    @Test
    void approveApplication_wrongRole_returns403() throws Exception {
        final var token = authenticationWithBpToken(OPERATION_UPDATE, BP_ID);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/approve")
                                .with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(approveApplicationUseCase, never()).approve(any());
    }

    @Test
    void approveApplication_applicationNotFound_returns404() throws Exception {
        doThrow(new ApplicationNotFoundException(APPLICATION_ID)).when(approveApplicationUseCase).approve(any());
        final var token = authenticationWithEmployeeToken(OPERATION_UPDATE, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/approve")
                                .with(authentication(token)))
               .andExpect(status().isNotFound());
    }

    @Test
    void approveApplication_accessDenied_returns403() throws Exception {
        doThrow(new EmployeeNotAuthorizedForApplicationCategoryException(mockApplication())).when(approveApplicationUseCase).approve(any());
        final var token = authenticationWithEmployeeToken(OPERATION_UPDATE, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/approve")
                                .with(authentication(token)))
               .andExpect(status().isForbidden());
    }

    @Test
    void approveApplication_businessLogicException_returns409() throws Exception {
        doThrow(mock(PreziusBusinessLogicException.class)).when(approveApplicationUseCase).approve(any());
        final var token = authenticationWithEmployeeToken(OPERATION_UPDATE, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/approve")
                                .with(authentication(token)))
               .andExpect(status().isConflict());
    }

    @Test
    void cancelApplication_correctEmployeeRole_callsUseCaseAndReturns204() throws Exception {
        final var token = authenticationWithEmployeeToken(OPERATION_UPDATE, RoleConstants.RESOURCE_AGREEMENT_APPLICATION);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/cancel")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                 {"canceledReason":"reason"}
                                                 """)
                                .with(authentication(token)))
               .andExpect(status().isNoContent());

        final ArgumentCaptor<CancelApplicationUseCase.Input> captor = ArgumentCaptor.forClass(CancelApplicationUseCase.Input.class);
        verify(cancelApplicationUseCase).cancel(captor.capture());
        final CancelApplicationUseCase.Input input = captor.getValue();
        assertThat(input.applicationId()).isEqualTo(APPLICATION_ID);
        assertThat(input.allowedTypes()).containsExactlyElementsOf(List.of(RegistrationType.AGREEMENT));
        assertThat(input.cancelReason()).isEqualTo("reason");
        assertThat(input.throwErrorIfApplicationNotFound()).isTrue();
    }

    @Test
    void cancelApplication_wrongRole_returns403() throws Exception {
        final var token = authenticationWithBpToken(OPERATION_UPDATE, BP_ID);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/cancel")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                 {"canceledReason":"reason"}
                                                 """)
                                .with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(cancelApplicationUseCase, never()).cancel(any());
    }

    @Test
    void cancelApplication_applicationNotFound_returns404() throws Exception {
        doThrow(new ApplicationNotFoundException(APPLICATION_ID)).when(cancelApplicationUseCase).cancel(any());
        final var token = authenticationWithEmployeeToken(OPERATION_UPDATE, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/cancel")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                 {"canceledReason":"reason"}
                                                 """)
                                .with(authentication(token)))
               .andExpect(status().isNotFound());
    }

    @Test
    void cancelApplication_accessDenied_returns403() throws Exception {
        doThrow(new EmployeeNotAuthorizedForApplicationCategoryException(mockApplication())).when(cancelApplicationUseCase).cancel(any());
        final var token = authenticationWithEmployeeToken(OPERATION_UPDATE, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/cancel")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                 {"canceledReason":"reason"}
                                                 """)
                                .with(authentication(token)))
               .andExpect(status().isForbidden());
    }

    @Test
    void cancelApplication_businessLogicException_returns409() throws Exception {
        doThrow(mock(PreziusBusinessLogicException.class)).when(cancelApplicationUseCase).cancel(any());
        final var token = authenticationWithEmployeeToken(OPERATION_UPDATE, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/cancel")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                 {"canceledReason":"reason"}
                                                 """)
                                .with(authentication(token)))
               .andExpect(status().isConflict());
    }

    @Test
    void completeCustomerActions_correctBpRole_callsUseCaseAndReturns204() throws Exception {
        final var token = authenticationWithBpToken(OPERATION_UPDATE, BP_ID);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/complete-customer-actions")
                                .with(authentication(token)))
               .andExpect(status().isNoContent());
        final ArgumentCaptor<CompleteCustomerActionsUseCase.Input> captor = ArgumentCaptor.forClass(CompleteCustomerActionsUseCase.Input.class);
        verify(completeCustomerActionsUseCase).completeCustomerActions(captor.capture());
        final CompleteCustomerActionsUseCase.Input input = captor.getValue();
        assertThat(input.applicationId()).isEqualTo(APPLICATION_ID);
        assertThat(input.allowedBusinessPartnerId()).isEqualTo(BP_ID);
    }

    @Test
    void completeCustomerActions_wrongRole_returns403() throws Exception {
        final var token = authenticationWithEmployeeToken(OPERATION_UPDATE, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/complete-customer-actions")
                                .with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(completeCustomerActionsUseCase, never()).completeCustomerActions(any());
    }

    @Test
    void completeCustomerActions_applicationNotFound_returns404() throws Exception {
        doThrow(new ApplicationNotFoundException(APPLICATION_ID)).when(completeCustomerActionsUseCase).completeCustomerActions(any());
        final var token = authenticationWithBpToken(OPERATION_UPDATE, BP_ID);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/complete-customer-actions")
                                .with(authentication(token)))
               .andExpect(status().isNotFound());
    }

    @Test
    void completeCustomerActions_accessDenied_returns403() throws Exception {
        doThrow(new BusinessPartnerNotAllowedToCancelApplicationException()).when(completeCustomerActionsUseCase).completeCustomerActions(any());
        final var token = authenticationWithBpToken(OPERATION_UPDATE, BP_ID);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/complete-customer-actions")
                                .with(authentication(token)))
               .andExpect(status().isForbidden());
    }

    @Test
    void completeCustomerActions_notOwned_returns403() throws Exception {
        doThrow(new ApplicationNotOwnedByBusinessPartnerException(mockApplication(), BP_ID)).when(completeCustomerActionsUseCase).completeCustomerActions(any());
        final var token = authenticationWithBpToken(OPERATION_UPDATE, BP_ID);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/complete-customer-actions")
                                .with(authentication(token)))
               .andExpect(status().isForbidden());
    }

    @Test
    void completeCustomerActions_businessLogicException_returns409() throws Exception {
        doThrow(mock(PreziusBusinessLogicException.class)).when(completeCustomerActionsUseCase).completeCustomerActions(any());
        final var token = authenticationWithBpToken(OPERATION_UPDATE, BP_ID);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/complete-customer-actions")
                                .with(authentication(token)))
               .andExpect(status().isConflict());
    }

    @Test
    void submitForApproval_correctBpRole_callsUseCaseAndReturns204() throws Exception {
        final var token = authenticationWithBpToken(OPERATION_UPDATE, BP_ID);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/submit-for-approval")
                                .with(authentication(token)))
               .andExpect(status().isNoContent());
        final ArgumentCaptor<SubmitForApprovalUseCase.Input> captor = ArgumentCaptor.forClass(SubmitForApprovalUseCase.Input.class);
        verify(submitForApprovalUseCase).submitForApproval(captor.capture());
        final SubmitForApprovalUseCase.Input input = captor.getValue();
        assertThat(input.applicationId()).isEqualTo(APPLICATION_ID);
        assertThat(input.allowedBusinessPartnerId()).isEqualTo(BP_ID);
    }

    @Test
    void submitForApproval_wrongRole_returns403() throws Exception {
        final var token = authenticationWithEmployeeToken(OPERATION_UPDATE, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/submit-for-approval")
                                .with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(submitForApprovalUseCase, never()).submitForApproval(any());
    }

    @Test
    void submitForApproval_applicationNotFound_returns404() throws Exception {
        doThrow(new ApplicationNotFoundException(APPLICATION_ID)).when(submitForApprovalUseCase).submitForApproval(any());
        final var token = authenticationWithBpToken(OPERATION_UPDATE, BP_ID);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/submit-for-approval")
                                .with(authentication(token)))
               .andExpect(status().isNotFound());
    }

    @Test
    void submitForApproval_accessDenied_returns403() throws Exception {
        doThrow(new BusinessPartnerNotAllowedToCancelApplicationException()).when(submitForApprovalUseCase).submitForApproval(any());
        final var token = authenticationWithBpToken(OPERATION_UPDATE, BP_ID);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/submit-for-approval")
                                .with(authentication(token)))
               .andExpect(status().isForbidden());
    }

    @Test
    void submitForApproval_notOwned_returns403() throws Exception {
        doThrow(new ApplicationNotOwnedByBusinessPartnerException(mockApplication(), BP_ID)).when(submitForApprovalUseCase).submitForApproval(any());
        final var token = authenticationWithBpToken(OPERATION_UPDATE, BP_ID);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/submit-for-approval")
                                .with(authentication(token)))
               .andExpect(status().isForbidden());
    }

    @Test
    void submitForApproval_businessLogicException_returns409() throws Exception {
        doThrow(mock(PreziusBusinessLogicException.class)).when(submitForApprovalUseCase).submitForApproval(any());
        final var token = authenticationWithBpToken(OPERATION_UPDATE, BP_ID);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/submit-for-approval")
                                .with(authentication(token)))
               .andExpect(status().isConflict());
    }

    @Test
    void requestRevision_correctEmployeeRole_callsUseCaseAndReturns204() throws Exception {
        final String requestJson = """
                {
                  "reason": "reason",
                  "documentsToReupload": [
                    {
                      "documentId": "11111111-1111-1111-1111-111111111111",
                      "fileNames": ["file.pdf"]
                    }
                  ]
                }
                """;
        final var token = authenticationWithEmployeeToken(OPERATION_UPDATE, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/request-revision")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestJson)
                                .with(authentication(token)))
               .andExpect(status().isNoContent());

        final ArgumentCaptor<RequestCustomerRevisionUseCase.Input> captor = ArgumentCaptor.forClass(RequestCustomerRevisionUseCase.Input.class);
        verify(requestCustomerRevisionUseCase).requestRevision(captor.capture());
        final RequestCustomerRevisionUseCase.Input input = captor.getValue();
        assertThat(input.applicationId()).isEqualTo(APPLICATION_ID);
        assertThat(input.allowedTypes()).containsExactlyElementsOf(List.of(RegistrationType.MARK, RegistrationType.LICENCE));
        assertThat(input.reason()).isEqualTo("reason");
        assertThat(input.documentsToReupload()).extracting(RequestCustomerRevisionUseCase.RejectedDocument::documentId, RequestCustomerRevisionUseCase.RejectedDocument::fileNames)
                .containsExactly(org.assertj.core.api.Assertions.tuple(UUID.fromString("11111111-1111-1111-1111-111111111111"), List.of("file.pdf")));
    }

    @Test
    void requestRevision_wrongRole_returns403() throws Exception {
        final String requestJson = """
                {
                  "reason": "reason",
                  "documentsToReupload": [
                    {
                      "documentId": "11111111-1111-1111-1111-111111111111",
                      "fileNames": ["file.pdf"]
                    }
                  ]
                }
                """;
        final var token = authenticationWithBpToken(OPERATION_UPDATE, BP_ID);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/request-revision")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestJson)
                                .with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(requestCustomerRevisionUseCase, never()).requestRevision(any());
    }

    @Test
    void requestRevision_applicationNotFound_returns404() throws Exception {
        doThrow(new ApplicationNotFoundException(APPLICATION_ID)).when(requestCustomerRevisionUseCase).requestRevision(any());
        final String requestJson = """
                {
                  "reason": "reason",
                  "documentsToReupload": [
                    {
                      "documentId": "11111111-1111-1111-1111-111111111111",
                      "fileNames": ["file.pdf"]
                    }
                  ]
                }
                """;
        final var token = authenticationWithEmployeeToken(OPERATION_UPDATE, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/request-revision")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestJson)
                                .with(authentication(token)))
               .andExpect(status().isNotFound());
    }

    @Test
    void requestRevision_accessDenied_returns403() throws Exception {
        doThrow(new EmployeeNotAuthorizedForApplicationCategoryException(mockApplication())).when(requestCustomerRevisionUseCase).requestRevision(any());
        final String requestJson = """
                {
                  "reason": "reason",
                  "documentsToReupload": [
                    {
                      "documentId": "11111111-1111-1111-1111-111111111111",
                      "fileNames": ["file.pdf"]
                    }
                  ]
                }
                """;
        final var token = authenticationWithEmployeeToken(OPERATION_UPDATE, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/request-revision")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestJson)
                                .with(authentication(token)))
               .andExpect(status().isForbidden());
    }

    @Test
    void requestRevision_businessLogicException_returns409() throws Exception {
        doThrow(mock(PreziusBusinessLogicException.class)).when(requestCustomerRevisionUseCase).requestRevision(any());
        final String requestJson = """
                {
                  "reason": "reason",
                  "documentsToReupload": [
                    {
                      "documentId": "11111111-1111-1111-1111-111111111111",
                      "fileNames": ["file.pdf"]
                    }
                  ]
                }
                """;
        final var token = authenticationWithEmployeeToken(OPERATION_UPDATE, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/request-revision")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestJson)
                                .with(authentication(token)))
               .andExpect(status().isConflict());
    }

    @Test
    void acceptApplication_correctEmployeeRole_callsUseCaseAndReturns204() throws Exception {
        final var token = authenticationWithEmployeeToken(OPERATION_UPDATE, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/accept")
                                .with(authentication(token)))
               .andExpect(status().isNoContent());

        final ArgumentCaptor<AcceptApplicationUseCase.Input> captor = ArgumentCaptor.forClass(AcceptApplicationUseCase.Input.class);
        verify(acceptApplicationUseCase).accept(captor.capture());
        final AcceptApplicationUseCase.Input input = captor.getValue();
        assertThat(input.applicationId()).isEqualTo(APPLICATION_ID);
        assertThat(input.allowedTypes()).containsExactlyElementsOf(List.of(RegistrationType.MARK, RegistrationType.LICENCE));
    }

    @Test
    void acceptApplication_wrongRole_returns403() throws Exception {
        final var token = authenticationWithBpToken(OPERATION_UPDATE, BP_ID);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/accept")
                                .with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(acceptApplicationUseCase, never()).accept(any());
    }

    @Test
    void acceptApplication_applicationNotFound_returns404() throws Exception {
        doThrow(new ApplicationNotFoundException(APPLICATION_ID)).when(acceptApplicationUseCase).accept(any());
        final var token = authenticationWithEmployeeToken(OPERATION_UPDATE, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/accept")
                                .with(authentication(token)))
               .andExpect(status().isNotFound());
    }

    @Test
    void acceptApplication_accessDenied_returns403() throws Exception {
        doThrow(new EmployeeNotAuthorizedForApplicationCategoryException(mockApplication())).when(acceptApplicationUseCase).accept(any());
        final var token = authenticationWithEmployeeToken(OPERATION_UPDATE, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/accept")
                                .with(authentication(token)))
               .andExpect(status().isForbidden());
    }

    @Test
    void acceptApplication_businessLogicException_returns409() throws Exception {
        doThrow(mock(PreziusBusinessLogicException.class)).when(acceptApplicationUseCase).accept(any());
        final var token = authenticationWithEmployeeToken(OPERATION_UPDATE, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(post("/ui-api/applications/" + APPLICATION_ID + "/transitions/accept")
                                .with(authentication(token)))
               .andExpect(status().isConflict());
    }

    @Test
    void submitApplication_correctBpRole_callsUseCaseAndReturns204() throws Exception {
        final var token = authenticationWithBpToken(OPERATION_UPDATE, BP_ID);
        mockMvc.perform(put("/ui-api/applications/" + APPLICATION_ID + "/status/submitted")
                                .with(authentication(token)))
               .andExpect(status().isNoContent());

        final ArgumentCaptor<SubmitApplicationUseCase.Input> captor = ArgumentCaptor.forClass(SubmitApplicationUseCase.Input.class);
        verify(submitApplicationUseCase).submit(captor.capture());
        final SubmitApplicationUseCase.Input input = captor.getValue();
        assertThat(input.applicationId()).isEqualTo(APPLICATION_ID);
        assertThat(input.allowedBusinessPartnerId()).isEqualTo(BP_ID);
    }

    @Test
    void submitApplication_wrongRole_returns403() throws Exception {
        final var token = authenticationWithEmployeeToken(OPERATION_UPDATE, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(put("/ui-api/applications/" + APPLICATION_ID + "/status/submitted")
                                .with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(submitApplicationUseCase, never()).submit(any());
    }

    @Test
    void submitApplication_applicationNotFound_returns404() throws Exception {
        doThrow(new ApplicationNotFoundException(APPLICATION_ID)).when(submitApplicationUseCase).submit(any());
        final var token = authenticationWithBpToken(OPERATION_UPDATE, BP_ID);
        mockMvc.perform(put("/ui-api/applications/" + APPLICATION_ID + "/status/submitted")
                                .with(authentication(token)))
               .andExpect(status().isNotFound());
    }

    @Test
    void submitApplication_accessDenied_returns403() throws Exception {
        doThrow(new BusinessPartnerNotAllowedToCancelApplicationException()).when(submitApplicationUseCase).submit(any());
        final var token = authenticationWithBpToken(OPERATION_UPDATE, BP_ID);
        mockMvc.perform(put("/ui-api/applications/" + APPLICATION_ID + "/status/submitted")
                                .with(authentication(token)))
               .andExpect(status().isForbidden());
    }

    @Test
    void submitApplication_notOwned_returns403() throws Exception {
        doThrow(new ApplicationNotOwnedByBusinessPartnerException(mockApplication(), BP_ID)).when(submitApplicationUseCase).submit(any());
        final var token = authenticationWithBpToken(OPERATION_UPDATE, BP_ID);
        mockMvc.perform(put("/ui-api/applications/" + APPLICATION_ID + "/status/submitted")
                                .with(authentication(token)))
               .andExpect(status().isForbidden());
    }
}
