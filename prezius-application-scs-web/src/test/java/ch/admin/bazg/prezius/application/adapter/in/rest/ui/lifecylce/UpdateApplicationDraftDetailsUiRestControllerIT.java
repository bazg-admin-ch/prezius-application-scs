package ch.admin.bazg.prezius.application.adapter.in.rest.ui.lifecylce;

import ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.UpdateApplicationDraftDetailsUseCase;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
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

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class UpdateApplicationDraftDetailsUiRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UpdateApplicationDraftDetailsUseCase updateApplicationDraftDetailsUseCase;

    private static final UUID APPLICATION_ID = UUID.randomUUID();
    private static final String BP_ID = "BP-123";
    private static final UUID MARK_IMAGE_SOURCE_REGISTRATION_ID = UUID.randomUUID();

    private static JeapAuthenticationToken businessPartnerToken() {
        final SemanticApplicationRole role = SemanticApplicationRole.builder()
                .system("prezius")
                .resource(RoleConstants.RESOURCE_APPLICATION)
                .operation(RoleConstants.OPERATION_UPDATE)
                .build();
        return JeapAuthenticationTestTokenBuilder.create()
                .withBusinessPartnerRoles(BP_ID, role)
                .build();
    }

    private static JeapAuthenticationToken employeeToken() {
        final SemanticApplicationRole role = SemanticApplicationRole.builder()
                .system("prezius")
                .resource(RoleConstants.RESOURCE_APPLICATION)
                .operation(RoleConstants.OPERATION_UPDATE)
                .build();
        return JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(role)
                .build();
    }

    private static String validRequestBody() {
        return """
                {
                  "markImageSourceRegistrationId": "%s",
                  "markImageSourceType": "FROM_EXISTING_REGISTRATION",
                  "businessActivity": "Juwelier"
                }
                """.formatted(MARK_IMAGE_SOURCE_REGISTRATION_ID);
    }

    private static class BusinessLogicException extends PreziusBusinessLogicException {
        public BusinessLogicException() {
            super("Test Business Logic");
        }
    }

    @Test
    void given_bpWithCorrectRole_when_updateDraftDetails_then_callsUseCaseAndReturns204() throws Exception {
        mockMvc.perform(
                        put("/ui-api/applications/{applicationId}/application-details", APPLICATION_ID)
                                .with(authentication(businessPartnerToken()))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validRequestBody()))
                .andExpect(status().isNoContent());

        final ArgumentCaptor<UpdateApplicationDraftDetailsUseCase.Input> captor = ArgumentCaptor.forClass(UpdateApplicationDraftDetailsUseCase.Input.class);
        verify(updateApplicationDraftDetailsUseCase).process(captor.capture());
        final var input = captor.getValue();
        assertThat(input.applicationId()).isEqualTo(APPLICATION_ID);
        assertThat(input.allowedBusinessPartnerId()).isEqualTo(BP_ID);
        assertThat(input.markImageSourceRegistrationId()).isEqualTo(MARK_IMAGE_SOURCE_REGISTRATION_ID);
        assertThat(input.businessActivity()).isEqualTo("Juwelier");
    }

    @Test
    void given_employeeRole_when_updateDraftDetails_then_returns403() throws Exception {
        mockMvc.perform(
                        put("/ui-api/applications/{applicationId}/application-details", APPLICATION_ID)
                                .with(authentication(employeeToken()))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validRequestBody()))
                .andExpect(status().isForbidden());

        verify(updateApplicationDraftDetailsUseCase, never()).process(any());
    }

    @Test
    void given_applicationNotFound_when_updateDraftDetails_then_returns404() throws Exception {
        doThrow(new ApplicationNotFoundException(APPLICATION_ID))
                .when(updateApplicationDraftDetailsUseCase).process(any());

        mockMvc.perform(
                        put("/ui-api/applications/{applicationId}/application-details", APPLICATION_ID)
                                .with(authentication(businessPartnerToken()))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validRequestBody()))
                .andExpect(status().isNotFound());
    }

    @Test
    void given_applicationNotInDraft_when_updateDraftDetails_then_returns409() throws Exception {
        doThrow(new BusinessLogicException())
                .when(updateApplicationDraftDetailsUseCase).process(any());

        mockMvc.perform(
                        put("/ui-api/applications/{applicationId}/application-details", APPLICATION_ID)
                                .with(authentication(businessPartnerToken()))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validRequestBody()))
                .andExpect(status().isConflict());
    }
}

