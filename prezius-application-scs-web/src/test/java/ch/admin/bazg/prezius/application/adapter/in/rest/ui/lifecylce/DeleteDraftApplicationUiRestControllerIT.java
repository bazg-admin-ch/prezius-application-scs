package ch.admin.bazg.prezius.application.adapter.in.rest.ui.lifecylce;

import ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.DeleteDraftApplicationUseCase;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationCannotBeDeletedException;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class DeleteDraftApplicationUiRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DeleteDraftApplicationUseCase deleteDraftApplicationUseCase;

    private static final String API_URL = "/ui-api/applications/{applicationId}";

    @Test
    void whenCorrectRequest_thenReturn200() {
        final var applicationId = UUID.randomUUID();
        final var businessPartnerId = "bpId";
        final var token = authenticationWithBpToken(RoleConstants.RESOURCE_APPLICATION, RoleConstants.OPERATION_DELETE, businessPartnerId);
        assertDoesNotThrow(() -> {
            mockMvc.perform(delete(API_URL, applicationId).with(authentication(token)))
                   .andExpect(status().isOk());
        });
        verify(deleteDraftApplicationUseCase).process(new DeleteDraftApplicationUseCase.Input(applicationId, businessPartnerId));
    }

    @Test
    void whenUserBpRoleWrongResource_then403() throws Exception {
        final Application application = ApplicationGenerator.generate(b -> b.status(ApplicationStatus.DRAFT));
        final var token = authenticationWithBpToken("notapplication", RoleConstants.OPERATION_DELETE, application.getBusinessPartner().getId());
        mockMvc.perform(delete(API_URL, application.getId()).with(authentication(token)))
                .andExpect(status().isForbidden());
        verify(deleteDraftApplicationUseCase, never()).process(any());
    }

    @Test
    void whenUserBpRoleWrongOperation_then403() throws Exception {
        final Application application = ApplicationGenerator.generate(b -> b.status(ApplicationStatus.DRAFT));
        final var token = authenticationWithBpToken(RoleConstants.RESOURCE_APPLICATION, "notdelete", application.getBusinessPartner().getId());
        mockMvc.perform(delete(API_URL, application.getId()).with(authentication(token)))
                .andExpect(status().isForbidden());
        verify(deleteDraftApplicationUseCase, never()).process(any());
    }

    @Test
    void whenUserWithMultipleBpRoles_then403() throws Exception {
        final Application application = ApplicationGenerator.generate(b -> b.status(ApplicationStatus.DRAFT));
        final var role = SemanticApplicationRole.builder().system("prezius").resource(RoleConstants.RESOURCE_APPLICATION).operation(RoleConstants.OPERATION_DELETE).build();
        final var token = JeapAuthenticationTestTokenBuilder.create().withBusinessPartnerRoles("bp1", role).withBusinessPartnerRoles("bp2", role).build();
        mockMvc.perform(delete(API_URL, application.getId()).with(authentication(token)))
                .andExpect(status().isForbidden());
        verify(deleteDraftApplicationUseCase, never()).process(any());
    }

    @Test
    void whenUserEmployeeRole_then403() throws Exception {
        final Application application = ApplicationGenerator.generate(b -> b.status(ApplicationStatus.DRAFT));
        final var token = authenticationWithEmployeeToken();
        mockMvc.perform(delete(API_URL, application.getId()).with(authentication(token)))
                .andExpect(status().isForbidden());
        verify(deleteDraftApplicationUseCase, never()).process(any());
    }

    @Test
    void whenThrowsApplicationNotFoundException_thenReturn404() throws Exception {
        final Application application = ApplicationGenerator.generate(b -> b.status(ApplicationStatus.DRAFT));
        final var token = authenticationWithBpToken(RoleConstants.RESOURCE_APPLICATION, RoleConstants.OPERATION_DELETE, application.getBusinessPartner().getId());
        doThrow(ApplicationNotFoundException.class).when(deleteDraftApplicationUseCase).process(any());
        mockMvc.perform(delete(API_URL, application.getId()).with(authentication(token)))
                .andExpect(status().isNotFound());
        verify(deleteDraftApplicationUseCase).process(any());
    }

    @Test
    void whenThrowsApplicationNotOwnedByBusinessPartnerException_thenReturn403() throws Exception {
        final Application application = ApplicationGenerator.generate(b -> b.status(ApplicationStatus.DRAFT));
        final var token = authenticationWithBpToken(RoleConstants.RESOURCE_APPLICATION, RoleConstants.OPERATION_DELETE, application.getBusinessPartner().getId());
        doThrow(ApplicationNotOwnedByBusinessPartnerException.class).when(deleteDraftApplicationUseCase).process(any());
        mockMvc.perform(delete(API_URL, application.getId()).with(authentication(token)))
                .andExpect(status().isForbidden());
        verify(deleteDraftApplicationUseCase).process(any());
    }

    @Test
    void whenThrowsApplicationCannotBeDeletedException_thenReturn409() throws Exception {
        final Application application = ApplicationGenerator.generate(b -> b.status(ApplicationStatus.DRAFT));
        final var token = authenticationWithBpToken(RoleConstants.RESOURCE_APPLICATION, RoleConstants.OPERATION_DELETE, application.getBusinessPartner().getId());
        doThrow(ApplicationCannotBeDeletedException.class).when(deleteDraftApplicationUseCase).process(any());
        mockMvc.perform(delete(API_URL, application.getId()).with(authentication(token)))
                .andExpect(status().isConflict());
        verify(deleteDraftApplicationUseCase).process(any());
    }

    private static JeapAuthenticationToken authenticationWithBpToken(final String resource, final String operation, final String businessPartnerId) {
        final SemanticApplicationRole role = SemanticApplicationRole.builder()
                .system("prezius")
                .resource(resource)
                .operation(operation)
                .build();
        return JeapAuthenticationTestTokenBuilder.create()
                .withBusinessPartnerRoles(businessPartnerId, role)
                .build();
    }

    private static JeapAuthenticationToken authenticationWithEmployeeToken() {
        final var roles = SemanticApplicationRole.builder()
                .system("prezius")
                .resource(RoleConstants.RESOURCE_APPLICATION)
                .operation(RoleConstants.OPERATION_DELETE)
                .build();
        return JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(roles)
                .build();
    }
}
